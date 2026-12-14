package com.raishxn.gtna.common.machine.trait;

import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.ActionResult;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.api.machine.IThreadModifierMachine;
import com.raishxn.gtna.api.machine.feature.IPatternBufferModeHost;
import com.raishxn.gtna.api.machine.multiblock.ParallelMachine;
import com.raishxn.gtna.common.machine.multiblock.electric.UniversalFactoryBudget;
import com.raishxn.gtna.common.machine.multiblock.electric.UniversalFactoryMachine;
import com.raishxn.gtna.common.machine.multiblock.part.ThreadPartMachine;
import com.raishxn.gtna.config.GTNABalance;
import com.raishxn.gtna.utils.GTNARecipeUtils;
import com.raishxn.gtna.utils.GTNAUtil;
import com.raishxn.gtna.utils.ThreadMultiplierStrategy;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class GTNAMultipleRecipesLogic extends RecipeLogic {

    private final List<GTNARecipeUtils.ActiveRecipe> activeRecipes = new ArrayList<>();
    private boolean pendingLoadState;
    /** NBT layout version of the saved threads. */
    public static final int THREADS_FORMAT = 1;

    private final ThreadSearchThrottle throttle = new ThreadSearchThrottle();
    private final Map<GTNARecipeUtils.ActiveRecipe, Component> waitReasons = new IdentityHashMap<>();

    private final ThreadRecipeSearch search;
    private final ThreadRecipePreparer preparer;
    private final PatternBufferModeMirror modeMirror;

    /**
     * True for GTCEu (or other addons') multiblocks that got this logic only to accept a Thread Hatch: with no extra
     * thread they run GTCEu's own single-recipe logic unchanged.
     */
    private final boolean gtceuSingleThread;

    public GTNAMultipleRecipesLogic(MetaMachine machine) {
        this(machine, false);
    }

    public GTNAMultipleRecipesLogic(MetaMachine machine, boolean gtceuSingleThread) {
        super((IRecipeLogicMachine) machine);
        this.gtceuSingleThread = gtceuSingleThread;
        this.search = new ThreadRecipeSearch(this.machine);
        this.preparer = new ThreadRecipePreparer(this.machine);
        this.modeMirror = new PatternBufferModeMirror(this.machine);
    }

    public int getActiveRecipeCount() {
        return activeRecipes.size();
    }

    public int getMaxThreads() {
        if (machine instanceof UniversalFactoryMachine factory &&
                !"LEGACY".equals(GTNABalance.getUniversalFactory().scalingMode)) {
            return factory.getSelectedThreads();
        }
        int threads = 1;
        if (machine instanceof IThreadModifierMachine modifierMachine) {
            threads += modifierMachine.getAdditionalThread();
        } else if (machine instanceof IMultiController controller && controller.isFormed()) {
            for (IMultiPart part : controller.getParts()) {
                if (part instanceof ThreadPartMachine threadHatch) {
                    threads += threadHatch.getThreadCount();
                    break;
                }
            }
        }
        if (machine instanceof MetaMachine metaMachine &&
                metaMachine.getDefinition() instanceof MultiblockMachineDefinition mbDefinition) {
            threads *= ThreadMultiplierStrategy.getAdditionalMultiplier(mbDefinition);
        }
        return Math.max(1, threads);
    }

    public int getMaxParallel() {
        if (machine instanceof ParallelMachine parallelMachine) {
            return parallelMachine.getMaxParallel();
        }
        if (machine instanceof WorkableElectricMultiblockMachine workable) {
            return workable.getParallelHatch()
                    .map(IParallelHatch::getCurrentParallel)
                    .orElse(1);
        }
        return 1;
    }

    @Override
    public void serverTick() {
        if (usesGtceuLogic()) {
            super.serverTick();
            return;
        }
        MetaMachine metaMachine = (MetaMachine) this.machine;
        if (metaMachine.getLevel() == null || metaMachine.getLevel().isClientSide) return;
        boolean changed = false;
        boolean progressed = false;
        boolean waiting = false;
        boolean isMachineEnabled = !(machine instanceof WorkableMultiblockMachine workable) ||
                workable.isWorkingEnabled();

        if (isMachineEnabled) {
            Iterator<GTNARecipeUtils.ActiveRecipe> iterator = activeRecipes.iterator();
            while (iterator.hasNext()) {
                GTNARecipeUtils.ActiveRecipe active = iterator.next();
                TickResult tickResult = tickRecipe(active);
                if (tickResult == TickResult.COMPLETE) {
                    completeRecipe(active);
                    throttle.markDirty();
                    waitReasons.remove(active);
                    iterator.remove();
                    changed = true;
                    progressed = true;
                } else if (tickResult == TickResult.ABORTED) {
                    waitReasons.remove(active);
                    iterator.remove();
                    changed = true;
                } else if (tickResult == TickResult.PROGRESSED) {
                    progressed = true;
                } else {
                    waiting = true;
                }
            }
        }

        if (isMachineEnabled) {
            int maxThreads = getMaxThreads();
            int currentParallel = getMaxParallel();
            boolean limitUniqueRecipe = currentParallel > 1;

            if (activeRecipes.size() < maxThreads && throttle.shouldSearch()) {
                int searchLimit = 30;
                boolean started = false;
                List<GTRecipe> possibleRecipes = search.collectPossibleRecipes(searchLimit);
                for (GTRecipe validRecipe : possibleRecipes) {
                    // EN: keep starting the same recipe while threads are free and inputs last, so one search fills
                    // every free thread instead of one per tick.
                    // PT: continua iniciando a mesma receita enquanto houver thread livre e entrada, para uma busca
                    // preencher todas as threads livres em vez de uma por tick.
                    // ZH: 在有空闲线程且输入足够时持续启动同一配方，使一次搜索填满所有空闲线程，而不是每 tick 一个。
                    while (activeRecipes.size() < maxThreads &&
                            !(limitUniqueRecipe && isRecipeAlreadyActive(validRecipe)) &&
                            tryStartRecipe(validRecipe)) {
                        changed = true;
                        progressed = true;
                        started = true;
                    }
                    if (activeRecipes.size() >= maxThreads) break;
                }
                throttle.onSearched(started);
            }
        }

        updateAggregateState(progressed, waiting);
        if (changed || (!activeRecipes.isEmpty() && metaMachine.getOffsetTimer() % 20 == 0)) {
            metaMachine.markDirty();
        }
    }

    private TickResult tickRecipe(GTNARecipeUtils.ActiveRecipe active) {
        if (active == null || active.recipe == null) return TickResult.ABORTED;

        ActionResult conditions = RecipeHelper.checkConditions(active.recipe, this);
        if (!conditions.isSuccess()) return waitFor(active, conditions, "gtceu.recipe_logic.condition_fails");

        if (active.recipe.hasTick()) {
            ActionResult match = RecipeHelper.matchTickRecipe((IRecipeCapabilityHolder) machine, active.recipe);
            if (!match.isSuccess()) return waitFor(active, match, "gtceu.recipe_logic.insufficient_in");

            ActionResult input = RecipeHelper.handleTickRecipeIO((IRecipeCapabilityHolder) machine,
                    active.recipe, IO.IN, active.chanceCaches);
            if (!input.isSuccess()) return waitFor(active, input, "gtceu.recipe_logic.insufficient_in");

            ActionResult output = RecipeHelper.handleTickRecipeIO((IRecipeCapabilityHolder) machine,
                    active.recipe, IO.OUT, active.chanceCaches);
            if (!output.isSuccess()) return waitFor(active, output, "gtceu.recipe_logic.insufficient_out");
        }

        if (!machine.onWorking()) return TickResult.ABORTED;
        waitReasons.remove(active);
        return active.update() ? TickResult.COMPLETE : TickResult.PROGRESSED;
    }

    private TickResult waitFor(GTNARecipeUtils.ActiveRecipe active, ActionResult result, String fallbackKey) {
        Component reason = result.reason();
        waitReasons.put(active, reason.getString().isEmpty() ? Component.translatable(fallbackKey) : reason);
        return TickResult.WAITING;
    }

    private void updateAggregateState(boolean progressed, boolean waiting) {
        if (activeRecipes.isEmpty()) {
            progress = 0;
            duration = 0;
            isActive = false;
            setStatus(Status.IDLE);
            lastRecipe = null;
            return;
        }

        GTNARecipeUtils.ActiveRecipe representative = activeRecipes.get(0);
        progress = representative.progress;
        duration = representative.maxProgress;
        lastRecipe = representative.recipe;
        isActive = progressed;
        if (progressed) {
            setStatus(Status.WORKING);
        } else if (waiting) {
            Component reason = waitReasons.isEmpty() ? Component.translatable("gtceu.recipe_logic.insufficient_in") :
                    waitReasons.values().iterator().next();
            setWaiting(reason);
        } else {
            setStatus(Status.SUSPEND);
        }
    }

    private enum TickResult {
        PROGRESSED,
        WAITING,
        COMPLETE,
        ABORTED
    }

    private boolean tryStartRecipe(GTRecipe recipe) {
        if (!search.isConfiguredRecipeTypeAllowed(recipe.getType())) return false;
        int remainingBudget = Integer.MAX_VALUE;
        if (machine instanceof UniversalFactoryMachine factory &&
                !"LEGACY".equals(GTNABalance.getUniversalFactory().scalingMode)) {
            long occupied = 0;
            for (GTNARecipeUtils.ActiveRecipe active : activeRecipes) {
                occupied += Math.max(1, active.recipe.parallels);
            }
            remainingBudget = UniversalFactoryBudget.remaining(factory.getOperationCapacity(), occupied);
            if (remainingBudget == 0) return false;
        }
        GTRecipe recipeToRun = preparer.prepare(recipe, getMaxParallel(), remainingBudget);
        if (recipeToRun == null) return false;
        int threads = getMaxThreads();
        if (threads > 1) {
            // EN: threads share the machine's power: each one overclocks up to its share of the energy input.
            // PT: as threads dividem a energia da máquina: cada uma faz overclock até a sua parte da entrada.
            // ZH: 线程共享机器的能量：每个线程最多超频到其分得的能量输入份额。
            long share = ThreadEnergyBudget.budget(machine) / threads;
            recipeToRun = ThreadEnergyBudget.downclock(recipe, recipeToRun, share);
            if (recipeToRun == null) return false;
        }
        if (!fitsEnergyBudget(recipeToRun)) return false;

        if (!RecipeHelper.matchContents((IRecipeCapabilityHolder) machine, recipeToRun).isSuccess()) {
            return false;
        }

        // Mirror the pattern's mode onto the controller's activeRecipeType so the UI tab,
        // machine mode display and tick subscriptions reflect what is actually running.
        // Routing itself is per-slot (see gtna$slotAcceptsRecipe); this is display-only.
        //
        // Policy (chosen deliberately): the mode pinned on the pattern-buffer slot that serves
        // this recipe wins, because that is what the player asked for; AUTO slots fall back to the
        // recipe's own type. With several threads of different types the global activeRecipeType
        // will alternate between them — that is inherent to the field being global.
        String mirrorModeId = modeMirror.resolvePatternBufferModeId(recipeToRun);
        if (mirrorModeId != null && machine instanceof IPatternBufferModeHost host) {
            if (!host.gtna$applyPatternBufferMode(mirrorModeId, recipeToRun)) {
                // A pin is guaranteed by gtna$slotAcceptsRecipe to match the recipe's type, but it
                // may be a stale id that no machine mode resolves to anymore. Falling back to the
                // exact type keeps the mirror alive instead of silently disabling it.
                modeMirror.applyRecipeTypeMode(host, recipeToRun);
            }
        }

        if (!machine.beforeWorking(recipeToRun)) return false;

        var threadChanceCaches = makeChanceCaches();
        ActionResult result = RecipeHelper.handleRecipeIO((IRecipeCapabilityHolder) machine, recipeToRun, IO.IN,
                threadChanceCaches);
        if (result.isSuccess()) {
            GTNARecipeUtils.ActiveRecipe active = new GTNARecipeUtils.ActiveRecipe(
                    recipeToRun,
                    recipeToRun.duration,
                    threadChanceCaches);
            this.activeRecipes.add(active);
            modeMirror.notifyPatternBufferProviders(recipeToRun);
            return true;
        }
        return false;
    }

    private boolean isRecipeAlreadyActive(GTRecipe recipe) {
        if (recipe.id == null) return false;
        for (GTNARecipeUtils.ActiveRecipe active : activeRecipes) {
            if (active.recipe.id != null && active.recipe.id.equals(recipe.id)) {
                return true;
            }
        }
        return false;
    }

    /** Every input or output change of the machine lands here (GTCEu handler subscriptions). */
    @Override
    public void updateTickSubscription() {
        throttle.markDirty();
        super.updateTickSubscription();
    }

    /** The recipe one new thread would run (parallel, overclock and hatch modifiers), or null; for GameTests. */
    @Nullable
    public GTRecipe prepareForThread(GTRecipe recipe) {
        return preparer.prepare(recipe, getMaxParallel(), Integer.MAX_VALUE);
    }

    /**
     * Whether this tick runs GTCEu's single-recipe logic: a foreign multiblock without extra threads, or one whose
     * GTCEu recipe is still running when a Thread Hatch arrives (it finishes before threads take over, so its
     * consumed inputs are not lost).
     */
    private boolean usesGtceuLogic() {
        if (!gtceuSingleThread || !activeRecipes.isEmpty()) return false;
        return getMaxThreads() <= 1 || (lastRecipe != null && !isIdle());
    }

    /** Whether GTCEu's own single-recipe logic is running a recipe right now (no thread is active). */
    public boolean isRunningGtceuRecipe() {
        return gtceuSingleThread && activeRecipes.isEmpty() && lastRecipe != null && isWorking();
    }

    /**
     * Whether this logic is running threads: always for GTNA's own machines; for a GTCEu multiblock only while a
     * Thread Hatch gives extra threads or threads are still running. Otherwise callers treat it as GTCEu's logic.
     */
    public boolean isThreadMode() {
        return !gtceuSingleThread || !activeRecipes.isEmpty() || getMaxThreads() > 1;
    }

    public boolean isGtceuSingleThread() {
        return gtceuSingleThread;
    }

    /** Number of threads that could not progress on their last tick. */
    public int getWaitingThreadCount() {
        return waitReasons.size();
    }

    /** Why {@code active} could not progress on its last tick, or {@code null} when it ran. */
    public @Nullable Component getWaitReason(GTNARecipeUtils.ActiveRecipe active) {
        return waitReasons.get(active);
    }

    /** Whether {@code recipe} can start next to the active threads within the machine's EU/t input. */
    public boolean fitsEnergyBudget(GTRecipe recipe) {
        return ThreadEnergyBudget.fits(machine, activeRecipes, recipe);
    }

    /** Recipe searches run since load; GameTests read it to check the throttle. */
    public long getSearchCount() {
        return throttle.getSearchCount();
    }

    private void completeRecipe(GTNARecipeUtils.ActiveRecipe active) {
        if (active != null && active.recipe != null) {
            machine.afterWorking();
            RecipeHelper.handleRecipeIO((IRecipeCapabilityHolder) machine, active.recipe, IO.OUT, active.chanceCaches);
        }
    }

    @Override
    public void saveCustomPersistedData(@NotNull CompoundTag tag, boolean forDrop) {
        super.saveCustomPersistedData(tag, forDrop);
        ListTag recipesTag = new ListTag();
        for (GTNARecipeUtils.ActiveRecipe active : activeRecipes) {
            if (active == null || active.recipe == null || active.recipe.id == null) continue;
            CompoundTag activeTag = new CompoundTag();
            activeTag.put("Recipe", GTNAUtil.serializeNBT(active.recipe));
            activeTag.putInt("Progress", active.progress);
            activeTag.putInt("MaxProgress", active.maxProgress);
            recipesTag.add(activeTag);
        }
        tag.put("ActiveRecipes", recipesTag);
        tag.putInt("ThreadsFormat", THREADS_FORMAT);
    }

    public List<Component> getRecipeDisplayInfo() {
        return ThreadDisplay.lines(activeRecipes, waitReasons);
    }

    public List<GTNARecipeUtils.ActiveRecipe> getActiveRecipes() {
        return this.activeRecipes;
    }

    @Override
    public void loadCustomPersistedData(@NotNull CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        activeRecipes.clear();
        waitReasons.clear();
        // EN: format 0 (no key) is the pre-versioning layout; it is read the same way. Bump THREADS_FORMAT and
        // branch here when the layout changes, so old worlds keep their running threads.
        // PT: formato 0 (sem a chave) é o layout anterior à versão; é lido do mesmo jeito. Ao mudar o layout, subir
        // THREADS_FORMAT e tratar aqui, para mundos antigos manterem as threads em andamento.
        // ZH: 格式 0（无此键）为版本化之前的布局，读取方式相同。布局变化时提升 THREADS_FORMAT 并在此分支处理，
        // 以便旧存档保留正在运行的线程。
        int format = tag.getInt("ThreadsFormat");
        if (format > THREADS_FORMAT) {
            GTNACORE.LOGGER.warn("Recipe threads saved by a newer GTNA (format {}); reading them as format {}",
                    format, THREADS_FORMAT);
        }
        ListTag recipesTag = tag.getList("ActiveRecipes", Tag.TAG_COMPOUND);
        for (int i = 0; i < recipesTag.size(); i++) {
            CompoundTag activeTag = recipesTag.getCompound(i);
            GTRecipe recipe = GTNAUtil.deserializeNBT(activeTag.get("Recipe"));
            if (recipe == null || !search.isAllowedRecipeType(recipe, machine.getRecipeTypes())) continue;
            int maxProgress = Math.max(1, activeTag.getInt("MaxProgress"));
            int savedProgress = Math.min(activeTag.getInt("Progress"), maxProgress - 1);
            activeRecipes.add(new GTNARecipeUtils.ActiveRecipe(recipe, savedProgress, maxProgress,
                    makeChanceCaches()));
        }
        // EN: Block entity NBT loads before setLevel(). setStatus() here reaches isRecipeLogicAvailable(), which builds
        // the controller's MultiblockState with a null level and keeps it: every async pattern check then threw an
        // NPE (~14,700 per 10 min on the reference factory). Apply the status once the machine is in its level.
        // PT: O NBT do bloco carrega antes do setLevel(). setStatus() aqui chega a isRecipeLogicAvailable(), que cria o
        // MultiblockState do controlador com nível nulo e o guarda: toda checagem assíncrona do padrão lançava NPE
        // (~14.700 a cada 10 min na fábrica de referência). O status é aplicado quando a máquina já está no nível.
        // ZH: 方块实体 NBT 在 setLevel() 之前加载。此处调用 setStatus() 会进入 isRecipeLogicAvailable()，以空 level
        // 创建并保留控制器的 MultiblockState，之后每次异步结构检查都抛出 NPE（参考工厂每 10 分钟约 14,700 次）。
        // 因此在机器进入 level 后再应用状态。
        if (machine.self().getLevel() == null) {
            pendingLoadState = true;
            return;
        }
        if (gtceuSingleThread && activeRecipes.isEmpty()) return;
        updateAggregateState(false, !activeRecipes.isEmpty());
    }

    @Override
    public void onMachineLoad() {
        super.onMachineLoad();
        if (pendingLoadState) {
            pendingLoadState = false;
            if (!(gtceuSingleThread && activeRecipes.isEmpty())) {
                updateAggregateState(false, !activeRecipes.isEmpty());
            }
        }
    }
}
