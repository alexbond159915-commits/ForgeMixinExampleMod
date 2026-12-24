package com.example.examplemod.plant;

import java.util.Locale;
import net.minecraft.item.ItemStack;

/** Stable names are used on disk. A study consumes one of each indicated pack per completed set. */
public enum Technology {
    STARCH(4,160,16,1,0,1),
    FIBRES(6,200,24,1,1,0,STARCH),
    SORBENTS(6,200,24,1,1,2,STARCH),
    BINDERS(8,240,32,2,2,0,FIBRES,SORBENTS),
    PURIFICATION(8,240,32,2,2,2,FIBRES,SORBENTS),
    ESTERS(10,300,48,3,3,0,BINDERS,PURIFICATION),
    FILMS(10,300,48,3,3,2,BINDERS,PURIFICATION),
    COMPOSITES(12,400,64,4,4,1,ESTERS,FILMS),
    DRIVES(14,400,80,4,5,0,COMPOSITES),
    RESONANCE(14,400,80,4,5,2,COMPOSITES),
    SURVEY(16,480,96,4,6,1,DRIVES,RESONANCE),
    MINING(20,600,128,4,7,1,SURVEY),
    // Columns 8-11 are the metallurgy page. Append only, preserving old world IDs.
    DRESSING(4,160,20,1,8,0),
    SMELTING(8,240,32,1,9,0,DRESSING),
    REFINING(10,360,48,2,10,0,SMELTING),
    SEMICONDUCTORS(12,420,72,3,11,0,REFINING),
    SINTERING(6,200,24,1,8,2,DRESSING),
    ALLOYS(8,280,40,1,9,2,SMELTING,SINTERING),
    RECOVERY(10,360,56,2,10,2,REFINING,ALLOYS),
    OPTICS(12,420,72,3,11,2,SEMICONDUCTORS,RECOVERY),
    FIXATION(8,280,40,2,12,0,PURIFICATION),
    FILTRATION(6,200,24,1,12,2,FIBRES,SORBENTS),
    CARBAMIDE(10,360,56,2,13,0,FIXATION),
    FOAMS(10,360,64,3,13,2,FILTRATION,ESTERS),
    POLYAMIDES(12,440,72,3,14,0,CARBAMIDE,FOAMS),
    BIOMATERIALS(10,400,64,3,14,2,FOAMS,FILMS),
    CONTAINMENT(16,500,96,4,15,1,POLYAMIDES,BIOMATERIALS,RESONANCE),
    ROLLING(6,200,24,1,16,0,SMELTING),
    INSULATION(8,260,40,2,17,0,ROLLING,BINDERS),
    FABRICATION(10,380,72,3,18,0,INSULATION,COMPOSITES),
    AUTOMATION(12,500,112,4,19,0,FABRICATION,DRIVES);

    public static final int PAGES=5;

    public static final String[] PACKS={"basic_pack","process_pack","organic_pack","precision_pack"};
    public static final Technology[] TREE=values();
    public final String id=name().toLowerCase(Locale.ROOT);
    public final int sets,ticks,fe,packs,column,row;
    public final Technology[] parents;

    Technology(int sets,int ticks,int fe,int packs,int column,int row,Technology... parents) {
        this.sets=sets;
        this.ticks=ticks;
        this.fe=fe;
        this.packs=packs;
        this.column=column;
        this.row=row;
        this.parents=parents;
    }

    public String key() { return "research_"+id; }
    public boolean available(int finished) {
        for (Technology parent:parents) if ((finished & (1<<parent.ordinal()))==0) return false;
        return true;
    }

    public FactoryOrder order() {
        switch (this) {
            case ROLLING: return FactoryOrder.SECTION;
            case INSULATION: return FactoryOrder.PANEL;
            case FABRICATION: return FactoryOrder.CABINET;
            case AUTOMATION: return FactoryOrder.DRIVE;
            default: return null;
        }
    }

    // Existing entries retain their original save IDs. Never revoke sets bought in an older world.
    public Technology industryParent() {
        switch (this) {
            case COMPOSITES: return INSULATION;
            case DRIVES: return FABRICATION;
            case MINING: return AUTOMATION;
            default: return null;
        }
    }

    public boolean eligible(int finished,int paid,int batches) {
        if (!available(finished)) return false;
        Technology extra=industryParent();
        if (paid==0 && extra!=null && (finished & (1<<extra.ordinal()))==0) return false;
        return order()==null || batches>=order().target;
    }

    public static boolean accepts(int lane,ItemStack stack) {
        return lane>=0 && lane<PACKS.length && Programs.is(stack,PACKS[lane]);
    }
}
