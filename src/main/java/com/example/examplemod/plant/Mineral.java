package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.block.Block;

public enum Mineral {
    // Formula, min/max Y, attempts, vein size, pickaxe level and game assay.
    MALACHITE("Cu2CO3(OH)2", 12, 63, 4, 6, 1, 42, Plant.WASHER),
    CHALCOPYRITE("CuFeS2", 5, 43, 3, 6, 2, 28, Plant.FLOTATION_CELL),
    MAGNETITE("Fe3O4", 4, 48, 4, 7, 1, 61, Plant.MAGNETIC_SEPARATOR),
    HEMATITE("Fe2O3", 12, 72, 4, 7, 1, 58, Plant.VIBRATING_SCREEN),
    PYRITE("FeS2", 6, 58, 3, 6, 1, 44, Plant.FLOTATION_CELL),
    CASSITERITE("SnO2", 6, 49, 3, 6, 1, 53, Plant.WASHER),
    SPHALERITE("ZnS", 7, 48, 3, 5, 2, 46, Plant.FLOTATION_CELL),
    HALITE("NaCl", 26, 75, 4, 9, 1, 88, Plant.VIBRATING_SCREEN),
    FLUORITE("CaF2", 6, 32, 2, 5, 2, 76, Plant.FLOTATION_CELL),
    CALCITE("CaCO3", 15, 80, 5, 8, 1, 90, Plant.VIBRATING_SCREEN),
    APATITE("Ca5(PO4)3F", 16, 64, 3, 6, 1, 64, Plant.FLOTATION_CELL),
    ROCK_QUARTZ("SiO2", 10, 68, 4, 8, 1, 94, Plant.WASHER),
    BAUXITE("Al oxides", 34, 94, 4, 7, 1, 48, Plant.WASHER),
    RUTILE("TiO2", 6, 28, 2, 4, 2, 56, Plant.CENTRIFUGE),
    CHROMITE("FeCr2O4", 5, 27, 2, 5, 2, 40, Plant.MAGNETIC_SEPARATOR),
    OIL_SHALE("kerogen", 12, 55, 3, 8, 1, 33, Plant.VIBRATING_SCREEN);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int minY, maxY, attempts, size, level, grade;
    public final String formula;
    public final Plant separator;
    public Block ore;
    Mineral(String formula, int minY, int maxY, int attempts, int size, int level, int grade, Plant separator) {
        this.formula = formula;
        this.minY = minY;
        this.maxY = maxY;
        this.attempts = attempts;
        this.size = size;
        this.level = level;
        this.grade = grade;
        this.separator = separator;
    }
}
