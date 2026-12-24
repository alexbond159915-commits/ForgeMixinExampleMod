package com.example.examplemod.plant;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

final class BlockAssemblyLine extends BlockPlant {
    static final PropertyBool ASSEMBLED=PropertyBool.create("assembled");
    static final AxisAlignedBB TABLE=new AxisAlignedBB(0,0,0,1,.97,1);

    BlockAssemblyLine() {
        super(Plant.ASSEMBLY_LINE);
        setLightOpacity(0);
        setDefaultState(getDefaultState().withProperty(ASSEMBLED,false));
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this,FACING,ASSEMBLED);
    }

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess view, BlockPos pos) {
        return state.withProperty(ASSEMBLED,AssemblyStructure.detect(view,pos,state.getValue(FACING))!=AssemblyStructure.NONE);
    }

    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess view, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess view, BlockPos pos) {
        return getActualState(state,view,pos).getValue(ASSEMBLED) ? TABLE : FULL_BLOCK_AABB;
    }

    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world,pos,state);
        if (world.isRemote) world.markBlockRangeForRenderUpdate(pos.add(-1,0,-1),pos.add(1,1,1));
    }
}
