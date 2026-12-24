package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

public enum Substance {
    // Kelvin, relative game density (negative for gas), viscosity.
    SOLUTION(0xFF649bcc, 295, 1040, 1200),
    HOT_WATER(0xFF6090ca, 356, 978, 390),
    DISTILLED_WATER(0xFFa1d6ec, 295, 998, 970),
    HOT_STEAM(0xFFfff0da, 573, -1, 18),
    COMPRESSED_AIR(0xFFc5dded, 320, -4, 19),
    OXYGEN(0xFF8cbbec, 293, -1, 20),
    NITROGEN(0xFFa4aed5, 293, -1, 18),
    LIQUID_NITROGEN(0xFFabcfff, 77, 807, 160),
    HYDROGEN(0xFFebe3ed, 293, -1, 9),
    CARBON_DIOXIDE(0xFF91989f, 293, -2, 15),
    SHALE_OIL(0xFF523b30, 310, 910, 7000),
    LIGHT_OIL(0xFFc99742, 310, 770, 1700),
    HEAVY_OIL(0xFF64452e, 320, 960, 9200),
    PLANT_EXTRACT(0xFF74a746, 308, 1010, 1600),
    WATER_GLASS(0xFF91c8ba, 295, 1260, 5200),
    DEIONIZED_WATER(0xFF99e2ff, 295, 998, 980),
    OLEFIN_FEED(0xFFd6b263, 305, 730, 780),
    POLYMER_DISPERSION(0xFFeee2c9, 315, 1070, 3600),
    CRUDE_SEED_OIL(0xFF997130, 300, 930, 5400),
    VEGETABLE_OIL(0xFFefc559, 298, 915, 4300),
    FRUIT_EXTRACT(0xFFaac767, 300, 1030, 1150),
    FATTY_ACIDS(0xFFe7be74, 330, 890, 3600),
    GLYCEROL(0xFFb2d8e6, 305, 1260, 9800),
    ESTER_BLEND(0xFFdc8d48, 342, 960, 4700),
    POLYESTER_RESIN(0xFFc28c76, 350, 1150, 12000),
    ALKYD_VARNISH(0xFFa86630, 325, 1030, 8300),
    CRUDE_OIL(0xFF382F27, 298, 875, 7200),
    NAPHTHA(0xFFeec97c, 310, 740, 820),
    OIL_BOTTOMS(0xFF594034, 370, 950, 8800),
    DIESEL(0xFFc9a13f, 308, 835, 2300),
    REFORMATE(0xFFb57e4a, 322, 810, 920),
    BENZENE(0xFFe2ecd5, 298, 879, 650),
    AROMATIC_CUT(0xFFccaab3, 312, 865, 840),
    TOLUENE(0xFFb1d5bc, 298, 867, 700),
    XYLENES(0xFFacabcf, 298, 860, 850),
    STYRENE(0xFFddc9e6, 298, 909, 900),
    INSULATING_VARNISH(0xFF974d39, 320, 980, 3800),
    ETHYLENE(0xFFDCE7BE, 298, -2, 15),
    PROPYLENE(0xFFEAD398, 298, -2, 18),
    ETHYLENE_GLYCOL(0xFF80BFC3, 298, 1110, 1600),
    ISOPROPANOL(0xFFA8BDE3, 298, 785, 850),
    ACETONE(0xFFBCA8D3, 298, 790, 560),
    ACETIC_ACID(0xFFE4DEB0, 298, 1050, 1100),
    VINYL_ACETATE(0xFF91C4AC, 298, 930, 780),
    STARCH_MILK(0xFFEADDBC, 296, 1060, 1700),
    CELLULOSE_PULP(0xFFBFCAAD, 310, 1040, 3700),
    DEXTRIN_GLUE(0xFFDCA458, 320, 1150, 5500),
    TRIACETIN(0xFFE4DBAF, 298, 1160, 1700),
    PVA_SOLUTION(0xFF9ACED8, 320, 1030, 2800),
    SILICA_SOL(0xFFACBDEB, 305, 1140, 1250),
    HYBRID_COATING(0xFF819EA8, 315, 1190, 4200),
    ECHO_FLUX(0xFF46CDCC, 293, 1100, 1550),
    PHASE_GEL(0xFFAA69DB, 293, 1190, 4500),
    LAPPING_SLURRY(0xFFCCDBD9, 300, 1370, 2700),
    AMMONIA(0xff9ed5bc, 293, -1, 15),
    UREA_SOLUTION(0xffdde3be, 300, 1080, 1650),
    RESIN_BASE(0xffc48b63, 310, 1140, 3800),
    POLYOL_BLEND(0xffead795, 315, 1050, 3200);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int color, kelvin, density, viscosity;
    Substance(int color, int kelvin, int density, int viscosity) {
        this.color = color;
        this.kelvin = kelvin;
        this.density = density;
        this.viscosity = viscosity;
    }

    public String key() { return "examplemod_" + id; }
    public Fluid fluid() { return FluidRegistry.getFluid(key()); }

    public static void register() {
        ResourceLocation still = new ResourceLocation("minecraft", "blocks/water_still");
        ResourceLocation flow = new ResourceLocation("minecraft", "blocks/water_flow");
        for (Substance s : values()) {
            if (s.fluid() != null) continue;
            Fluid f = new Fluid(s.key(), still, flow).setUnlocalizedName("examplemod." + s.id)
                    .setColor(s.color).setTemperature(s.kelvin).setDensity(s.density)
                    .setGaseous(s.density < 0).setViscosity(s.viscosity);
            if (FluidRegistry.registerFluid(f) && s.density > 0 && s != SOLUTION)
                FluidRegistry.addBucketForFluid(f);
        }
    }
}
