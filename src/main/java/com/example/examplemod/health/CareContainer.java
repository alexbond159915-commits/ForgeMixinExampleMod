package com.example.examplemod.health;

import com.example.examplemod.plant.Programs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.item.ItemStack;

import static com.example.examplemod.health.Condition.*;

/** Only anonymous, bounded integer readings go to the player who opened their own kit. */
public final class CareContainer extends Container {
    public static final int FLAGS=SITES, LOSS=2*SITES, TOXIN=LOSS+1, LOAD=LOSS+2, INFECTION=LOSS+3,
            COOLDOWN=LOSS+4, BOOST=LOSS+5, STOCK=LOSS+6;
    private final int[] fields=new int[STOCK+SUPPLIES.length];
    private final EntityPlayer owner;

    public CareContainer(EntityPlayer player) {
        owner=player;
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return player==owner && player.isEntityAlive() && !player.isSpectator()
                && (player.getHeldItemMainhand().getItem() instanceof FieldKit || player.getHeldItemOffhand().getItem() instanceof FieldKit);
    }

    public int get(int i) { return fields[i]; }

    @Override public void updateProgressBar(int id,int value) {
        if (id>=0 && id<fields.length) fields[id]=value;
    }

    private void send(int i,int n) {
        if (n==fields[i]) return;
        fields[i]=n;
        for (IContainerListener listener:listeners) listener.sendWindowProperty(this,i,n);
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (owner.world.isRemote) return;
        Condition c=Injuries.read(owner);
        for (int i=0;i<SITES;i++) {
            send(i,c.damage[i]);
            send(FLAGS+i,c.flags(i));
        }
        send(LOSS,c.loss);
        send(TOXIN,c.toxin);
        send(LOAD,c.load);
        send(INFECTION,c.worstInfection());
        send(COOLDOWN,c.cooldown);
        send(BOOST,c.boost);
        int[] counts=new int[SUPPLIES.length];
        for (ItemStack s:owner.inventory.mainInventory) if (!s.isEmpty())
            for (int i=0;i<counts.length;i++) if (Programs.is(s,SUPPLIES[i])) counts[i]+=s.getCount();
        for (int i=0;i<counts.length;i++) send(STOCK+i,counts[i]);
    }

    @Override public boolean enchantItem(EntityPlayer player,int id) {
        if (id<0 || id>=SITES*SUPPLIES.length || player.world.isRemote || player.openContainer!=this
                || !canInteractWith(player) || player.isCreative()) return false;
        int site=id/SUPPLIES.length,action=id%SUPPLIES.length;
        for (ItemStack s:player.inventory.mainInventory) {
            if (!Programs.is(s,SUPPLIES[action])) continue;
            Condition c=Injuries.read(player);
            if (!c.treat(site,action)) return false;
            Injuries.save(player,c);
            s.shrink(1);
            player.inventory.markDirty();
            if (player instanceof EntityPlayerMP)
                ((EntityPlayerMP)player).sendContainerToPlayer(player.inventoryContainer);
            detectAndSendChanges();
            if (action==5) Injuries.message(player,c.load>=OVERDOSE?"overdose":"boost");
            return true;
        }
        return false;
    }
}
