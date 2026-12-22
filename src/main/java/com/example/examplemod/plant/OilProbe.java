package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

public final class OilProbe extends ItemBase {
    public OilProbe() {
        super("oil_probe", ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote) {
            BlockPos hit=OilField.survey(world,player.getPosition());
            player.sendStatusMessage(hit==null ? new TextComponentTranslation("plant.noOil") :
                    new TextComponentTranslation("plant.survey",hit.getX(),hit.getZ(),OilField.remaining(world,hit)),true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS,player.getHeldItem(hand));
    }
}
