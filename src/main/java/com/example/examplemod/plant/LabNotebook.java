package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

public final class LabNotebook extends ItemBase {
    public LabNotebook() {
        super("lab_notebook", ExampleMod.CREATIVE_TAB);
        setMaxStackSize(1);
    }

    static void record(ItemStack book, String value) {
        if (!(book.getItem() instanceof LabNotebook)) return;
        if (!book.hasTagCompound()) book.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = book.getTagCompound();
        int n = Math.min(64, Math.max(0, tag.getInteger("Count")));
        for (int i=0; i<n; i++) if (value.equals(tag.getString("Log"+i))) return;
        for (int i=Math.min(63,n); i>0; i--) tag.setString("Log"+i,tag.getString("Log"+(i-1)));
        tag.setString("Log0",value);
        tag.setInteger("Count",Math.min(n+1,64));
        tag.setInteger("Page",-1);
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!w.isRemote) {
            NBTTagCompound tag = stack.getTagCompound();
            int n = tag == null ? 0 : Math.min(64,tag.getInteger("Count"));
            if (n <= 0) player.sendStatusMessage(new TextComponentTranslation("plant.emptyBook"),true);
            else {
                int i = Math.floorMod(tag.getInteger("Page") + (player.isSneaking() ? -1 : 1),n);
                tag.setInteger("Page",i);
                player.sendMessage(new TextComponentTranslation("plant.entry",i+1,n,tag.getString("Log"+i)));
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
