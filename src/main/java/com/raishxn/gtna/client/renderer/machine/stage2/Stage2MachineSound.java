package com.raishxn.gtna.client.renderer.machine.stage2;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IWorkableMultiController;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;

import com.raishxn.gtna.GTNACORE;

import java.util.HashMap;
import java.util.Map;

/**
 * // EN: Client sound controller for Stage 2 (Waves 1-7) GTNA multiblocks (partida / loop / parada).
 * // PT: Controlador de som cliente para os multiblocos da Etapa 2 (Ondas 1-7) do GTNA (partida / loop / parada).
 * // ZH: GTNA 第二阶段（第1-7波）多方块客户端音效控制器（启动 / 循环 / 停止）。
 */
@OnlyIn(Dist.CLIENT)
public final class Stage2MachineSound {

    private static final Map<BlockPos, Entry> TRACKED = new HashMap<>();
    private static final Map<BlockPos, Loop> LOOPS = new HashMap<>();

    private record Entry(String id, IMultiController controller) {}

    private Stage2MachineSound() {}

    public static void track(String machineId, IMultiController controller) {
        if (controller == null || controller.self() == null) return;
        BlockPos pos = controller.self().getPos().immutable();
        TRACKED.putIfAbsent(pos, new Entry(machineId, controller));
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TRACKED.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        var it = TRACKED.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            BlockPos pos = e.getKey();
            IMultiController c = e.getValue().controller();
            String id = e.getValue().id();
            if (c.self().isInValid() || c.self().getLevel() != level || !c.isFormed()) {
                stopLoop(pos);
                it.remove();
                continue;
            }
            boolean working = c instanceof IWorkableMultiController w && w.getRecipeLogic().isWorking();
            Loop active = LOOPS.get(pos);
            if (working && active == null) {
                playOnce(id, "partida", pos);
                Loop loop = new Loop(sound(id, "loop"), Vec3.atCenterOf(pos), pos, id);
                LOOPS.put(pos, loop);
                Minecraft.getInstance().getSoundManager().play(loop);
            } else if (!working && active != null) {
                stopLoop(pos);
                playOnce(id, "parada", pos);
            }
        }
    }

    private static void stopLoop(BlockPos pos) {
        Loop old = LOOPS.remove(pos);
        if (old != null) old.finish();
    }

    private static void playOnce(String id, String kind, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
                sound(id, kind), SoundSource.BLOCKS, 0.8f, 1.0f,
                RandomSource.create(), c.x, c.y, c.z));
    }

    private static SoundEvent sound(String id, String kind) {
        return SoundEvent.createVariableRangeEvent(GTNACORE.id("stage2." + id + "." + kind));
    }

    private static final class Loop extends AbstractTickableSoundInstance {

        private final BlockPos key;
        private final String id;

        Loop(SoundEvent event, Vec3 pos, BlockPos key, String id) {
            super(event, SoundSource.BLOCKS, RandomSource.create());
            this.key = key;
            this.id = id;
            this.x = pos.x;
            this.y = pos.y;
            this.z = pos.z;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.65f;
        }

        void finish() {
            this.stop();
        }

        @Override
        public void tick() {
            Entry entry = TRACKED.get(key);
            if (entry == null || !entry.id().equals(id) || entry.controller().self().isInValid() ||
                    !entry.controller().isFormed()) {
                this.stop();
            }
        }
    }
}
