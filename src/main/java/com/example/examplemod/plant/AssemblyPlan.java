package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import java.util.List;

/** A transferable template stores research and selected stable keys, never recipe data. */
public final class AssemblyPlan extends ItemBase {
    public static final int MAX_TIER=10;
    // Keep the original NBT key so existing magnetic research is preserved.
    private static final String TIER="MagnetResearch";

    public AssemblyPlan() {
        super("assembly_plan", ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
    }

    private static NBTTagCompound data(ItemStack card) {
        if (!card.hasTagCompound()) card.setTagCompound(new NBTTagCompound());
        return card.getTagCompound();
    }

    public static int tier(ItemStack card) {
        if (!(card.getItem() instanceof AssemblyPlan) || !card.hasTagCompound()) return 0;
        int level=card.getTagCompound().getInteger(TIER);
        return level>=0 && level<=MAX_TIER ? level : 0;
    }

    static boolean advance(ItemStack card, int level) {
        if (!(card.getItem() instanceof AssemblyPlan) || level>MAX_TIER || tier(card)+1!=level) return false;
        data(card).setInteger(TIER,level);
        return true;
    }

    static boolean unlocked(ItemStack card, int index) {
        List<Programs.Run> plans=Programs.list(Plant.ASSEMBLY_LINE);
        return !card.isEmpty() && card.getItem() instanceof AssemblyPlan && index>=0 && index<plans.size()
                && tier(card)>=plans.get(index).tier;
    }

    public static boolean permits(ItemStack card, int index) {
        return unlocked(card,index) && card.hasTagCompound() &&
                card.getTagCompound().getBoolean("allow_"+Programs.get(Plant.ASSEMBLY_LINE,index).key);
    }

    static boolean toggle(ItemStack card, int index) {
        if (!unlocked(card,index)) return false;
        String key="allow_"+Programs.get(Plant.ASSEMBLY_LINE,index).key;
        NBTTagCompound tag=data(card);
        if (tag.getBoolean(key)) tag.removeTag(key);
        else tag.setBoolean(key,true);
        return true;
    }

    public static int next(ItemStack card, int current, int direction) {
        int count=Programs.list(Plant.ASSEMBLY_LINE).size();
        for (int i=1;i<=count;i++) {
            int target=Math.floorMod(current+direction*i,count);
            if (permits(card,target)) return target;
        }
        return -1;
    }

    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote && !player.isSpectator())
            player.openGui(ExampleMod.INSTANCE,ExampleMod.GUI_PLAN,world,hand==EnumHand.MAIN_HAND?0:1,0,0);
        return new ActionResult<>(EnumActionResult.SUCCESS,player.getHeldItem(hand));
    }
}
