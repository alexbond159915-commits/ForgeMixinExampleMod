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
import java.util.List;

/** Cards hold a set of whitelisted assembly IDs. No stack, price or output is read from the card. */
public final class AssemblyPlan extends ItemBase {
    public AssemblyPlan() {
        super("assembly_plan", ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
    }

    public static boolean permits(ItemStack card, int index) {
        List<Programs.Run> plans = Programs.list(Plant.ASSEMBLY_LINE);
        return card.getItem() instanceof AssemblyPlan && card.hasTagCompound()
                && index >= 0 && index < plans.size()
                && card.getTagCompound().getBoolean("allow_" + plans.get(index).key);
    }

    public static int next(ItemStack card, int current, int direction) {
        int count = Programs.list(Plant.ASSEMBLY_LINE).size();
        for (int i = 1; i <= count; i++) {
            int target = Math.floorMod(current + direction*i, count);
            if (permits(card, target)) return target;
        }
        return -1;
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
            NBTTagCompound tag = stack.getTagCompound();
            List<Programs.Run> list = Programs.list(Plant.ASSEMBLY_LINE);
            int i = tag.hasKey("cursor") ? Math.floorMod(tag.getInteger("cursor"), list.size()) : 0;
            if (player.isSneaking()) {
                String key = "allow_" + list.get(i).key;
                tag.setBoolean(key, !tag.getBoolean(key));
            } else if (tag.hasKey("cursor")) i = (i+1) % list.size();
            tag.setInteger("cursor", i);
            int count = 0;
            for (int q = 0; q < list.size(); q++) if (permits(stack,q)) count++;
            player.sendStatusMessage(new TextComponentTranslation("plant.plan", i+1, list.size(),
                    list.get(i).result.getDisplayName(), permits(stack,i) ? "[+]" : "[-]", count),true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
