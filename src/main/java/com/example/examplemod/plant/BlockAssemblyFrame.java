package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockBase;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import static com.example.examplemod.plant.BlockAssemblyLine.ASSEMBLED;

final class BlockAssemblyFrame extends BlockBase {
    private static final AxisAlignedBB DECK=new AxisAlignedBB(0,0,0,1,.75,1);
    private static final AxisAlignedBB POST=new AxisAlignedBB(.08,0,.08,.92,.78,.92);
    private static final AxisAlignedBB RIM=new AxisAlignedBB(0,0,0,1,.0625,1);

    BlockAssemblyFrame() {
        super(Material.IRON,"assembly_frame",ExampleMod.MACHINES_TAB);
        setDefaultState(blockState.getBaseState().withProperty(ASSEMBLED,false));
        setLightOpacity(0);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this,ASSEMBLED); }
    @Override public int getMetaFromState(IBlockState state) { return 0; }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState(); }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess view, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess view, BlockPos pos) {
        return state.withProperty(ASSEMBLED,AssemblyStructure.controller(view,pos)!=null);
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess view, BlockPos pos) {
        BlockPos base=AssemblyStructure.controller(view,pos);
        if (base==null) return FULL_BLOCK_AABB;
        EnumFacing front=view.getBlockState(base).getValue(BlockPlant.FACING);
        if (base.getY()==pos.getY()) {
            boolean compact=view.getBlockState(base.up()).getBlock()==Geology.frame;
            return compact || pos.equals(base.offset(front.getOpposite())) ? BlockAssemblyLine.TABLE : DECK;
        }
        // Keep the old front pair selectable without a tall invisible wall.
        return pos.equals(base.up()) || pos.equals(base.up().offset(front.rotateY())) ? RIM : POST;
    }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (player.isSneaking()) return false;
        BlockPos base=AssemblyStructure.controller(world,pos);
        if (base==null) return false;
        if (!world.isRemote && !player.isSpectator())
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_PLANT,world,base.getX(),base.getY(),base.getZ());
        return true;
    }
}
