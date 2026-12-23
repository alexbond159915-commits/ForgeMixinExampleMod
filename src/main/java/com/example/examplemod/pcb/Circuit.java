package com.example.examplemod.pcb;

/** A trace ends at a component footprint. Order of the footprints is also the save format. */
public enum Circuit {
    CHIP("chip", "chip_die", "microchip", 9, 23, 3,
            ".........",
            "###......",
            "..#R.....",
            ".....^#..",
            "......###",
            "........."),
    POWER("power", "microchip", "power_board", 11, 23, 2,
            "##.......",
            ".##R.>###",
            ".........",
            ".........",
            "###<.R##.",
            ".......##"),
    CONTROL("control", "microchip", "control_board", 12, 21, 2,
            "###R.^###",
            ".........",
            "##...R###",
            ".##R.....",
            ".........",
            "###v.R###"),
    PRECISION("precision", "logic_chip", "precision_board", 14, 21, 2,
            "##^.#.R##",
            "....>....",
            "##....R##",
            ".#R......",
            "....<....",
            "##R.#.v##");

    public static final int WIDTH=9, HEIGHT=6, CELLS=WIDTH*HEIGHT;
    public static final int ERASE=CELLS, ETCH=2*CELLS, CLEAR=ETCH+1, PRESS=CLEAR+1, RELEASE=118;
    // The 54 draw buttons are only used on an unetched blank. After etching, the
    // first 40 IDs encode a footprint and one of five choices (R, Q up/right/down/left).
    private static final String SYMBOLS="R^>v<";
    public static final int CHOICES=5;
    public final String mask, etched, component, result;
    public final long traces;
    private final long pads;
    private final int[] parts=new int[RELEASE-PRESS];
    public final int minHeat, maxHeat, contacts, complete, tolerance, transistors;

    Circuit(String key,String component,String result,int minHeat,int maxHeat,int tolerance,String... rows) {
        this.component=component;
        this.result=result;
        mask=key+"_mask";
        etched="etched_"+key;
        this.minHeat=minHeat;
        this.maxHeat=maxHeat;
        this.tolerance=tolerance;
        if (rows.length!=HEIGHT) throw new IllegalArgumentException(key);
        long tracks=0, joints=0;
        int n=0, q=0;
        for (int y=0;y<HEIGHT;y++) {
            if (rows[y].length()!=WIDTH) throw new IllegalArgumentException(key);
            for (int x=0;x<WIDTH;x++) {
                long bit=1L<<(y*WIDTH+x);
                char ch=rows[y].charAt(x);
                if (ch=='.') continue;
                tracks|=bit;
                if (ch=='#') continue;
                int part=SYMBOLS.indexOf(ch);
                if (part<0 || n>=parts.length) throw new IllegalArgumentException(key);
                parts[n]=part;
                if (part!=0) q|=1<<n;
                joints|=bit;
                n++;
            }
        }
        traces=tracks;
        pads=joints;
        contacts=n;
        transistors=q;
        if (contacts==0 || tolerance<1 || minHeat>=maxHeat) throw new IllegalArgumentException(key);
        complete=(1<<contacts)-1;
    }

    public int padAt(int cell) {
        if (cell<0 || cell>=CELLS) return -1;
        long bit=1L<<cell;
        return (pads & bit)==0 ? -1 : Long.bitCount(pads & (bit-1));
    }

    public int footprint(int pad) { return pad>=0 && pad<contacts ? parts[pad] : -1; }
    public boolean fits(int pad,int choice,int installed) {
        return choice>=0 && footprint(pad)==choice && (installed&(1<<pad))==0;
    }
    public int missing(int installed,boolean transistor) {
        return Integer.bitCount(complete & ~installed & (transistor ? transistors : ~transistors));
    }

    public static long draw(long draft,int action) {
        if (action==CLEAR) return 0L;
        if (action<0 || action>=ETCH) return draft;
        return action<ERASE ? draft | (1L<<action) : draft & ~(1L<<(action-ERASE));
    }

    public int start(int pad) { return minHeat+(footprint(pad)>0 ? 2 : 0); }
    public int limit(int pad) { return maxHeat+(footprint(pad)>0 ? 1 : 0); }
    public boolean hotEnough(int pad,long ticks) {
        return footprint(pad)>=0 && ticks>=start(pad) && ticks<=limit(pad);
    }
}
