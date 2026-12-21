package com.example.examplemod.plant;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import java.util.Arrays;

/** No inventory slots. The only accepted action is toggling an unlocked catalog entry. */
public final class PlanContainer extends Container {
    private final EntityPlayer owner;
    private final EnumHand hand;
    private final ItemStack card;
    private final int[] flags=new int[Programs.list(Plant.ASSEMBLY_LINE).size()+1];

    public PlanContainer(EntityPlayer player, EnumHand hand) {
        this.owner=player;
        this.hand=hand;
        card=player.getHeldItem(hand);
        Arrays.fill(flags,-1);
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return player==owner && !player.isSpectator() && player.getHeldItem(hand)==card
                && !card.isEmpty() && card.getItem() instanceof AssemblyPlan;
    }

    @Override public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
        return ItemStack.EMPTY;
    }

    @Override public boolean enchantItem(EntityPlayer player, int id) {
        if (player.world.isRemote || player.openContainer!=this || !canInteractWith(player)) return false;
        if (!AssemblyPlan.toggle(card,id)) return false;
        player.inventory.markDirty();
        // Window 0 ignores off-hand slot packets while this GUI is open.
        // Leave its snapshot intact so both hands sync when inventory resumes.
        detectAndSendChanges();
        return true;
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (owner.world.isRemote || listeners.isEmpty()) return;
        for (int i=0;i<flags.length;i++) {
            int value=i==0 ? AssemblyPlan.tier(card) : (AssemblyPlan.permits(card,i-1)?1:0);
            if (value==flags[i]) continue;
            flags[i]=value;
            for (IContainerListener listener:listeners) listener.sendWindowProperty(this,i,value);
        }
    }

    @Override public void updateProgressBar(int id,int value) {
        if (id>=0 && id<flags.length) flags[id]=value;
    }

    public int tier() { return Math.max(0,flags[0]); }
    public boolean selected(int index) { return flags[index+1]==1; }
    public int count() {
        int n=0;
        for (int i=1;i<flags.length;i++) if (flags[i]==1) n++;
        return n;
    }
}
