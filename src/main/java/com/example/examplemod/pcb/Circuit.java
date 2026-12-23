package com.example.examplemod.pcb;

/** Each non-empty cell needs resist. 'o' is also a solder joint, numbered in reading order. */
public enum Circuit {
    CHIP("chip", "chip_die", "microchip", 9, 29,
            ".........",
            "###......",
            "..#o.....",
            ".....o#..",
            "......###",
            "........."),
    POWER("power", "microchip", "power_board", 11, 28,
            "##.......",
            ".##o.o###",
            ".........",
            ".........",
            "###o.o##.",
            ".......##"),
    CONTROL("control", "microchip", "control_board", 12, 26,
            "###o.o###",
            ".........",
            "##...o###",
            ".##o.....",
            ".........",
            "###o.o###"),
    PRECISION("precision", "logic_chip", "precision_board", 14, 25,
            "##o.#.o##",
            "....o....",
            "##....o##",
            ".#o......",
            "....o....",
            "##o.#.o##");

    public static final int WIDTH=9, HEIGHT=6, CELLS=WIDTH*HEIGHT;
    public static final int ERASE=CELLS, ETCH=2*CELLS, CLEAR=ETCH+1, PRESS=CLEAR+1, RELEASE=118;
    public final String mask, etched, component, result;
    public final long traces;
    private final long pads;
    public final int minHeat, maxHeat, contacts, complete;

    Circuit(String key,String component,String result,int minHeat,int maxHeat,String... rows) {
        this.component=component;
        this.result=result;
        mask=key+"_mask";
        etched="etched_"+key;
        this.minHeat=minHeat;
        this.maxHeat=maxHeat;
        if (rows.length!=HEIGHT) throw new IllegalArgumentException(key);
        long tracks=0, joints=0;
        for (int y=0;y<HEIGHT;y++) {
            if (rows[y].length()!=WIDTH) throw new IllegalArgumentException(key);
            for (int x=0;x<WIDTH;x++) {
                long bit=1L<<(y*WIDTH+x);
                char ch=rows[y].charAt(x);
                if (ch=='o') joints|=bit;
                if (ch=='o' || ch=='#') tracks|=bit;
                else if (ch!='.') throw new IllegalArgumentException(key);
            }
        }
        traces=tracks;
        pads=joints;
        contacts=Long.bitCount(pads);
        if (contacts==0 || PRESS+contacts>RELEASE) throw new IllegalArgumentException(key);
        complete=(1<<contacts)-1;
    }

    public int padAt(int cell) {
        if (cell<0 || cell>=CELLS) return -1;
        long bit=1L<<cell;
        return (pads & bit)==0 ? -1 : Long.bitCount(pads & (bit-1));
    }

    public static long draw(long draft,int action) {
        if (action==CLEAR) return 0L;
        if (action<0 || action>=ETCH) return draft;
        return action<ERASE ? draft | (1L<<action) : draft & ~(1L<<(action-ERASE));
    }

    public boolean hotEnough(long ticks) {
        return ticks>=minHeat && ticks<=maxHeat;
    }
}
