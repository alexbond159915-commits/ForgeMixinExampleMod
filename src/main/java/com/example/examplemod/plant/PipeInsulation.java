package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.fluid.TileEntityFluidPipe;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

public final class PipeInsulation extends ItemBase {
    public PipeInsulation() { super("ceramic",ExampleMod.CREATIVE_TAB); }

    @Override public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos,
            EnumFacing face,float x,float y,float z,EnumHand hand) {
        TileEntity te=world.getTileEntity(pos);
        if (!(te instanceof TileEntityFluidPipe) || player.isSpectator()
                || !player.canPlayerEdit(pos,face,player.getHeldItem(hand))) return EnumActionResult.PASS;
        if (!world.isRemote) {
            TileEntityFluidPipe pipe=(TileEntityFluidPipe)te;
            if (!pipe.isInsulated()) {
                pipe.insulate();
                if (!player.capabilities.isCreativeMode) player.getHeldItem(hand).shrink(1);
            }
            player.sendStatusMessage(new TextComponentTranslation("plant.insulated"),true);
        }
        return EnumActionResult.SUCCESS;
    }
}
