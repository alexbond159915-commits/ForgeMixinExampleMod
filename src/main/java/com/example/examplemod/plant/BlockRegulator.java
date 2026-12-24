package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockContainerBase;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

final class BlockRegulator extends BlockContainerBase {
    BlockRegulator() {
        super(Material.IRON,"air_regulator",ExampleMod.MACHINES_TAB);
        setLightOpacity(0);
        setHardness(4F);
        setResistance(6F);
        setHarvestLevel("pickaxe",1);
        setSoundType(SoundType.METAL);
    }

    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public EnumBlockRenderType getRenderType(IBlockState state) { return EnumBlockRenderType.MODEL; }
    @Override public TileEntity createNewTileEntity(World w,int meta) { return new TileRegulator(); }

    @Override public boolean onBlockActivated(World w,BlockPos pos,IBlockState state,EntityPlayer player,
            EnumHand hand,EnumFacing side,float x,float y,float z) {
        if (player.isSneaking()) return false;
        if (!w.isRemote) {
            TileEntity te=w.getTileEntity(pos);
            if (te instanceof TileRegulator) player.sendStatusMessage(new TextComponentTranslation(
                    "plant.airStock",((TileRegulator)te).amount(),TileRegulator.CAPACITY),true);
        }
        return true;
    }
}
