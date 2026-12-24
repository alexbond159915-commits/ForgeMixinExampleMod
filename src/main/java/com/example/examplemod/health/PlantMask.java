package com.example.examplemod.health;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public final class PlantMask extends ItemBase {
    public PlantMask() {
        super("plant_mask",ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
        setMaxDamage(12);
    }

    @Override public boolean isValidArmor(ItemStack stack,EntityEquipmentSlot slot,Entity entity) {
        return slot==EntityEquipmentSlot.HEAD;
    }
    @Override public EntityEquipmentSlot getEquipmentSlot(ItemStack stack) { return EntityEquipmentSlot.HEAD; }

    @Override public ActionResult<ItemStack> onItemRightClick(World w,EntityPlayer player,EnumHand hand) {
        ItemStack stack=player.getHeldItem(hand);
        if (player.isSpectator() || !player.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty())
            return new ActionResult<>(EnumActionResult.FAIL,stack);
        player.setItemStackToSlot(EntityEquipmentSlot.HEAD,stack.copy());
        return new ActionResult<>(EnumActionResult.SUCCESS,ItemStack.EMPTY);
    }
}
