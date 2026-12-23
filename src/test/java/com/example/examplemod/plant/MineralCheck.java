package com.example.examplemod.plant;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import static com.example.examplemod.plant.Plant.*;
import static com.example.examplemod.plant.Programs.*;
import static com.example.examplemod.plant.Technology.*;

/** Forge integration check. Run after Programs.register() in the development client. */
public final class MineralCheck {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static Run mode(Plant plant,String key) {
        for (Run r:list(plant)) if (key.equals(r.key)) return r;
        throw new AssertionError("Missing "+plant+"/"+key);
    }

    public static void run() {
        Set<String> inputs=new HashSet<>();
        for (Plant p:Plant.values()) {
            Set<String> keys=new HashSet<>();
            for (Run r:list(p)) {
                check(keys.add(r.key),"Duplicate saved mode "+p+"/"+r.key);
                for (ItemStack s:new ItemStack[]{r.first,r.second})
                    if (!s.isEmpty()) inputs.add(s.getItem().getRegistryName().toString());
            }
        }
        for (Mineral m:Mineral.values()) {
            Run crusher=mode(JAW_CRUSHER,m.id);
            Run mill=mode(BALL_MILL,m.id);
            Run separator=mode(m.separator,m.id);
            check(is(crusher.first,m.id) && is(crusher.result,"crushed_"+m.id),m.id);
            check(is(mill.first,"crushed_"+m.id) && is(mill.result,"powder_"+m.id),m.id);
            check(is(separator.first,"powder_"+m.id) && is(separator.result,"grade_"+m.id),m.id);
            check(inputs.contains("examplemod:grade_"+m.id),"Unused concentrate "+m.id);
        }
        for (String id:new String[]{"examplemod:raw_iron","examplemod:raw_copper","examplemod:witherite",
                "examplemod:borax","minecraft:coal","minecraft:gold_ore","minecraft:quartz","minecraft:diamond",
                "minecraft:redstone","minecraft:dye","minecraft:emerald"}) check(inputs.contains(id),id);
        ItemStack lapis=mode(ARC_FURNACE,"blue_filter").second;
        check(lapis.getItem()==Items.DYE && lapis.getMetadata()==4,"Only lapis is valid");
        check(PlantPhysics.Lining.find(part("firebrick"))==PlantPhysics.Lining.REFRACTORY,"Lining");
        for (Plant p:new Plant[]{WASHER,VIBRATING_SCREEN,FLOTATION_CELL}) {
            TilePlant unit=new TilePlant(p);
            ItemStack module=part("optical_sorter");
            check(unit.accepts(4,module),"Sorter slot "+p);
            int ticks=unit.duration(),cost=unit.workCost();
            unit.inventory.setStackInSlot(4,module);
            check(unit.duration()==ticks/2 && unit.workCost()==(3*cost+1)/2,"Sorter rate "+p);
            TilePlant loaded=new TilePlant();
            loaded.readFromNBT(unit.writeToNBT(new NBTTagCompound()));
            check(loaded.kind()==p && loaded.duration()==ticks/2,"Sorter persistence "+p);
        }
        check(!new TilePlant(ARC_FURNACE).accepts(4,part("optical_sorter")),"Unsupported module");
        ResearchData ledger=new ResearchData("check");
        check(!ledger.canStudy(ALLOYS),"Premature alloys");
        for (Technology t:new Technology[]{DRESSING,SMELTING,REFINING,SEMICONDUCTORS,SINTERING,ALLOYS,RECOVERY,OPTICS}) {
            check(ledger.canStudy(t),t.id);
            for (int i=0;i<t.sets;i++) check(ledger.completeSet(t),t.id);
            ledger.readFromNBT(ledger.writeToNBT(new NBTTagCompound()));
            check(ledger.done(t),"Saved study "+t.id);
        }
        System.out.println("MineralCheck passed: 27 ore feeds, mode keys, lapis, sorter, lining, research NBT");
    }
}
