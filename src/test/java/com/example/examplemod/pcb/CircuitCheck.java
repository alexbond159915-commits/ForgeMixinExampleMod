package com.example.examplemod.pcb;

import java.util.HashSet;
import java.util.Set;

/** Run main with Java 8. This test and Circuit.java do not require a Minecraft installation. */
public final class CircuitCheck {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static long sync(long draft) {
        long client=0;
        for (int i=0;i<4;i++) {
            int shift=i*16;
            short packet=(short)(draft>>>shift);
            client=(client & ~(65535L<<shift)) | ((packet & 65535L)<<shift);
        }
        return client;
    }

    public static void main(String[] args) {
        check(Circuit.RELEASE<128,"Signed window button overflow");
        check(Circuit.ERASE==Circuit.CELLS && Circuit.ETCH==2*Circuit.CELLS,"Action collision");
        check(Circuit.CLEAR>Circuit.ETCH && Circuit.PRESS>Circuit.CLEAR,"Control collision");
        check(Circuit.CELLS<64,"Draft overflows long");
        Set<String> seen=new HashSet<>();
        for (Circuit c:Circuit.values()) {
            check(seen.add(c.mask) && seen.add(c.etched) && seen.add(c.result),"Duplicate board ID");
            long draft=0L;
            int joints=0;
            for (int i=0;i<Circuit.CELLS;i++) {
                long bit=1L<<i;
                if ((c.traces&bit)!=0) draft=Circuit.draw(draft,i);
                check(sync(draft)==draft,"Signed property sync");
                int pad=c.padAt(i);
                if (pad<0) continue;
                check((c.traces&bit)!=0,"Pad outside track");
                check(Circuit.PRESS+pad<Circuit.RELEASE,"Pad ID overflow");
                check((joints&(1<<pad))==0,"Repeated joint");
                joints|=1<<pad;
            }
            check(c.padAt(-1)==-1 && c.padAt(Circuit.CELLS)==-1,"Padding hit");
            check(joints==c.complete && draft==c.traces,"Incomplete board");
            for (int i=0;i<Circuit.CELLS;i++) {
                boolean trace=(draft&(1L<<i))!=0;
                long error=Circuit.draw(draft,i+(trace?Circuit.ERASE:0));
                check(error!=c.traces,"One-cell error must block etching");
                check(Circuit.draw(error,i+(trace?0:Circuit.ERASE))==c.traces,"Correction");
            }
            check(Circuit.draw(draft,Circuit.CLEAR)==0,"Clear draft");
            check(Circuit.draw(draft,-1)==draft && Circuit.draw(draft,Circuit.PRESS)==draft,"Unexpected draw");
            check(!c.fits(-1,0,0) && !c.fits(c.contacts,0,0),"Invalid footprint");
            int installed=0;
            check(c.contacts*Circuit.CHOICES<=Circuit.CELLS,"Mount action overflow");
            check(c.missing(0,true)>0 && c.missing(0,false)>0,"Missing component type");
            for (int pad=0;pad<c.contacts;pad++) {
                int choice=c.footprint(pad);
                for (int type=-1;type<=Circuit.CHOICES;type++)
                    check(c.fits(pad,type,installed)==(type==choice),"Wrong part or orientation");
                installed|=1<<pad;
                check(!c.fits(pad,choice,installed),"Duplicate part");
                check(c.missing(installed,true)+c.missing(installed,false)==c.contacts-pad-1,"Parts count");
                check(!c.hotEnough(pad,c.start(pad)-1) && c.hotEnough(pad,c.start(pad)),"Cold boundary");
                check(c.hotEnough(pad,c.limit(pad)) && !c.hotEnough(pad,c.limit(pad)+1),"Hot boundary");
            }
            check(!c.hotEnough(-1,c.minHeat),"Invalid contact");
            System.out.println(c.name()+" OK, "+c.contacts+" contacts");
        }
    }
}
