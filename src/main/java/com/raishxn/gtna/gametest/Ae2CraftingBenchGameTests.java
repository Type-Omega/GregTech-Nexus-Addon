package com.raishxn.gtna.gametest;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.common.data.GTItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageHelper;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.me.helpers.BaseActionSource;
import com.raishxn.gtna.GTNACORE;
import com.raishxn.gtna.ae2plan.GraphPlan;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;

/**
 * EN: D1 benchmark of AE2's crafting calculation (the baseline before any rewrite). Each case builds a real ME
 * network with pattern providers, stocks the base items, asks the crafting service for a plan and logs how many
 * server ticks and milliseconds the plan took. Heavy batch: run with {@code -Ptests=heavy} or {@code all}.
 * PT: benchmark D1 do cálculo de crafting do AE2 (a linha de base antes de reescrever). Cada caso monta uma rede ME
 * real com pattern providers, estoca os itens base, pede um plano e registra quantos ticks e milissegundos levou.
 * ZH: D1：AE2 合成计算的基准（重写之前的基线）。每个用例搭建真实 ME 网络与样板供应器，存入基础物品，请求合成计划，
 * 并记录所用的服务器刻数和毫秒数。
 */
@PrefixGameTestTemplate(false)
@GameTestHolder("gtna")
public final class Ae2CraftingBenchGameTests {

    private static final String TEMPLATE = "empty_16";
    private static final String BATCH = "heavy";
    private static final int PLAN_TIMEOUT_TICKS = 4000;

    private Ae2CraftingBenchGameTests() {}

    /** One pattern: {@code output <- inputs} (processing pattern, items only). */
    private record Pattern(ItemStack[] inputs, ItemStack[] outputs) {}

