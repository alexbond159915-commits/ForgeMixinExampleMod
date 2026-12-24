package com.example.examplemod.pcb;

import com.example.examplemod.plant.Plant;
import com.example.examplemod.plant.Programs;
import com.example.examplemod.recipe.MuffleFurnaceRecipes;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import static com.example.examplemod.pcb.TileSolderBench.*;

/** Forge integration check. Invoke run() after Programs.register() in a development client. */
public final class BenchCheck {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static TileSolderBench reload(TileSolderBench old) {
        TileSolderBench copy=new TileSolderBench();
        copy.readFromNBT(old.writeToNBT(new NBTTagCompound()));
        return copy;
    }

    private static void put(TileSolderBench b,int slot,String id,int count) {
        ItemStack stack=part(id);
        stack.setCount(count);
        check(accepts(slot,stack),id);
        b.items.setStackInSlot(slot,stack);
    }

    public static void run() {
        check(Programs.is(MuffleFurnaceRecipes.getRecipe(part("grade_cassiterite"),new ItemStack(Items.COAL)).getOutput(),"crude_tin"),"Reduction");
        check(Programs.is(MuffleFurnaceRecipes.getRecipe(part("crude_tin"),new ItemStack(Items.BRICK)).getOutput(),"tin_ingot"),"Purification");
        for (Circuit c:Circuit.values()) {
            TileSolderBench b=new TileSolderBench();
            put(b,MASK,c.mask,1);
            put(b,WORK,"copper_clad",1);
            put(b,GEL,"etching_gel",1);
            put(b,IRON,"soldering_iron",1);
            put(b,PART,c.component,2);
            put(b,SOLDER,"solder",32);
            check(!b.edit(Circuit.ETCH),"Premature etching");
            for (int i=0;i<Circuit.CELLS;i++) if ((c.traces&(1L<<i))!=0) check(b.edit(i),"Trace");
            b=reload(b);
            check(b.edit(Circuit.ETCH) && b.etched()==c && b.slot(GEL).isEmpty(),"Etching");
            NBTTagCompound old=b.writeToNBT(new NBTTagCompound());
            old.getCompoundTag("Inventory").setInteger("Size",7);
            TileSolderBench migrated=new TileSolderBench();
            migrated.readFromNBT(old);
            check(migrated.etched()==c && migrated.items.getSlots()==SLOTS,"Legacy inventory");
            NBTTagCompound progress=new NBTTagCompound();
            progress.setInteger("SolderedPads",1);
            migrated.slot(WORK).setTagCompound(progress);
            check(mounted(migrated.slot(WORK),c)==1,"Legacy joints");
            put(b,RESISTOR,"resistor",c.missing(0,false));
            put(b,TRANSISTOR,"transistor",c.missing(0,true));
            for (int i=0;i<c.contacts;i++) {
                check(!b.ready(c),"Heat before mounting");
                check(!b.mount(i,c.footprint(i)==1?2:1),"Wrong orientation or component");
                check(b.mount(i,c.footprint(i)) && !b.mount(i,c.footprint(i)),"Placement");
                b=reload(b);
            }
            check(b.slot(RESISTOR).isEmpty() && b.slot(TRANSISTOR).isEmpty(),"Parts consumed");
            check(!b.solder(c,0,1) && b.slot(SOLDER).getCount()==32,"Cold joint");
            check(b.solder(c,0,c.start(0)) && !b.canHeat(c,0),"First joint");
            for (int i=1;i<=c.tolerance;i++) {
                check(b.overheat(c,1)==(i==c.tolerance),"Overheat threshold");
                b=reload(b);
                check(strikes(b.slot(WORK),c)==i%c.tolerance,"Saved strikes");
            }
            check(b.slot(PART).getCount()==1 && b.ready(c) && joints(b.slot(WORK),c)==0,"Replace burnt chip");
            b.items.setStackInSlot(OUT,part("solder"));
            check(!b.canHeat(c,0),"Blocked output");
            b.items.setStackInSlot(OUT,ItemStack.EMPTY);
            for (int i=0;i<c.contacts;i++) check(b.solder(c,i,c.limit(i)),"Valid joint");
            int used=c.tolerance+c.contacts+1;
            check(b.slot(SOLDER).getCount()==32-used && b.slot(IRON).getItemDamage()==used,"Consumables");
            check(b.slot(PART).isEmpty() && b.slot(WORK).isEmpty() && !b.slot(MASK).isEmpty(),"Final inputs");
            check(Programs.is(b.slot(OUT),c.result) && b.slot(OUT).getCount()==1,"Product");
            int modes=0;
            for (Programs.Run r:Programs.list(Plant.ASSEMBLY_LINE)) if (Programs.is(r.third,c.mask)) {
                modes++;
                check(r.reusableStencil && r.result.getCount()==4 && Programs.is(r.result,c.result),"Batch output");
                check(r.ingredient(7).getCount()==4*c.contacts && r.ingredient(8).getCount()==4*c.missing(0,false)
                        && r.ingredient(9).getCount()==4*c.missing(0,true),"Batch inputs");
            }
            check(modes==1,"Missing or duplicate batch");
            System.out.println("BenchCheck passed "+c);
        }
    }
}
