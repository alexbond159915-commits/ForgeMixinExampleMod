package com.example.examplemod.block;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.power.TileEntityCable;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;

public final class BlockPowerCable extends BlockContainerBase {
    private static final PropertyBool[] SIDES = new PropertyBool[6];
    static {
        for (EnumFacing face : EnumFacing.VALUES) SIDES[face.getIndex()] = PropertyBool.create(face.getName());
    }

    public BlockPowerCable() { this("power_cable"); }

    public BlockPowerCable(String name) {
        super(Material.IRON, name, ExampleMod.MACHINES_TAB);
        setHardness(1.0F);
        setLightOpacity(0);
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SIDES);
    }

    @Override public TileEntity createNewTileEntity(World world, int meta) { return new TileEntityCable(); }
    @Override public int getMetaFromState(IBlockState state) { return 0; }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState(); }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public EnumBlockRenderType getRenderType(IBlockState state) { return EnumBlockRenderType.MODEL; }
    @Override public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            TileEntity te = world.getTileEntity(pos.offset(side));
            boolean connected = te instanceof TileEntityCable
                    || (te != null && te.hasCapability(CapabilityEnergy.ENERGY, side.getOpposite()));
            state = state.withProperty(SIDES[side.getIndex()], connected);
        }
        return state;
    }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
            net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.EnumHand hand,
            EnumFacing face, float x, float y, float z) {
        if (!player.getHeldItem(hand).isEmpty()) return false;
        TileEntity te=world.getTileEntity(pos);
        if (!world.isRemote && te instanceof TileEntityCable) {
            TileEntityCable cable=(TileEntityCable)te;
            player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                    "plant.wire",cable.voltage(),cable.loss(),cable.kelvin()),true);
        }
        return true;
    }

    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = getActualState(state, world, pos);
        double lo = 5.0 / 16, hi = 11.0 / 16;
        return new AxisAlignedBB(
                actual.getValue(SIDES[EnumFacing.WEST.getIndex()]) ? 0 : lo,
                actual.getValue(SIDES[EnumFacing.DOWN.getIndex()]) ? 0 : lo,
                actual.getValue(SIDES[EnumFacing.NORTH.getIndex()]) ? 0 : lo,
                actual.getValue(SIDES[EnumFacing.EAST.getIndex()]) ? 1 : hi,
                actual.getValue(SIDES[EnumFacing.UP.getIndex()]) ? 1 : hi,
                actual.getValue(SIDES[EnumFacing.SOUTH.getIndex()]) ? 1 : hi);
    }
}
