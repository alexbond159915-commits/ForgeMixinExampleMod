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
            LOAD=17, MIX=18, INLET_K=24, PRODUCTION=25, COFEED=26, RATE=28, COST=29, RESERVE=30, AIR=31,
            BLOCKED=32, STUDIES=33, AREA=STUDIES+Technology.TREE.length, SPEED=AREA+1, ORE=AREA+2,
            CURSOR=AREA+3, MINED=AREA+4, SKIPPED=AREA+5, PULSE=AREA+6,
            ORDERS=AREA+7, ROUTES=ORDERS+FactoryOrder.ALL.length, FIELDS=ROUTES+2;
    public static final int SELECT_STUDY=10;
    public final TilePlant unit;
    public final int machineSlots;
    private final int[] values = new int[FIELDS];
    private final int[] last = new int[2*FIELDS];

    public PlantContainer(InventoryPlayer bag, TilePlant unit) {
        this.unit=unit;
        Arrays.fill(last,-1);
        boolean line=unit.kind()==Plant.ASSEMBLY_LINE;
        machineSlots=unit.inventory.getSlots();
        int[] x=line || unit.kind()==Plant.QUARRY?new int[machineSlots]:new int[]{13,36,140,163,59,213};
        int[] y=new int[machineSlots];
        Arrays.fill(y,48);
        if (unit.kind()==Plant.QUARRY) {
            x[0]=11;
            for (int n=1;n<machineSlots;n++) x[n]=41+20*(n-1);
            Arrays.fill(y,111);
        } else if (unit.kind()==Plant.RESEARCH_LAB) {
            for (int n=0;n<machineSlots;n++) {
                x[n]=12+23*n;
                y[n]=94;
            }
        } else if (line) {
            for (int n=0;n<Programs.LINE_INPUTS;n++) {
                int slot=Programs.inputSlot(n);
                x[slot]=11+20*(n%6);
                y[slot]=45+20*(n/6);
            }
            x[2]=173; x[3]=194; x[5]=220;
            y[2]=y[3]=y[5]=53;
        }
        for (int i=0;i<machineSlots;i++) {
            final int slot=i;
            addSlotToContainer(new SlotItemHandler(unit.inventory,i,x[i],y[i]) {
                @Override public boolean isItemValid(ItemStack stack) {
                    if (unit.kind()==Plant.QUARRY) return unit.accepts(slot,stack);
                    if (unit.kind()==Plant.RESEARCH_LAB) return Technology.accepts(slot,stack);
                    if (slot==2 || slot==3 || (values[BLOCKED]!=0 && slot!=5)) return false;
                    if (!unit.getWorld().isRemote) return unit.accepts(slot,stack);
                    // Never rely on the client for the final ingredient decision.
                    if (slot==5 || (slot==4 && unit.kind()!=Plant.ASSEMBLY_LINE)) return unit.accepts(slot,stack);
                    if (slot==0 && unit.kind()==Plant.LAB_BENCH && values[INDEX]<Programs.manualCount(Plant.LAB_BENCH)) return true;
                    Programs.Run r=Programs.get(unit.kind(),values[INDEX]);
                    if (r.order!=null && r.order.source(slot)!=null) return false;
                    ItemStack expected=r.ingredient(slot);
                    return values[READY]==1 && !expected.isEmpty() && ItemStack.areItemsEqual(stack,expected);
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
        if (id==0) { unit.toggle(); return true; }
        if (unit.kind()==Plant.QUARRY) return unit.configureQuarry(id);
        if (unit.kind()==Plant.RESEARCH_LAB) return unit.selectStudy(id-SELECT_STUDY);
        if (id==3) return unit.unloadFeed();
        if (id==4) return unit.unloadAux();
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
        if (unit.kind()==Plant.QUARRY) {
            Quarry q=unit.quarry;
            values[AREA]=q.chunks;
            values[SPEED]=q.speed;
            values[ORE]=q.filter;
            values[CURSOR]=q.cursor;
            values[MINED]=q.drilled;
            values[SKIPPED]=q.skipped;
            values[PULSE]=q.boost;
        }
        values[INDEX]=unit.program();
        values[READY]=unit.programmed()?1:0;
        values[PROGRESS]=unit.progress();
        values[DURATION]=unit.duration();
        values[STATE]=unit.state();
        Technology gate=unit.recipe().requires;
        if (unit.kind()==Plant.RESEARCH_LAB) {
            ResearchData ledger=ResearchData.get(unit.getWorld());
            for (Technology tech:Technology.TREE) values[STUDIES+tech.ordinal()]=ledger.count(tech);
        }
        if (unit.kind()==Plant.RESEARCH_LAB || unit.kind()==Plant.SERIES_WORKS) {
            ResearchData ledger=ResearchData.get(unit.getWorld());
            for (FactoryOrder order:FactoryOrder.ALL) values[ORDERS+order.ordinal()]=ledger.batches(order);
            for (int i=0;i<2;i++) values[ROUTES+i]=unit.routeLength(i);
        }
        values[BLOCKED]=gate!=null && !ResearchData.get(unit.getWorld()).done(gate)?1:0;
        values[ENABLED]=unit.enabled()?1:0;
        values[ENERGY]=unit.energy();
        values[TEMP]=unit.temperature();
        values[PRESSURE]=unit.pressure();
        if (unit.kind().layout.pneumatic()) values[AIR]=unit.airStored();
        values[WEAR]=unit.wear();
        fluid(FEED,unit.feed.getFluid());
        fluid(PRODUCT,unit.out.getFluid());
        fluid(SIDE,unit.side.getFluid());
        values[AUX]=unit.aux.getFluidAmount();
        fluid(COFEED,unit.aux.getFluid());
        values[RATE]=unit.workRate();
        values[COST]=unit.workCost();
        if (unit.kind()==Plant.PUMPJACK) values[RESERVE]=OilField.remaining(unit.getWorld(),unit.getPos());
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
        int hotbar=machineSlots+27, end=hotbar+9;
        if (index<machineSlots) moved=mergeItemStack(stack,machineSlots,end,true);
        else if (unit.kind()==Plant.QUARRY) {
            if (getSlot(0).isItemValid(stack)) moved=mergeItemStack(stack,0,1,false);
            if (!moved) moved=index<hotbar?mergeItemStack(stack,hotbar,end,false):mergeItemStack(stack,machineSlots,hotbar,false);
        } else if (unit.kind()==Plant.RESEARCH_LAB) {
            moved=mergeItemStack(stack,0,machineSlots,false);
            if (!moved) moved=index<hotbar?mergeItemStack(stack,hotbar,end,false):mergeItemStack(stack,machineSlots,hotbar,false);
        } else {
            // Keep the instrument-before-sample order on the lab bench.
            int[] first={5,1,0,4};
            for (int n=0;n<machineSlots-2;n++) {
                int i=n<first.length?first[n]:n+2;
                if (getSlot(i).isItemValid(stack) && mergeItemStack(stack,i,i+1,false)) {
                    moved=true;
                    break;
                }
            }
            if (!moved) moved=index<hotbar?mergeItemStack(stack,hotbar,end,false):mergeItemStack(stack,machineSlots,hotbar,false);
        }
        if (!moved || stack.getCount()==copy.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player,stack);
        return copy;
    }
}
