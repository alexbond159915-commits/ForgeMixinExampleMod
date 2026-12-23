package com.example.examplemod.pcb;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import java.util.Arrays;

import static com.example.examplemod.pcb.TileSolderBench.*;

/** Only actions cross the wire. Timing, stencil checks and all item mutations are server-side. */
public final class SolderContainer extends Container {
    public static final int COLD=1, BURNT=2, GOOD=3, FINISHED=4, INTERRUPTED=5;
    public final TileSolderBench bench;
    private final EntityPlayer owner;
    private final int[] sent=new int[5];
    private long drawing, started;
    private int pad=-1, feedback;
    private ItemStack work=ItemStack.EMPTY, iron=ItemStack.EMPTY;

    public SolderContainer(InventoryPlayer bag,TileSolderBench bench) {
        this.bench=bench;
        owner=bag.player;
        Arrays.fill(sent,-1);
        for (int i=0;i<SLOTS;i++) {
            final int index=i;
            int x=i==OUT?251:175+(i%3)*39;
            int y=i==OUT?100:34+(i/3)*36;
            addSlotToContainer(new SlotItemHandler(bench.items,i,x,y) {
                @Override public boolean isItemValid(ItemStack stack) { return accepts(index,stack); }
                @Override public void onSlotChanged() {
                    super.onSlotChanged();
                    if (!owner.world.isRemote) bench.markDirty();
                }
            });
        }
        for (int i=0;i<36;i++)
            addSlotToContainer(new Slot(bag,(i+9)%36,62+18*(i%9),148+18*(i/9)+(i>=27?4:0)));
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return owner==player && !player.isSpectator() && !bench.isInvalid() && player.world==bench.getWorld()
                && player.world.getTileEntity(bench.getPos())==bench
                && player.getDistanceSq(bench.getPos().getX()+0.5,bench.getPos().getY()+0.5,bench.getPos().getZ()+0.5)<=64;
    }

    public long drawing() { return drawing; }
    public int feedback() { return feedback; }

    private void finish(int outcome) {
        pad=-1;
        work=iron=ItemStack.EMPTY;
        feedback=((feedback+8)&0x7ff8)|outcome;
    }

    private boolean unchanged() {
        return work==bench.slot(WORK) && iron==bench.slot(IRON) && bench.canHeat(bench.etched(),pad);
    }

    @Override public boolean enchantItem(EntityPlayer player,int id) {
        if (player.world.isRemote || player.openContainer!=this || !canInteractWith(player)
                || !player.inventory.getItemStack().isEmpty() || id<0 || id>Circuit.RELEASE) return false;
        long now=player.world.getTotalWorldTime();
        if (id<=Circuit.CLEAR) return pad<0 && bench.edit(id);
        Circuit c=bench.etched();
        if (id<Circuit.RELEASE) {
            int target=id-Circuit.PRESS;
            if (pad>=0 || !bench.canHeat(c,target)) return false;
            pad=target;
            work=bench.slot(WORK);
            iron=bench.slot(IRON);
            started=now;
            return true;
        }
        if (pad<0) return false;
        long ticks=now-started;
        if (!unchanged()) finish(INTERRUPTED);
        else if (!c.hotEnough(ticks)) finish(ticks<c.minHeat ? COLD : BURNT);
        else if (bench.solder(c,pad,ticks)) finish(bench.etched()==null ? FINISHED : GOOD);
        else finish(INTERRUPTED);
        return true;
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (owner.world.isRemote || listeners.isEmpty()) return;
        if (pad>=0) {
            if (!unchanged()) finish(INTERRUPTED);
            else if (owner.world.getTotalWorldTime()-started>bench.etched().maxHeat) finish(BURNT);
        }
        drawing=bench.drawing();
        for (int i=0;i<sent.length;i++) {
            int word=i==4 ? feedback : (int)(drawing>>>(16*i)) & 65535;
            if (sent[i]==word) continue;
            for (IContainerListener listener:listeners) listener.sendWindowProperty(this,i,word);
            sent[i]=word;
        }
    }

    @Override public void updateProgressBar(int id,int data) {
        if (id==4) feedback=data;
        else if (id>=0 && id<4) {
            int shift=id*16;
            drawing=(drawing & ~(65535L<<shift)) | ((data & 65535L)<<shift);
        }
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player,int index) {
        if (index<0 || index>=inventorySlots.size()) return ItemStack.EMPTY;
        Slot slot=getSlot(index);
        if (!slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack=slot.getStack(), original=stack.copy();
        int hotbar=SLOTS+27, end=hotbar+9;
        if (index<SLOTS) {
            if (!mergeItemStack(stack,SLOTS,end,true)) return ItemStack.EMPTY;
        } else {
            for (int i=0;i<OUT;i++) {
                if (!accepts(i,stack)) continue;
                ItemStack rest=bench.items.insertItem(i,stack.copy(),false);
                stack.shrink(stack.getCount()-rest.getCount());
                break;
            }
            if (stack.getCount()==original.getCount()) {
                boolean moved=index<hotbar ? mergeItemStack(stack,hotbar,end,false)
                        : mergeItemStack(stack,SLOTS,hotbar,false);
                if (!moved) return ItemStack.EMPTY;
            }
        }
        if (stack.getCount()==original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player,stack);
        bench.markDirty();
        return original;
    }
}
