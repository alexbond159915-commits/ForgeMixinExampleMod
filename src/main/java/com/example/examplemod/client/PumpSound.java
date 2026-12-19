package com.example.examplemod.client;

import com.example.examplemod.init.MachineSounds;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import com.example.examplemod.workshop.Machine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

/** One quiet, positional loop per nearby pump, even when it restarts mid-fade. */
@SideOnly(Side.CLIENT)
final class PumpSound extends MovingSound {
    private static final Map<TileEntityWorkshop, WeakReference<PumpSound>> LOOPS = new WeakHashMap<>();
    private static final float VOLUME = 0.15F;
    private final TileEntityWorkshop pump;

    private PumpSound(TileEntityWorkshop pump) {
        super(MachineSounds.PUMP, SoundCategory.BLOCKS);
        this.pump = pump;
        BlockPos pos = pump.getPos();
        xPosF = pos.getX() + 0.5F;
        yPosF = pos.getY() + 0.5F;
        zPosF = pos.getZ() + 0.5F;
        repeat = true;
        repeatDelay = 0;
        volume = 0.015F;
        // Nearby motors should not run in perfect phase.
        pitch = 0.98F + Math.floorMod(pos.hashCode(), 41) * 0.001F;
    }

    private static boolean nearby(TileEntityWorkshop pump) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player != null && mc.world == pump.getWorld() && !pump.isInvalid()
                && pump.getDistanceSq(mc.player.posX, mc.player.posY, mc.player.posZ) < 16D * 16D;
    }

    static void ensurePlaying(TileEntityWorkshop pump) {
        if (!nearby(pump)) return;
        SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
        WeakReference<PumpSound> ref = LOOPS.get(pump);
        PumpSound sound = ref == null ? null : ref.get();
        if (sound != null && !sound.isDonePlaying() && handler.isSoundPlaying(sound)) return;
        sound = new PumpSound(pump);
        LOOPS.put(pump, new WeakReference<>(sound));
        handler.playSound(sound);
    }

    @Override public void update() {
        if (!nearby(pump) || pump.kind() != Machine.PUMP) {
            donePlaying = true;
        } else if (pump.panel() > 0) {
            volume = Math.min(VOLUME, volume + 0.018F);
        } else {
            volume = Math.max(0F, volume - 0.03F);
            donePlaying = volume == 0F;
        }
    }
}
