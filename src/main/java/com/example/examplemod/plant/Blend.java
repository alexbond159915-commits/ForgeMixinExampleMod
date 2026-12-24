package com.example.examplemod.plant;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

/**
 * Concentrations in mmol per bucket, never total amounts. Splitting a tank
 * or routing a partial stack through pipes leaves every concentration intact.
 * Simple aqueous game model, not an analytical chemistry library.
 */
public final class Blend {
    public static final String[] SPECIES = {"NaCl", "KCl", "Na2CO3", "CaCl2", "CaCO3", "dye"};
    public final int[] c = new int[SPECIES.length];

    public Blend(FluidStack fluid) {
        if (fluid != null && fluid.tag != null) {
            for (int i = 0; i < c.length; i++)
                c[i] = Math.max(0, Math.min(64000, fluid.tag.getInteger(SPECIES[i])));
        }
    }

    public FluidStack stack(int volume) {
        FluidStack result = new FluidStack(Substance.SOLUTION.fluid(), volume);
        result.tag = new NBTTagCompound();
        for (int i = 0; i < c.length; i++) if (c[i] > 0) result.tag.setInteger(SPECIES[i], c[i]);
        return result;
    }

    public boolean scale(int numerator, int denominator) {
        for (int value : c)
            if (value * numerator % denominator != 0 || value * numerator / denominator > 64000) return false;
        for (int i = 0; i < c.length; i++) c[i] = c[i] * numerator / denominator;
        return true;
    }

    // Na2CO3 + CaCl2 -> CaCO3 (suspended) + 2 NaCl
    public int precipitate() {
        int amount = Math.min(c[2], c[3]);
        if (c[0] + 2 * amount > 64000 || c[4] + amount > 64000) return 0;
        c[2] -= amount;
        c[3] -= amount;
        c[4] += amount;
        c[0] += 2 * amount;
        return amount;
    }

    public int saturation(int index, int kelvin) {
        int t = Math.max(0, Math.min(100, kelvin - 273));
        return index == 0 ? 6000 + 5*t : index == 1 ? 3700 + 36*t : 3000 + 10*t;
    }

    /** One portion each of carbonate and calcium salt, fully reacted and filtered. */
    public boolean standardFiltrate() {
        if (c[0]!=500) return false;
        for (int i=1;i<c.length;i++) if (c[i]!=0) return false;
        return true;
    }

    public boolean clearForOsmosis(int kelvin) {
        if (c[4]!=0 || c[5]!=0) return false;
        for (int i=0;i<3;i++) if (4*c[i]>saturation(i,kelvin)) return false;
        return c[3]*4<=64000;
    }

    public double ph() { return c[2] == 0 ? 7 : Math.min(12.5, 10.1 + 0.5*Math.log10(c[2])); }
    public double conductivity() { return (c[0]*0.126+c[1]*0.15+c[2]*0.24+c[3]*0.27); }
    public String summary() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < c.length; i++) if (c[i] > 0)
            text.append(SPECIES[i]).append(' ').append(c[i]).append(" ");
        return text.length() == 0 ? "H2O" : text + "mmol/L";
    }
}
