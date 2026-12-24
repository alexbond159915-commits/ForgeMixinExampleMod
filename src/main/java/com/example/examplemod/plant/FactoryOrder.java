package com.example.examplemod.plant;

import net.minecraft.util.math.BlockPos;

import static com.example.examplemod.plant.Plant.*;

/** A route is measured between the producing and consuming controllers, never along a belt loop. */
public enum FactoryOrder {
    SECTION("rolled_section",6,ARC_FURNACE,null),
    PANEL("insulation_panel",6,DRYING_CABINET,null),
    CABINET("machine_cabinet",8,SERIES_WORKS,SERIES_WORKS),
    DRIVE("drive_unit",8,SERIES_WORKS,ASSEMBLY_LINE);

    public static final int DISTANCE=16;
    public static final FactoryOrder[] ALL=values();
    public final String key;
    public final int target;
    private final Plant a,b;

    FactoryOrder(String key,int target,Plant a,Plant b) {
        this.key=key;
        this.target=target;
        this.a=a;
        this.b=b;
    }

    public Plant source(int lane) { return lane==0?a:lane==1?b:null; }

    public static boolean separated(BlockPos a,BlockPos b) {
        long dx=(long)a.getX()-b.getX(),dz=(long)a.getZ()-b.getZ();
        return dx*dx+dz*dz>=DISTANCE*DISTANCE;
    }

    public Programs.Run recipe() {
        for (Programs.Run run:Programs.list(SERIES_WORKS)) if (run.order==this) return run;
        throw new IllegalStateException("Missing works recipe: "+key);
    }
}
