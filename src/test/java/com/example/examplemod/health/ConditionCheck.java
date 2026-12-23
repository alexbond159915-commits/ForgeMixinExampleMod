package com.example.examplemod.health;

import java.util.Arrays;
import static com.example.examplemod.health.Condition.*;

/** Standalone Java 8 regression checks. */
public final class ConditionCheck {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Condition c=new Condition();
        c.trauma(LEFT_LEG,32,true,0);
        check((c.flags(LEFT_LEG)&(BLEED|BROKEN))==(BLEED|BROKEN),"fracture and bleeding");
        check(c.damage[RIGHT_LEG]==0 && !c.treat(RIGHT_LEG,1),"side isolation");
        c.trauma(CHEST,30,false,1);
        c.trauma(BELLY,24,false,0);
        check(c.damage[HEART]==15 && c.damage[STOMACH]==12,"internal injury");
        check(!c.treat(LEFT_LEG,3) && !c.treat(-1,5),"invalid action");
        for (int i=0;i<80;i++) c.advance(false,false);
        check(c.worstInfection()>0 && c.loss>0,"delayed infection and blood loss");
        int[] state=c.save();
        c=Condition.read(state);
        check(Arrays.equals(state,c.save()),"case persistence");
        check(c.treat(LEFT_LEG,0) && !c.treat(LEFT_LEG,0),"bandage once");
        check(c.worstInfection()>0 && c.treat(LEFT_LEG,2) && c.worstInfection()==0,"clean dressing");
        check(c.treat(LEFT_LEG,1) && c.treat(LEFT_LEG,3) && c.damage[LEFT_LEG]==0,"patch after splint");
        check(c.treat(HEART,4) && !c.treat(HEART,4),"organ repair");
        c.expose(true);
        c.expose(false);
        check(c.toxin==88 && c.damage[LUNGS]>0 && c.damage[LIVER]>0,"fumes");
        check(c.treat(HEAD,5) && !c.treat(HEAD,5) && c.boost>0,"cooldown");
        for (int i=0;i<10;i++) c.advance(false,false);
        check(c.treat(HEAD,5) && c.load>=OVERDOSE && c.boost==0 && c.damage[HEART]>0,"overdose");
        c.hit(RIGHT_ARM,100,true);
        for (int i=0;i<2400;i++) c.advance(false,false);
        check(!c.active(),"eventual recovery with no supplies");
        check(!Condition.read(new int[2]).active(),"malformed state");
        System.out.println("ConditionCheck passed");
    }
}
