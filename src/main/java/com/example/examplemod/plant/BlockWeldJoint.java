package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Weld state is saved in block metadata and resets when the part is placed again. */
final class BlockWeldJoint extends BlockBase {
    static final PropertyBool WELDED=PropertyBool.create("welded");

    BlockWeldJoint() {
        super(Material.ANVIL,"weld_joint",ExampleMod.MACHINES_TAB);
        setDefaultState(blockState.getBaseState().withProperty(WELDED,false));
        setHardness(4F);
        setResistance(6F);
        setHarvestLevel("pickaxe",1);
        setSoundType(SoundType.METAL);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this,WELDED); }
    @Override public int getMetaFromState(IBlockState state) { return state.getValue(WELDED)?1:0; }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(WELDED,(meta&1)!=0); }
    @Override public IBlockState getStateForPlacement(World world,BlockPos pos,EnumFacing side,
            float x,float y,float z,int meta,EntityLivingBase placer) { return getDefaultState(); }
}