    /** Linear chain: item[i+1] <- item[i], 32 steps deep. */
    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchLinearChain32(GameTestHelper helper) {
        List<Item> items = items(33);
        List<Pattern> patterns = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            patterns.add(new Pattern(new ItemStack[] { new ItemStack(items.get(i)) },
                    new ItemStack[] { new ItemStack(items.get(i + 1)) }));
        }
        new Bench(helper, "linear_chain_32", patterns, List.of(new ItemStack(items.get(0), 64)),
                items.get(32), 64).start();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchLattice8(GameTestHelper helper) {
        lattice(helper, 8);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchLattice12(GameTestHelper helper) {
        lattice(helper, 12);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchLattice16(GameTestHelper helper) {
        lattice(helper, 16);
    }

    /**
     * EN: catalyst: X <- A + C, returning C. One C in stock; the plan must reuse it.
     * PT: catalisador: X <- A + C, devolvendo C. Só um C no estoque; o plano deve reutilizá-lo.
     * ZH: 催化剂：X <- A + C 并返还 C。库存仅 1 个 C；计划必须重复使用它。
     */
    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchCatalyst(GameTestHelper helper) {
        List<Item> items = items(3);
        Item a = items.get(0), c = items.get(1), x = items.get(2);
        List<Pattern> patterns = List.of(new Pattern(
                new ItemStack[] { new ItemStack(a), new ItemStack(c) },
                new ItemStack[] { new ItemStack(x), new ItemStack(c) }));
        new Bench(helper, "catalyst", patterns, List.of(new ItemStack(a, 64), new ItemStack(c, 1)), x, 16)
                .start();
    }

    /**
     * Width-2 lattice: a_k and b_k both need a_(k-1) + b_(k-1). The plan is a DAG with 2*depth patterns, but
     * AE2 expands it into a tree, so the node count grows like 2^depth.
     */
    /**
     * EN: same lattice, but each pattern yields 2, so the items needed stay small (about 1 per item and layer) while
     * AE2's tree still has about 2^depth nodes: this isolates the cost of expanding a DAG into a tree.
     * PT: mesma treliça, mas cada padrão rende 2, então a quantidade fica pequena (~1 por item e camada) e a árvore do
     * AE2 continua com ~2^depth nós: isola o custo de abrir um grafo em árvore.
     * ZH: 同样的格子，但每个样板产出 2 个，所需物品数量保持很小（每层每种约 1 个），而 AE2 的树仍有约 2^depth 个节点：
     * 以此单独衡量把有向无环图展开成树的代价。
     */
    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchSharedLattice12(GameTestHelper helper) {
        lattice(helper, 12, 2);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchSharedLattice16(GameTestHelper helper) {
        lattice(helper, 16, 2);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchSharedLattice20(GameTestHelper helper) {
        lattice(helper, 20, 2);
    }

    /**
     * EN: alternatives: every item has two patterns (1 or 2 of the item below) and the bottom item is missing, so
     * no full plan exists; this measures how AE2 explores the alternatives before falling back to a simulation.
     * PT: alternativas: cada item tem dois padrões (1 ou 2 do item de baixo) e o item da base está em falta, então não
     * existe plano completo; mede como o AE2 percorre as alternativas antes de cair na simulação.
     * ZH: 备选样板：每个物品有两个样板（需要下层物品 1 个或 2 个），底层物品缺失，因此不存在完整计划；
     * 用于测量 AE2 在退回模拟之前如何遍历备选方案。
     */
    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchAlternatives8(GameTestHelper helper) {
        alternatives(helper, 8);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchAlternatives12(GameTestHelper helper) {
        alternatives(helper, 12);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchAlternatives16(GameTestHelper helper) {
        alternatives(helper, 16);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchParityMotorsLvMvHv(GameTestHelper helper) {
        var patterns = new ArrayList<Pattern>();
        var stock = new ArrayList<ItemStack>();
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (var motor : List.of(GTItems.ELECTRIC_MOTOR_LV, GTItems.ELECTRIC_MOTOR_MV, GTItems.ELECTRIC_MOTOR_HV)) {
            var crafting = recipes.stream()
                    .filter(r -> r.getResultItem(helper.getLevel().registryAccess()).is(motor.asItem()))
                    .min(java.util.Comparator.comparing(r -> r.getId().toString()));
            ItemStack[] inputs;
            if (crafting.isPresent()) {
                inputs = crafting.get().getIngredients().stream().filter(i -> !i.isEmpty())
                        .map(i -> i.getItems()[0].copy())
                        .toArray(ItemStack[]::new);
            } else {
                // EN: The pack moves the first LV motor from the crafting table to the Steam Manufacturer.
                // PT: O pack move o primeiro motor LV da bancada para o Fabricador a Vapor.
                // ZH: 整合包将首个 LV 电动马达从工作台移至蒸汽制造机。
                var recipe = helper.getLevel().getRecipeManager().getRecipes().stream()
                        .filter(r -> r.getId().getPath().endsWith("steam_manufacturer/electric_motor_lv_iron"))
                        .filter(GTRecipe.class::isInstance).map(GTRecipe.class::cast)
                        .filter(r -> RecipeHelper.getOutputItems(r).stream()
                                .anyMatch(stack -> stack.is(motor.asItem())))
                        .min(java.util.Comparator.comparing(r -> r.getId().toString()))
                        .orElseThrow(() -> new AssertionError("No recipe for " + motor.asItem()));
                inputs = RecipeHelper.getInputItems(recipe).stream().map(ItemStack::copy).toArray(ItemStack[]::new);
                helper.assertTrue(
                        inputs.length == 4 && java.util.Arrays.stream(inputs).mapToInt(ItemStack::getCount).sum() == 9,
                        "unexpected LV motor ingredients for " + recipe.getId());
                GTNACORE.LOGGER.info("[AE2 bench] motor recipe={}", recipe.getId());
            }
            stock.addAll(List.of(inputs));
            patterns.add(new Pattern(inputs, new ItemStack[] { motor.asStack() }));
        }
        var outputs = patterns.stream().map(p -> p.outputs()[0]).toArray(ItemStack[]::new);
        patterns.add(new Pattern(outputs, new ItemStack[] { new ItemStack(Items.DIAMOND) }));
        new Bench(helper, "motors_lv_mv_hv", patterns, stock, Items.DIAMOND, 1).start();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchCacheInvalidation(GameTestHelper helper) {
        simple(helper, "cache", false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchCraftLessFallback(GameTestHelper helper) {
        simple(helper, "craft_less", false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = PLAN_TIMEOUT_TICKS + 400, batch = BATCH)
    public static void ae2BenchByproductFallback(GameTestHelper helper) {
        simple(helper, "byproduct", true);
    }

    private static void simple(GameTestHelper helper, String name, boolean extra) {
        ItemStack output = new ItemStack(Items.DIAMOND);
        var outputs = extra ? new ItemStack[] { output, new ItemStack(Items.COAL) } : new ItemStack[] { output };
        var pattern = new Pattern(new ItemStack[] { new ItemStack(Items.STONE) }, outputs);
        new Bench(helper, name, List.of(pattern), List.of(new ItemStack(Items.STONE, 8)), Items.DIAMOND, 2).start();
    }

    private static void alternatives(GameTestHelper helper, int depth) {
        List<Item> items = items(depth + 2);
        List<Pattern> patterns = new ArrayList<>();
        for (int k = 1; k <= depth; k++) {
            ItemStack out = new ItemStack(items.get(k));
            patterns.add(new Pattern(new ItemStack[] { new ItemStack(items.get(k - 1)) }, new ItemStack[] { out }));
            patterns.add(new Pattern(new ItemStack[] { new ItemStack(items.get(k - 1), 2) },
                    new ItemStack[] { out.copy() }));
        }
        // The stock is an unrelated item: the bottom item[0] is never available.
        new Bench(helper, "alternatives_" + depth, patterns, List.of(new ItemStack(items.get(depth + 1), 1)),
                items.get(depth), 1).start();
    }

    private static void lattice(GameTestHelper helper, int depth) {
        lattice(helper, depth, 1);
    }

    private static void lattice(GameTestHelper helper, int depth, int yield) {
        List<Item> items = items(2 * (depth + 1));
        List<Pattern> patterns = new ArrayList<>();
        for (int k = 1; k <= depth; k++) {
            ItemStack[] in = { new ItemStack(items.get(2 * (k - 1))), new ItemStack(items.get(2 * (k - 1) + 1)) };
            patterns.add(new Pattern(in, new ItemStack[] { new ItemStack(items.get(2 * k), yield) }));
            patterns.add(new Pattern(in, new ItemStack[] { new ItemStack(items.get(2 * k + 1), yield) }));
        }
        int base = yield == 1 ? 1 << (depth - 1) : 64;
        new Bench(helper, (yield == 1 ? "lattice_" : "shared_lattice_") + depth, patterns,
                List.of(new ItemStack(items.get(0), base), new ItemStack(items.get(1), base)),
                items.get(2 * depth), 1).start();
    }

    /** The first {@code count} vanilla items (stable registry order), used only as distinct AE2 keys. */
    private static List<Item> items(int count) {
        List<Item> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (item == Items.AIR || !"minecraft".equals(id.getNamespace())) continue;
            if (new ItemStack(item).getMaxStackSize() < 64) continue;
            out.add(item);
            if (out.size() == count) break;
        }
        return out;
    }

    /** Tick-driven run: wait for the grid, stock, plan, log. */
    private static final class Bench {

        private final GameTestHelper helper;
        private final String name;
        private final List<Pattern> patterns;
        private final List<ItemStack> stock;
        private final AEItemKey target;
        private final long amount;
        private final IActionSource source = new BaseActionSource();
        private final List<BlockPos> providers = new ArrayList<>();

        private IGrid grid;
        private Future<ICraftingPlan> plan;
        private long startNanos;
        private long startTick;
        private boolean finished;
        private ICraftingPlan baseline;
        private volatile boolean planned;
        private ICraftingPlan previous;
        private int repeat;

        // EN: Only the impossible binary chains allow different ties. Audit each plan against its own material flow.
        // PT: Só as cadeias binárias impossíveis aceitam desempates diferentes. Confere o fluxo de cada plano.
        // ZH: 仅无解的二叉链允许不同的平局选择，逐个核对计划的物料流。
        private void checkImpossibleChain(ICraftingPlan result, boolean deterministic) {
            int depth = patterns.size() / 2;
            var keys = items(depth + 2);
            long demand = 1;
            long bytes = 8 * ((1L << (depth + 1)) - 1) + 1;
            if (!result.simulation() || !result.multiplePaths() || !result.usedItems().isEmpty() ||
                    !result.emittedItems().isEmpty() || result.patternTimes().size() != depth ||
                    !result.finalOutput().equals(new GenericStack(target, 1)))
                throw new AssertionError("invalid chain header");
            for (int k = depth; k > 0; k--) {
                var key = AEItemKey.of(keys.get(k));
                var options = grid.getCraftingService().getCraftingFor(key);
                if (options.size() != 2) throw new AssertionError("expected two recipes at " + k);
                var chosen = options.stream().filter(result.patternTimes()::containsKey).toList();
                if (chosen.size() != 1) throw new AssertionError("expected one choice at " + k);
                var pattern = chosen.get(0);
                if (result.patternTimes().get(pattern) != demand) throw new AssertionError("wrong runs at " + k);
                var input = pattern.getInputs()[0];
                var stack = input.getPossibleInputs()[0];
                long cost = stack.amount() * input.getMultiplier();
                if (!stack.what().equals(AEItemKey.of(keys.get(k - 1))) || cost < 1 || cost > 2 ||
                        deterministic && cost != 1)
                    throw new AssertionError("unexpected input at " + k);
                bytes += demand;
                demand *= cost;
                bytes += demand;
            }
            if (result.missingItems().size() != 1 || result.missingItems().get(AEItemKey.of(keys.get(0))) != demand ||
                    result.bytes() != bytes)
                throw new AssertionError("expected missing=" + demand + " bytes=" + bytes + " got " + result.bytes());
        }

        private void restart() {
            planned = false;
            plan = null;
            finished = false;
        }

        private static boolean same(KeyCounter a, KeyCounter b) {
            if (a.size() != b.size()) return false;
            for (var e : a) if (e.getLongValue() != b.get(e.getKey())) return false;
            return true;
        }

        private int stocked;
        private long insertedOfCurrent;

        Bench(GameTestHelper helper, String name, List<Pattern> patterns, List<ItemStack> stock, Item target,
              long amount) {
            this.helper = helper;
            this.name = name;
            this.patterns = patterns;
            this.stock = stock;
            this.target = AEItemKey.of(target);
            this.amount = amount;
        }

        void start() {
            // A row of full-block AE2 nodes: energy cell, drive, then one provider per 9 patterns.
            BlockPos energy = new BlockPos(1, 2, 1);
            BlockPos drive = energy.east();
            helper.setBlock(energy, AEBlocks.CREATIVE_ENERGY_CELL.block());
            helper.setBlock(drive, AEBlocks.DRIVE.block());
            if (helper.getBlockEntity(drive) instanceof DriveBlockEntity d) {
                d.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_256K.stack());
                d.getInternalInventory().setItemDirect(1, AEItems.ITEM_CELL_256K.stack());
            }
            int count = (patterns.size() + 8) / 9;
            for (int p = 0; p < count; p++) {
                BlockPos pos = drive.east(p + 1);
                helper.setBlock(pos, AEBlocks.PATTERN_PROVIDER.block());
                providers.add(pos);
                if (!(helper.getBlockEntity(pos) instanceof PatternProviderBlockEntity provider)) {
                    helper.fail("no pattern provider at " + pos);
                    return;
                }
                var inv = provider.getLogic().getPatternInv();
                for (int slot = 0; slot < 9 && p * 9 + slot < patterns.size(); slot++) {
                    Pattern pattern = patterns.get(p * 9 + slot);
                    inv.setItemDirect(slot, PatternDetailsHelper.encodeProcessingPattern(
                            stacks(pattern.inputs()), stacks(pattern.outputs())));
                }
            }
            helper.onEachTick(this::tick);
        }

        private static GenericStack[] stacks(ItemStack[] items) {
            GenericStack[] out = new GenericStack[items.length];
            for (int i = 0; i < items.length; i++) out[i] = GenericStack.fromItemStack(items[i]);
            return out;
        }

        private PatternProviderBlockEntity firstProvider() {
            return (PatternProviderBlockEntity) helper.getBlockEntity(providers.get(0));
        }

        private void tick() {
            if (finished) return;
            try {
                step();
            } catch (Throwable failure) {
                finished = true;
                helper.fail(name + ": bench threw " + failure);
            }
        }

        private void step() throws Exception {
            if (plan == null) {
                if (grid == null) grid = firstProvider().getMainNode().getGrid();
                if (grid == null || !grid.getCraftingService().isCraftable(target)) {
                    if (helper.getTick() > 300) {
                        finished = true;
                        helper.fail(name + ": network never became ready (grid=" + grid + ")");
                    }
                    return;
                }
                // EN: the drive mounts its cells a few ticks after the grid forms; insert until all stock is in.
                // PT: o drive monta as células alguns ticks depois da rede; insere até todo o estoque entrar.
                // ZH: 驱动器在网络形成几刻后才挂载存储元件；持续插入直到全部入库。
                var storage = grid.getStorageService().getInventory();
                while (stocked < stock.size()) {
                    ItemStack s = stock.get(stocked);
                    long missing = s.getCount() - insertedOfCurrent;
                    long in = StorageHelper.poweredInsert(grid.getEnergyService(), storage, AEItemKey.of(s),
                            missing, source);
                    insertedOfCurrent += in;
                    if (insertedOfCurrent < s.getCount()) {
                        if (helper.getTick() > 300) {
                            finished = true;
                            helper.fail(name + ": stock " + s + " inserted only " + insertedOfCurrent);
                        }
                        return;
                    }
                    stocked++;
                    insertedOfCurrent = 0;
                }
                IGridNode node = firstProvider().getMainNode().getNode();
                ICraftingSimulationRequester requester = new GraphPlan.Probe() {

                    public boolean enabled() {
                        return baseline != null;
                    }

                    public void planned() {
                        planned = true;
                    }

                    @Override
                    public IActionSource getActionSource() {
                        return source;
                    }

                    @Override
                    public IGridNode getGridNode() {
                        return node;
                    }
                };
                startTick = helper.getTick();
                startNanos = System.nanoTime();
                plan = grid.getCraftingService().beginCraftingCalculation(helper.getLevel(), requester, target,
                        amount, name.equals("craft_less") ? CalculationStrategy.CRAFT_LESS :
                                CalculationStrategy.REPORT_MISSING_ITEMS);
                return;
            }
            long ticks = helper.getTick() - startTick;
            if (!plan.isDone()) {
                if (ticks > PLAN_TIMEOUT_TICKS) {
                    finished = true;
                    plan.cancel(true);
                    GTNACORE.LOGGER.info("[AE2 bench] case={} patterns={} result=TIMEOUT ticks>{}", name,
                            patterns.size(), PLAN_TIMEOUT_TICKS);
                    helper.fail(name + " timeout");
                }
                return;
            }
            finished = true;
            double ms = (System.nanoTime() - startNanos) / 1_000_000.0;
            ICraftingPlan result = plan.get();
            GTNACORE.LOGGER.info(
                    "[AE2 bench] case={} patterns={} amount={} ticks={} wall_ms={} bytes={} simulation={} missing={}",
                    name + (baseline == null ? "_ae2" : "_graph"), patterns.size(), amount, ticks,
                    String.format("%.1f", ms), result.bytes(),
                    result.simulation(), result.missingItems().size());
            if (baseline == null) {
                baseline = result;
                restart();
                return;
            }
            if (name.startsWith("alternatives_")) {
                if (!planned) throw new AssertionError("unexpected fallback");
                checkImpossibleChain(baseline, false);
                checkImpossibleChain(result, true);
                if (previous == null) {
                    previous = result;
                    restart();
                    return;
                }
                if (!previous.patternTimes().equals(result.patternTimes()))
                    throw new AssertionError("unstable pattern choice");
                helper.succeed();
                return;
            }
            if (name.equals("cache") && repeat == 1) {
                if (!planned || result.simulation() || result.usedItems().get(AEItemKey.of(Items.STONE)) != 6 ||
                        result.patternTimes().equals(baseline.patternTimes()))
                    throw new AssertionError("stale pattern after replacement");
                helper.succeed();
                return;
            }
            boolean fallback = name.equals("craft_less") || name.equals("byproduct");
            if (planned == fallback || !baseline.patternTimes().equals(result.patternTimes()) ||
                    baseline.bytes() != result.bytes() ||
                    !same(baseline.usedItems(), result.usedItems()) ||
                    !same(baseline.missingItems(), result.missingItems()) ||
                    !same(baseline.emittedItems(), result.emittedItems()) ||
                    baseline.simulation() != result.simulation() ||
                    baseline.multiplePaths() != result.multiplePaths() ||
                    !baseline.finalOutput().equals(result.finalOutput())) {
                helper.fail(name + " parity planned=" + planned + " times=" +
                        baseline.patternTimes().equals(result.patternTimes()) + " used=" +
                        same(baseline.usedItems(), result.usedItems()) + " missing=" +
                        same(baseline.missingItems(), result.missingItems()) + " bytes=" + baseline.bytes() + "/" +
                        result.bytes());
                return;
            }
            if (name.equals("cache")) {
                var logic = firstProvider().getLogic();
                logic.getPatternInv().setItemDirect(0, PatternDetailsHelper.encodeProcessingPattern(
                        stacks(new ItemStack[] { new ItemStack(Items.STONE, 3) }),
                        stacks(new ItemStack[] { new ItemStack(Items.DIAMOND) })));
                logic.updatePatterns();
                repeat++;
                restart();
                return;
            }
            helper.succeed();
        }
    }
}
