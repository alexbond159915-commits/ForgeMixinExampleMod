package com.example.examplemod.health;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public final class FieldKit extends ItemBase {
    public FieldKit() {
        super("field_kit",ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand) {
        if (!world.isRemote && !player.isSpectator())
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_CARE,world,0,0,0);
        return new ActionResult<>(EnumActionResult.SUCCESS,player.getHeldItem(hand));
    }
}
