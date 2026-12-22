package com.example.examplemod.plant;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.SlotItemHandler;
import java.util.Arrays;

public final class PlantContainer extends Container {
    public static final int INDEX=0, READY=1, PROGRESS=2, DURATION=3, STATE=4, ENABLED=5,
            ENERGY=6, TEMP=7, PRESSURE=8, WEAR=9, FEED=10, PRODUCT=12, SIDE=14, AUX=16,
            LOAD=17, MIX=18, INLET_K=24, PRODUCTION=25, COFEED=26, RATE=28, COST=29, FIELDS=30;
    public final TilePlant unit;
    private final int[] values = new int[FIELDS];
    private final int[] last = new int[2*FIELDS];

    public PlantContainer(InventoryPlayer bag, TilePlant unit) {
        this.unit=unit;
        Arrays.fill(last,-1);
        int[] x={13,36,140,163,59,213};
        for (int i=0;i<6;i++) {
            final int slot=i;
            addSlotToContainer(new SlotItemHandler(unit.inventory,i,x[i],48) {
                @Override public boolean isItemValid(ItemStack stack) {
                    if (slot==2 || slot==3) return false;
                    if (!unit.getWorld().isRemote) return unit.accepts(slot,stack);
                    // Never rely on the client for the final ingredient decision.
                    if (slot==5 || (slot==4 && unit.kind()!=Plant.ASSEMBLY_LINE)) return unit.accepts(slot,stack);
                    if (slot==0 && unit.kind()==Plant.LAB_BENCH && values[INDEX]<Programs.manualCount(Plant.LAB_BENCH)) return true;
                    Programs.Run r=Programs.get(unit.kind(),values[INDEX]);
                    return values[READY]==1 && ItemStack.areItemsEqual(stack,slot==0?r.first:slot==1?r.second:r.third);
                }
            });
        }
        for (int i=0;i<36;i++) addSlotToContainer(new Slot(bag,(i+9)%36,43+18*(i%9),149+18*(i/9)+(i>=27?4:0)));
    }

    public int value(int i) { return values[i]; }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return !unit.isInvalid() && player.world==unit.getWorld() && player.world.getTileEntity(unit.getPos())==unit
                && player.getDistanceSq(unit.getPos().getX()+.5,unit.getPos().getY()+.5,unit.getPos().getZ()+.5)<=64;
    }

    @Override public boolean enchantItem(EntityPlayer player,int id) {
        if (!canInteractWith(player) || player.world.isRemote || player.isSpectator()) return false;
        if (id==3) return unit.unloadFeed();
        if (id==4) return unit.unloadAux();
        if (id==0) { unit.toggle(); return true; }
        return (id==1 || id==2) && unit.change(id==1?-1:1);
    }

    private void fluid(int key,FluidStack stack) {
        Integer id = stack == null ? null : FluidRegistry.getRegisteredFluidIDs().get(stack.getFluid());
        values[key]=id==null?0:id+1;
        values[key+1]=stack==null?0:stack.amount;
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (unit.getWorld().isRemote || listeners.isEmpty()) return;
        values[INDEX]=unit.program();
        values[READY]=unit.programmed()?1:0;
        values[PROGRESS]=unit.progress();
        values[DURATION]=unit.duration();
        values[STATE]=unit.state();
        values[ENABLED]=unit.enabled()?1:0;
        values[ENERGY]=unit.energy();
        values[TEMP]=unit.temperature();
        values[PRESSURE]=unit.pressure();
        values[WEAR]=unit.wear();
        fluid(FEED,unit.feed.getFluid());
        fluid(PRODUCT,unit.out.getFluid());
        fluid(SIDE,unit.side.getFluid());
        values[AUX]=unit.aux.getFluidAmount();
        fluid(COFEED,unit.aux.getFluid());
        values[RATE]=unit.workRate();
        values[COST]=unit.workCost();
        values[LOAD]=unit.powerFlow();
        values[INLET_K]=unit.feedTemperature();
        values[PRODUCTION]=unit.yieldFE();
        Blend blend=new Blend(unit.feed.getFluid());
        System.arraycopy(blend.c,0,values,MIX,blend.c.length);
        for (int i=0;i<last.length;i++) {
            int word=(values[i/2]>>>((i&1)*16))&65535;
            if (word==last[i]) continue;
            for (IContainerListener listener:listeners) listener.sendWindowProperty(this,i,word);
            last[i]=word;
        }
    }

    @Override public void updateProgressBar(int id,int data) {
        if (id<0 || id>=last.length) return;
        int shift=(id&1)*16;
        values[id/2]=(values[id/2]&~(65535<<shift))|((data&65535)<<shift);
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player,int index) {
        if (index<0 || index>=inventorySlots.size()) return ItemStack.EMPTY;
        Slot slot=getSlot(index);
        if (!slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack=slot.getStack(),copy=stack.copy();
        boolean moved=false;
        if (index<6) moved=mergeItemStack(stack,6,42,true);
        else {
            for (int i:new int[]{5,1,0,4}) if (getSlot(i).isItemValid(stack) && mergeItemStack(stack,i,i+1,false)) {
                moved=true;
                break;
            }
            if (!moved) moved=index<33?mergeItemStack(stack,33,42,false):mergeItemStack(stack,6,33,false);
        }
        if (!moved || stack.getCount()==copy.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player,stack);
        return copy;
    }
}
