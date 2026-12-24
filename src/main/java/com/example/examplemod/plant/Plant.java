package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.block.Block;

public enum Plant {
    JAW_CRUSHER(MachineLayout.RACK),
    BALL_MILL(MachineLayout.BENCH),
    VIBRATING_SCREEN(MachineLayout.RACK),
    MAGNETIC_SEPARATOR(MachineLayout.BENCH),
    FLOTATION_CELL(MachineLayout.COLUMN),
    CENTRIFUGE(MachineLayout.COLUMN),
    ARC_FURNACE(MachineLayout.FOUNDRY),
    CHEMICAL_MIXER(MachineLayout.SINGLE),
    FILTER_PRESS(MachineLayout.COLUMN),
    EVAPORATOR(MachineLayout.COLUMN),
    CRYSTALLIZER(MachineLayout.BATH),
    DISTILLER(MachineLayout.COLUMN),
    FRACTIONATOR(MachineLayout.SHALE, 3),
    ELECTROLYZER(MachineLayout.BATH),
    DRYING_CABINET(MachineLayout.SINGLE),
    ABSORBER(MachineLayout.TWIN, 2),
    AUTOCLAVE(MachineLayout.PILOT),
    SOLVENT_EXTRACTOR(MachineLayout.COLUMN),
    AIR_SEPARATOR(MachineLayout.AIR, 2),
    HEAT_EXCHANGER(MachineLayout.SINGLE),
    RADIATOR(MachineLayout.SINGLE),
    COOLING_TOWER(MachineLayout.TWIN, 2),
    SUPERHEATER(MachineLayout.COOLED),
    COMPRESSOR(MachineLayout.GAS),
    VACUUM_PUMP(MachineLayout.SINGLE),
    STEAM_TURBINE(MachineLayout.TURBINE),
    HEAT_STORE(MachineLayout.SINGLE),
    LAB_BENCH(MachineLayout.BENCH),
    TRANSFORMER(MachineLayout.SINGLE),
    RECTIFIER(MachineLayout.SINGLE),
    FUSE_BOX(MachineLayout.SINGLE),
    BATTERY_RACK(MachineLayout.SINGLE),
    ALTERNATOR(MachineLayout.COOLED),
    CHIP_FAB(MachineLayout.LITHO),
    CRYOCOOLER(MachineLayout.CHILLER),
    CHEMICAL_REACTOR(MachineLayout.PILOT),
    WASHER(MachineLayout.RACK),
    ASSEMBLY_LINE(MachineLayout.LINE),
    MAGNETIZER(MachineLayout.BENCH),
    HIGH_SPEED_CENTRIFUGE(MachineLayout.SEPARATOR),
    PM_TURBINE(MachineLayout.TURBINE),
    FLOW_REACTOR(MachineLayout.FLOW, 1),
    MEMBRANE_UNIT(MachineLayout.PRESS),
    POLYMER_REACTOR(MachineLayout.RESIN, 2),
    LAMINATOR(MachineLayout.ROLLER),
    PRECISION_FAB(MachineLayout.CLEAN_ROOM),
    HYDROLYSIS_REACTOR(MachineLayout.HYDRO),
    STIRRED_REACTOR(MachineLayout.KETTLE),
    POLYCONDENSER(MachineLayout.VACUUM),
    PUMPJACK(MachineLayout.JACK),
    OIL_COLUMN(MachineLayout.FRACTION),
    CATALYTIC_REFORMER(MachineLayout.REFORMER),
    AROMATIC_REACTOR(MachineLayout.AROMATICS),
    INDUSTRIAL_EXTRUDER(MachineLayout.EXTRUSION),
    DIESEL_GENSET(MachineLayout.DIESEL),
    ORGANIC_SYNTHESIZER(MachineLayout.SYNTHESIS),
    RESEARCH_LAB(MachineLayout.LAB),
    QUARRY(MachineLayout.GANTRY),
    SERIES_WORKS(MachineLayout.WORKS);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final int stages;
    public Block block;
    public final MachineLayout layout;
    Plant(MachineLayout layout) { this(layout,0); }
    Plant(MachineLayout layout,int stages) { this.layout=layout; this.stages=stages; }

    public boolean organicReactor() {
        return this==HYDROLYSIS_REACTOR || this==STIRRED_REACTOR || this==POLYCONDENSER
                || this==CATALYTIC_REFORMER || this==AROMATIC_REACTOR || this==ORGANIC_SYNTHESIZER;
    }

    public boolean windowed() { return this==STIRRED_REACTOR || this==POLYCONDENSER || this==AROMATIC_REACTOR || this==ORGANIC_SYNTHESIZER; }

    public boolean dualFeed() {
        return this==FLOW_REACTOR || this==POLYMER_REACTOR || this==HYDROLYSIS_REACTOR
                || this==STIRRED_REACTOR || this==AROMATIC_REACTOR || this==ORGANIC_SYNTHESIZER;
    }

    public boolean refineryStructure() {
        return this==PUMPJACK || this==OIL_COLUMN || this==INDUSTRIAL_EXTRUDER || this==DIESEL_GENSET;
    }

    public boolean mechanicalDrive() {
        return this==ASSEMBLY_LINE || this==COMPRESSOR || this==PUMPJACK || this==INDUSTRIAL_EXTRUDER || this==DIESEL_GENSET;
    }

    public boolean acceptsProcessor() {
        switch (this) {
            case FLOW_REACTOR: case MEMBRANE_UNIT: case POLYMER_REACTOR: case LAMINATOR:
            case PRECISION_FAB: case CHIP_FAB: case CHEMICAL_MIXER: case CHEMICAL_REACTOR:
            case FILTER_PRESS: case DRYING_CABINET: case ELECTROLYZER: case CENTRIFUGE:
            case HIGH_SPEED_CENTRIFUGE: case AUTOCLAVE: case SOLVENT_EXTRACTOR: case INDUSTRIAL_EXTRUDER:
                return true;
            default: return false;
        }
    }

    public boolean generator() { return this == STEAM_TURBINE || this == PM_TURBINE || this == ALTERNATOR || this == DIESEL_GENSET; }
    public boolean relay() { return this == TRANSFORMER || this == RECTIFIER || this == FUSE_BOX; }
    public boolean passive() { return this == RADIATOR || this == HEAT_STORE || this == HEAT_EXCHANGER; }
}
