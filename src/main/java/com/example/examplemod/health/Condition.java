package com.example.examplemod.health;

/** Per-player game state. All timers advance in online seconds, not world time. */
public final class Condition {
    public static final int HEAD=0, CHEST=1, BELLY=2, LEFT_ARM=3, RIGHT_ARM=4, LEFT_LEG=5, RIGHT_LEG=6,
            LUNGS=7, HEART=8, STOMACH=9, LIVER=10, SITES=11;
    public static final String[] SUPPLIES={"bandage","splint","clean_wrap","repair_patch","support_mesh","reserve_cell"};
    public static final int BLEED=1, BROKEN=2, INFECTED=4, OPEN=8;
    public static final int OVERDOSE=75, CELL_LOAD=46;
    final int[] damage=new int[SITES], bleed=new int[LUNGS], open=new int[LUNGS], infection=new int[LUNGS];
    private int fractures, clock;
    int loss, toxin, load, boost, cooldown;

    private static int clamp(int x) { return Math.max(0,Math.min(x,100)); }

    void hit(int where,int amount,boolean wound) {
        if (amount<=0) return;
        damage[where]=clamp(damage[where]+amount);
        if (where>=LUNGS) return;
        if (where>=LEFT_ARM && amount>=26) fractures|=1<<where;
        if (wound && amount>=8) {
            open[where]=Math.max(1,open[where]);
            bleed[where]=Math.max(bleed[where],Math.min(60,amount+8));
        }
    }

    void trauma(int site,int amount,boolean wound,int side) {
        hit(site,amount,wound);
        if (amount<20) return;
        if (site==CHEST) hit(side==0?LUNGS:HEART,amount/2,false);
        if (site==BELLY) hit(side==0?STOMACH:LIVER,amount/2,false);
    }

    void expose(boolean dense) {
        toxin=clamp(toxin+(dense?56:32));
        hit(LUNGS,dense?18:9,false);
        if (toxin>=75) hit(LIVER,12,false);
    }

    int flags(int s) {
        if (s>=LUNGS) return 0;
        return (bleed[s]>0?BLEED:0) | (fractures>>s&1)*BROKEN
                | (infection[s]>0?INFECTED:0) | (open[s]>0?OPEN:0);
    }

    public static boolean allowed(int site,int damage,int flags,int action,int cooldown) {
        if (site<0 || site>=SITES) return false;
        switch (action) {
            case 0: return (flags&(BLEED|OPEN))!=0;
            case 1: return (flags&BROKEN)!=0;
            case 2: return (flags&(INFECTED|OPEN|BLEED))!=0;
            case 3: return site<LUNGS && damage>0 && flags==0;
            case 4: return site>=LUNGS && damage>0;
            case 5: return cooldown==0;
            default: return false;
        }
    }

    boolean treat(int site,int action) {
        if (site<0 || site>=SITES || !allowed(site,damage[site],flags(site),action,cooldown)) return false;
        switch (action) {
            case 0: open[site]=bleed[site]=0; break;
            case 1: fractures&=~(1<<site); break;
            case 2: open[site]=bleed[site]=infection[site]=0; break;
            case 3: damage[site]=clamp(damage[site]-40); break;
            case 4: damage[site]=clamp(damage[site]-30); break;
            case 5:
                load=clamp(load+CELL_LOAD);
                cooldown=10;
                boost=load>=OVERDOSE?0:24;
                if (load>=OVERDOSE) hit(HEART,15,false);
                break;
            default: return false;
        }
        return true;
    }

    int worstInfection() {
        int n=0;
        for (int v:infection) n=Math.max(n,v);
        return n;
    }

    boolean bleeding() {
        for (int v:bleed) if (v>0) return true;
        return false;
    }

    boolean active() {
        for (int i=0;i<SITES;i++) if (damage[i]>0 || flags(i)!=0) return true;
        return loss+toxin+load+boost+cooldown>0;
    }

    // The existing health bar remains authoritative. True requests a periodic, nonlethal penalty.
    boolean advance(boolean resting,boolean poisoned) {
        clock=(clock+1)%120;
        boolean losing=bleeding();
        for (int s=0;s<LUNGS;s++) {
            if (bleed[s]>0) {
                if (clock%2==0) loss=clamp(loss+1);
                bleed[s]--;
            }
            if (open[s]>0) {
                if (++open[s]>=60 && clock%4==0) infection[s]=clamp(infection[s]+4);
                if (open[s]>=160) open[s]=0;
            } else if (infection[s]>0 && clock%4==0) infection[s]--;
        }
        if (!losing && clock%3==0) loss=clamp(loss-(resting?2:1));
        if (poisoned) toxin=clamp(toxin+2);
        else if (clock%(damage[LIVER]>=10?4:2)==0) toxin=clamp(toxin-1);
        if (load>0 && clock%2==0) load--;
        if (boost>0) boost--;
        if (cooldown>0) cooldown--;
        for (int s=0;s<SITES;s++) {
            if (damage[s]==0) continue;
            // Untreated fractures slowly mend even if a player has lost all supplies.
            if (clock==0 && (flags(s)&BROKEN)!=0 && damage[s]<=30) fractures&=~(1<<s);
            if ((flags(s)&~BROKEN)!=0) continue;
            int period=(flags(s)&BROKEN)!=0?12:s>=LUNGS?8:4;
            if (clock%period==0) damage[s]=clamp(damage[s]-(resting?2:1));
        }
        return clock%5==0 && (loss>=50 || worstInfection()>=50 || toxin>=50 || load>=OVERDOSE);
    }

    // Fixed layout v1. Reject partial data rather than crossing site boundaries.
    int[] save() {
        int[] data=new int[SITES+3*LUNGS+7];
        int i=0;
        for (int[] set:new int[][]{damage,bleed,open,infection})
            for (int value:set) data[i++]=value;
        data[i++]=fractures;
        data[i++]=clock;
        data[i++]=loss;
        data[i++]=toxin;
        data[i++]=load;
        data[i++]=boost;
        data[i]=cooldown;
        return data;
    }

    static Condition read(int[] data) {
        Condition c=new Condition();
        if (data.length!=SITES+3*LUNGS+7) return c;
        int i=0;
        for (int[] set:new int[][]{c.damage,c.bleed,c.open,c.infection})
            for (int k=0;k<set.length;k++) {
                int n=data[i++];
                set[k]=set==c.open?Math.max(0,Math.min(160,n)):clamp(n);
            }
        c.fractures=data[i++]&0x78;
        c.clock=Math.floorMod(data[i++],120);
        c.loss=clamp(data[i++]);
        c.toxin=clamp(data[i++]);
        c.load=clamp(data[i++]);
        c.boost=clamp(data[i++]);
        c.cooldown=clamp(data[i]);
        return c;
    }
}
