package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

final class Analysis {
    private Analysis() {}
    private static String value(double n) { return String.format(Locale.ROOT,"%.2f",n); }

    static String measure(String instrument, ItemStack sample, FluidStack liquid, int kelvin, int kpa) {
        if ("balance".equals(instrument)) {
            if (liquid != null && !liquid.getFluid().isGaseous())
                return value(liquid.amount * liquid.getFluid().getDensity() / 1000D) + " g";
            if (!sample.isEmpty()) return sample.getCount() + " x " + sample.getItem().getRegistryName().getPath();
        }
        if ("electron_scope".equals(instrument)) {
            if (Programs.is(sample,"ceramic_membrane")) return "Al2O3 / SiO2 | porous support";
            if (Programs.is(sample,"dielectric_panel")) return "SiO2 / resin | laminated";
            if (Programs.is(sample,"logic_chip")) return "Si / Cu | logic layers";
        }
        if ("xrf".equals(instrument) || "electron_scope".equals(instrument)) {
            for (Mineral m : Mineral.values()) {
                for (String prefix : new String[]{"", "crushed_", "powder_", "grade_"}) {
                    if (!Programs.is(sample,prefix + m.id)) continue;
                    if ("xrf".equals(instrument))
                        return m.id + " / " + m.formula + " / " + (prefix.equals("grade_") ? Math.min(99,m.grade+22) : m.grade) + "%";
                    return m.id + " / d50 = " + (prefix.isEmpty() ? 20000 : prefix.equals("crushed_") ? 1000 : 60) + " um";
                }
            }
            return null;
        }
        if (liquid == null) return null;
        if ("conductometer".equals(instrument) && liquid.getFluid()==Substance.DEIONIZED_WATER.fluid())
            return "< 0.01 mS/cm";
        String id = liquid.getFluid().getName();
        Blend blend = new Blend(liquid);
        switch (instrument) {
            case "chromatograph":
                if (!liquid.getFluid().isGaseous()) return null;
                return liquid.getFluid() == Substance.COMPRESSED_AIR.fluid() ? "N2 79% / O2 21%" : id + " 100%";
            case "mass_spec":
                if (liquid.getFluid()==Substance.ETHYLENE.fluid()) return "C2H4 / m/z 28";
                if (liquid.getFluid()==Substance.PROPYLENE.fluid()) return "C3H6 / m/z 42";
                if (liquid.getFluid()==Substance.ETHYLENE_GLYCOL.fluid()) return "C2H6O2 / m/z 62";
                if (liquid.getFluid()==Substance.ISOPROPANOL.fluid()) return "C3H8O / m/z 60";
                if (liquid.getFluid()==Substance.ACETONE.fluid()) return "C3H6O / m/z 58";
                if (liquid.getFluid()==Substance.ACETIC_ACID.fluid()) return "C2H4O2 / m/z 60";
                if (liquid.getFluid()==Substance.VINYL_ACETATE.fluid()) return "C4H6O2 / m/z 86";
                if (liquid.getFluid()==Substance.BENZENE.fluid()) return "C6H6 / m/z 78";
                if (liquid.getFluid()==Substance.TOLUENE.fluid()) return "C7H8 / m/z 92";
                if (liquid.getFluid()==Substance.XYLENES.fluid()) return "C8H10 / m/z 106";
                if (liquid.getFluid()==Substance.STYRENE.fluid()) return "C8H8 / m/z 104";
                if (liquid.getFluid()==Substance.ALKYD_VARNISH.fluid()) return "Alkyd / polymer mixture";
                if (liquid.getFluid() == Substance.SOLUTION.fluid())
                    return "m/z " + (blend.c[0]+blend.c[2] > 0 ? "23 " : "") + (blend.c[1]>0?"39 ":"")
                            + (blend.c[3]>0?"40 ":"") + (blend.c[0]+blend.c[1]+blend.c[3]>0?"35/37":"");
                if (liquid.getFluid() == Substance.COMPRESSED_AIR.fluid()) return "m/z 28, 32";
                if (liquid.getFluid() == Substance.OXYGEN.fluid()) return "m/z 32";
                if (liquid.getFluid() == Substance.HYDROGEN.fluid()) return "m/z 2";
                if (liquid.getFluid() == Substance.CARBON_DIOXIDE.fluid()) return "m/z 44";
                if (liquid.getFluid() == Substance.NITROGEN.fluid()) return "m/z 28";
                return id + " / " + liquid.getFluid().getDensity() + " kg/m3";
            case "beaker": return liquid.amount + " mB / " + kelvin + " K";
            case "flask": return kpa + " kPa / " + PlantPhysics.boiling(kpa) + " K (H2O)";
            case "test_tube": return id + " / " + liquid.getFluid().getViscosity() + " mPa s (x0.001)";
            case "spectrometer":
                if (liquid.getFluid()==Substance.NAPHTHA.fluid()) return "Naphtha / light cut";
                if (liquid.getFluid()==Substance.CRUDE_OIL.fluid()) return "Crude oil / mixed hydrocarbons";
                if (liquid.getFluid()==Substance.CRUDE_SEED_OIL.fluid()) return "Oil / suspended solids";
                if (liquid.getFluid()==Substance.VEGETABLE_OIL.fluid()) return "Triglycerides / ester C=O";
                if (liquid.getFluid()==Substance.GLYCEROL.fluid()) return "Glycerol / O-H";
                if (liquid.getFluid()==Substance.FATTY_ACIDS.fluid()) return "Fatty acids / COOH";
                if (liquid.getFluid()==Substance.ESTER_BLEND.fluid()) return "Partial glycerides / OH + ester";
                if (liquid.getFluid()==Substance.ALKYD_VARNISH.fluid()) return "Oil-modified polyester";
                if (liquid.getFluid()==Substance.POLYESTER_RESIN.fluid()) return "Polyester / ester C=O";
                if (liquid.getFluid() == Substance.PLANT_EXTRACT.fluid()) return "A(660 nm) ~ 0.80";
                return "A(660 nm) ~ " + value(blend.c[4]*0.0012 + blend.c[5]*0.002);
            default:
                if (liquid.getFluid() != Substance.SOLUTION.fluid() && liquid.getFluid() != Substance.DISTILLED_WATER.fluid()
                        && liquid.getFluid() != net.minecraftforge.fluids.FluidRegistry.WATER) return null;
                if ("ph_meter".equals(instrument)) return "pH ~ " + value(blend.ph());
                if ("conductometer".equals(instrument)) return value(blend.conductivity()) + " mS/cm";
                return null;
        }
    }
}
