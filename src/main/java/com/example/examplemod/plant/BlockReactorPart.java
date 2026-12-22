package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Removable hardware. Fluid, inventory and processing belong to the controller below. */
final class BlockReactorPart extends BlockBase {
    BlockReactorPart(String id) {
        super(Material.IRON,id,ExampleMod.MACHINES_TAB);
        setLightOpacity(0);
        setHardness(4F);
        setResistance(6F);
        setHarvestLevel("pickaxe",1);
        setSoundType(SoundType.METAL);
    }

    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (player.isSneaking()) return false;
        BlockPos base=ReactorStructure.controller(world,pos);
        if (base==null) return false;
        if (!world.isRemote && !player.isSpectator())
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_PLANT,world,base.getX(),base.getY(),base.getZ());
        return true;
    }
}
