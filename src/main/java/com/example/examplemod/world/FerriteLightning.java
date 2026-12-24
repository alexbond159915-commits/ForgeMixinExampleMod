package com.example.examplemod.world;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.init.ModBlocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public final class FerriteLightning {
    private FerriteLightning() {}

    // Vanilla storms and /summon put bolts in weatherEffects, not the normal entity list.
    @SubscribeEvent public static void onWeather(TickEvent.WorldTickEvent event) {
        World world=event.world;
        if (world.isRemote || event.phase!=TickEvent.Phase.END) return;
        for (Entity effect:world.weatherEffects) {
            if (!(effect instanceof EntityLightningBolt) || effect.isDead) continue;
            EntityLightningBolt bolt=(EntityLightningBolt)effect;
            if (bolt.getEntityData().getBoolean("examplemod.ferriteChecked")) continue;
            bolt.getEntityData().setBoolean("examplemod.ferriteChecked",true);
            BlockPos hit=new BlockPos(bolt.posX,bolt.posY,bolt.posZ);
            if (!world.isBlockLoaded(hit)) continue;
            if (world.getBlockState(hit).getBlock()!=ModBlocks.FERRITE_MAGNET_BLANK_BLOCK) {
                if (world.getBlockState(hit).isFullCube()) continue;
                hit=hit.down();
            }
            if (world.getBlockState(hit).getBlock()!=ModBlocks.FERRITE_MAGNET_BLANK_BLOCK) continue;
            // 1.12.2 EntityLightningBolt.effectOnly. Ignore visual skeleton-trap flashes.
            boolean visual=ObfuscationReflectionHelper.getPrivateValue(EntityLightningBolt.class,bolt,"field_184529_d");
            if (!visual) world.setBlockState(hit,ModBlocks.FERRITE_MAGNET_BLOCK.getDefaultState(),3);
        }
    }
}
