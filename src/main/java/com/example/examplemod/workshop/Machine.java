package com.example.examplemod.workshop;

/** Registry IDs are permanent. Position in this enum is not stored in saves. */
public enum Machine {
    BOILER("steam_boiler", 1, 0),
    MILL("rolling_mill", 1, 16000),
    DRAWER("wire_drawer", 1, 16000),
    ASSEMBLER("assembler", 3, 16000),
    PUMP("water_pump", 0, 16000),
    BANK("capacitor_bank", 0, 250000),
    DYNAMO("hand_dynamo", 0, 2400),
    CONDENSER("basic_condenser", 0, 0);

    public final String id;
    public final int inputs;
    public final int capacity;

    Machine(String id, int inputs, int capacity) {
        this.id = id;
        this.inputs = inputs;
        this.capacity = capacity;
    }

    public boolean processesItems() {
        return this == MILL || this == DRAWER || this == ASSEMBLER;
    }
}
