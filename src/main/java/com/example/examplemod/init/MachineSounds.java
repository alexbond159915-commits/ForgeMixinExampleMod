package com.example.examplemod.init;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class MachineSounds {
    public static final SoundEvent CRANK = sound("crank");
    public static final SoundEvent EXHAUST = sound("exhaust");
    public static final SoundEvent VALVE = sound("valve");
    private static final SoundEvent BOILER = sound("boiler");
    private static final SoundEvent PUMP = sound("pump");
    private static final SoundEvent MILL = sound("mill");
    private static final SoundEvent DRAWER = sound("drawer");
    private static final SoundEvent ASSEMBLER = sound("assembler");

    private MachineSounds() {}

    private static SoundEvent sound(String name) {
        ResourceLocation id = new ResourceLocation(ExampleMod.MODID, "machine." + name);
        return new SoundEvent(id).setRegistryName(id);
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(CRANK, EXHAUST, VALVE, BOILER, PUMP, MILL, DRAWER, ASSEMBLER);
    }

    public static void play(TileEntity tile, SoundEvent event, float volume, float pitch) {
        World world = tile.getWorld();
        if (world != null && !world.isRemote) {
            world.playSound(null, tile.getPos(), event, SoundCategory.BLOCKS, volume, pitch);
        }
    }

    // Short, local mechanical strokes. No persistent loops survive a stop or unload.
    public static int work(TileEntityWorkshop tile) {
        switch (tile.kind()) {
            case BOILER: play(tile, BOILER, 0.22F, 1F); return 33;
            case PUMP: play(tile, PUMP, 0.28F, 1F); return 20;
            case MILL: play(tile, MILL, 0.33F, 1F); return 22;
            case DRAWER: play(tile, DRAWER, 0.25F, 1F); return 24;
            case ASSEMBLER: play(tile, ASSEMBLER, 0.32F, 1F); return 16;
            default: return 0;
        }
    }
}
