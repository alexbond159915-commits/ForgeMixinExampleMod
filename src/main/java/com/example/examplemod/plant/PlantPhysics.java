package com.example.examplemod.plant;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** Bounded, lumped game simulation. Temperatures in K and absolute pressure in kPa. */
public final class PlantPhysics {
    private PlantPhysics() {}

    public enum Lining {
        IRON("iron_plate", 6, 40, 100, 1),
        CAST("cast_iron", 9, 47, 105, 1), STEEL("steel_ingot", 8, 37, 85, 2),
        STAINLESS("stainless_steel", 8, 16, 55, 6), COPPER("copper_plate", 5, 390, 95, 2),
        ALUMINIUM("aluminium_ingot", 4, 200, 80, 2), TITANIUM("titanium_ingot", 7, 22, 65, 9),
        GLASS("lab_glass", 4, 2, 45, 5), CERAMIC("ceramic", 9, 3, 20, 7),
        POLYMER("polymer", 5, 1, 25, 4), REFRACTORY("firebrick", 10, 2, 12, 9);

        public final String item;
        public final int heatCapacity, conductivity, leakage, durability;
        Lining(String item, int capacity, int conductivity, int leakage, int durability) {
            this.item = item;
            this.heatCapacity = capacity;
            this.conductivity = conductivity;
            this.leakage = leakage;
            this.durability = durability;
        }

        public static Lining find(ItemStack stack) {
            if (!stack.isEmpty()) for (Lining lining : values())
                if (Programs.is(stack, lining.item)) return lining;
            return IRON;
        }
    }

    public static int boiling(int pressure) {
        return (int)Math.round(373.15 + 29.0 * Math.log(Math.max(10, pressure) / 101.325));
    }

    public static int pressure(FluidStack f, int kelvin, int volume) {
        if (f == null || !f.getFluid().isGaseous()) return 101;
        int factor = f.getFluid() == Substance.COMPRESSED_AIR.fluid() ? 4 : 1;
        return (int)Math.min(1600, 101L + 101L * factor * f.amount * kelvin / (293L * volume));
    }

    public static int corrosion(FluidStack f) {
        if (f == null || f.getFluid() != Substance.SOLUTION.fluid()) return 0;
        Blend b = new Blend(f);
        return (b.c[0] + b.c[1] + b.c[3]) / 500;
    }

    public static int coolant(FluidStack fluid) {
        if (fluid == null) return 0;
        Fluid f = fluid.getFluid();
        if (f == FluidRegistry.WATER || f == Substance.DISTILLED_WATER.fluid() || f == Substance.DEIONIZED_WATER.fluid()) return 4180;
        if (f == Substance.LIQUID_NITROGEN.fluid()) return 2040;
        return f.isGaseous() ? 1000 : 2100;
    }
}
