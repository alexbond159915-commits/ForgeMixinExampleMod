package com.example.examplemod.pcb;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockContainerBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class BlockSolderBench extends BlockContainerBase {
    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    public BlockSolderBench() {
        super(Material.IRON, "solder_bench", ExampleMod.MACHINES_TAB);
        setHardness(3.5F);
        setResistance(7F);
        setHarvestLevel("pickaxe", 1);
        setSoundType(SoundType.METAL);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, FACING); }
    @Override public int getMetaFromState(IBlockState state) { return state.getValue(FACING).getHorizontalIndex(); }
    @Override public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }
    @Override public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side,
            float x, float y, float z, int meta, EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }
    @Override public EnumBlockRenderType getRenderType(IBlockState state) { return EnumBlockRenderType.MODEL; }
    @Override public TileEntity createNewTileEntity(World world,int meta) { return new TileSolderBench(); }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
            EntityPlayer player, EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (!world.isRemote && !player.isSpectator() && world.getTileEntity(pos) instanceof TileSolderBench)
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_SOLDER,world,pos.getX(),pos.getY(),pos.getZ());
        return true;
    }

    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te=world.getTileEntity(pos);
        if (!world.isRemote && te instanceof TileSolderBench) {
            TileSolderBench bench=(TileSolderBench)te;
            for (int i=0;i<bench.items.getSlots();i++) {
                ItemStack stack=bench.items.extractItem(i,64,false);
                if (!stack.isEmpty()) InventoryHelper.spawnItemStack(world,pos.getX(),pos.getY(),pos.getZ(),stack);
            }
        }
        super.breakBlock(world,pos,state);
    }
}
