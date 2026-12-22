package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.block.Block;

public enum Plant {
    JAW_CRUSHER,
    BALL_MILL,
    VIBRATING_SCREEN,
    MAGNETIC_SEPARATOR,
    FLOTATION_CELL,
    CENTRIFUGE,
    ARC_FURNACE,
    CHEMICAL_MIXER,
    FILTER_PRESS,
    EVAPORATOR,
    CRYSTALLIZER,
    DISTILLER,
    FRACTIONATOR(3),
    ELECTROLYZER,
    DRYING_CABINET,
    ABSORBER(2),
    AUTOCLAVE,
    SOLVENT_EXTRACTOR,
    AIR_SEPARATOR(2),
    HEAT_EXCHANGER,
    RADIATOR,
    COOLING_TOWER(2),
    SUPERHEATER,
    COMPRESSOR,
    VACUUM_PUMP,
    STEAM_TURBINE,
    HEAT_STORE,
    LAB_BENCH,
    TRANSFORMER,
    RECTIFIER,
    FUSE_BOX,
    BATTERY_RACK,
    ALTERNATOR,
    CHIP_FAB,
    CRYOCOOLER,
    CHEMICAL_REACTOR,
    WASHER,
    ASSEMBLY_LINE,
    MAGNETIZER,
    HIGH_SPEED_CENTRIFUGE,
    PM_TURBINE,
    FLOW_REACTOR(1),
    MEMBRANE_UNIT,
    POLYMER_REACTOR(2),
    LAMINATOR,
    PRECISION_FAB,
    HYDROLYSIS_REACTOR,
    STIRRED_REACTOR,
    POLYCONDENSER;

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int stages;
    public Block block;
    Plant() { this(0); }
    Plant(int stages) { this.stages = stages; }

    public boolean organicReactor() {
        return this==HYDROLYSIS_REACTOR || this==STIRRED_REACTOR || this==POLYCONDENSER;
    }

    public boolean windowed() { return this==STIRRED_REACTOR || this==POLYCONDENSER; }

    public boolean dualFeed() {
        return this==FLOW_REACTOR || this==POLYMER_REACTOR || this==HYDROLYSIS_REACTOR || this==STIRRED_REACTOR;
    }

    public boolean acceptsProcessor() {
        switch (this) {
            case FLOW_REACTOR: case MEMBRANE_UNIT: case POLYMER_REACTOR: case LAMINATOR:
            case PRECISION_FAB: case CHIP_FAB: case CHEMICAL_MIXER: case CHEMICAL_REACTOR:
            case FILTER_PRESS: case DRYING_CABINET: case ELECTROLYZER: case CENTRIFUGE:
            case HIGH_SPEED_CENTRIFUGE: case AUTOCLAVE: case SOLVENT_EXTRACTOR:
                return true;
            default: return false;
        }
    }

    public boolean generator() { return this == STEAM_TURBINE || this == PM_TURBINE || this == ALTERNATOR; }
    public boolean relay() { return this == TRANSFORMER || this == RECTIFIER || this == FUSE_BOX; }
    public boolean passive() { return this == RADIATOR || this == HEAT_STORE || this == HEAT_EXCHANGER; }
}
