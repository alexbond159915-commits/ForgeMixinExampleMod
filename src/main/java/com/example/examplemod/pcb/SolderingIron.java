package com.example.examplemod.pcb;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;

public final class SolderingIron extends ItemBase {
    public SolderingIron() {
        super("soldering_iron",ExampleMod.MACHINES_TAB);
        setMaxStackSize(1);
        setMaxDamage(128);
    }
}
