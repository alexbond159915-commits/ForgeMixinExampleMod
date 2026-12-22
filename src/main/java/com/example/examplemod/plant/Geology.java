package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockBase;
import com.example.examplemod.block.BlockOreBase;
import com.example.examplemod.block.BlockPowerCable;
import com.example.examplemod.init.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;
import java.util.Random;

public final class Geology implements IWorldGenerator {
    public static Block stage, aluminiumCable, borax, frame;
    public static Block bed, piston, receiver, fins, joint, regulator;
    public static Block window, shell, jacket, agitator, reflux, skid, trestle, tray;

    public static void registerBlocks() {
        for (Mineral mineral : Mineral.values()) {
            mineral.ore = new BlockOreBase(mineral.id + "_ore", ExampleMod.CREATIVE_TAB,
                    () -> Item.getByNameOrId(ExampleMod.MODID + ":" + mineral.id))
                    .setSoundType(SoundType.STONE).setHardness(3F).setResistance(4F);
            mineral.ore.setHarvestLevel("pickaxe", mineral.level);
        }
        borax = new BlockOreBase("borax_ore", ExampleMod.CREATIVE_TAB,
                () -> Item.getByNameOrId(ExampleMod.MODID + ":borax")).setSoundType(SoundType.STONE).setHardness(3F);
        borax.setHarvestLevel("pickaxe", 1);
        for (Plant kind : Plant.values()) kind.block = kind==Plant.ASSEMBLY_LINE ? new BlockAssemblyLine() : new BlockPlant(kind);
        stage = new BlockBase(Material.IRON, "tower_stage", ExampleMod.MACHINES_TAB)
                .setSoundType(SoundType.METAL).setHardness(3F).setResistance(6F);
        stage.setHarvestLevel("pickaxe", 1);
        frame = new BlockAssemblyFrame()
                .setSoundType(SoundType.METAL).setHardness(4F).setResistance(6F);
        frame.setHarvestLevel("pickaxe", 1);
        aluminiumCable = new BlockPowerCable("aluminium_cable");
        window=new BlockReactorPart("sight_vessel");
        shell=new BlockReactorPart("pressure_shell");
        jacket=new BlockReactorPart("thermal_jacket");
        agitator=new BlockReactorPart("agitator_head");
        reflux=new BlockReactorPart("reflux_head");
        skid=new BlockReactorPart("oil_skid");
        trestle=new BlockReactorPart("pump_trestle");
        tray=new BlockReactorPart("column_tray");
        bed=new BlockReactorPart("plant_bed");
        fins=new BlockReactorPart("cooling_bank");
        piston=new BlockReactorPart("compressor_head");
        receiver=new BlockReactorPart("air_receiver");
        joint=new BlockWeldJoint();
        regulator=new BlockRegulator();
    }

    @Override public void generate(Random random, int x, int z, World world,
                                   IChunkGenerator generator, IChunkProvider provider) {
        if (world.provider.getDimension() != 0) return;
        for (Mineral m : Mineral.values())
            veins(world, random, x, z, m.ore, m.minY, m.maxY, m.attempts, m.size);
        veins(world, random, x, z, ModBlocks.WITHERITE_ORE, 8, 48, 3, 5);
        veins(world, random, x, z, borax, 15, 58, 3, 5);
    }

    private static void veins(World world, Random random, int x, int z, Block ore,
                              int lo, int hi, int attempts, int size) {
        WorldGenMinable vein = new WorldGenMinable(ore.getDefaultState(), size);
        for (int i = 0; i < attempts; i++) {
            BlockPos start = new BlockPos(x * 16 + random.nextInt(16),
                    lo + random.nextInt(hi - lo + 1), z * 16 + random.nextInt(16));
            vein.generate(world, random, start);
        }
    }
}
