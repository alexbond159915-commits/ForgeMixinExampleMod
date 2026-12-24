package com.example.examplemod.client.model;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import static com.example.examplemod.client.model.IndustrialMesh.*;

/** A common three-bay chassis with open conveyor approaches on three sides of the console. */
@SideOnly(Side.CLIENT)
final class WorksModel {
    private static final IndustrialMesh BED=new IndustrialMesh();
    private static final IndustrialMesh PRESS=new IndustrialMesh();
    private static final IndustrialMesh WHEEL=new IndustrialMesh();

    static {
        IndustrialMesh m=BED;
        // Rear cooling and control cabinets. Their louvres also face outwards on a row of presses.
        m.box(BLACK,0,.115,2,2.88,.21,.9);
        m.box(FRAME,0,1.05,2,2.97,1.72,.92);
        m.box(STEEL,0,1.93,2,2.98,.095,.96);
        for (int i=-1;i<=1;i++) {
            m.box(i==0?BLACK:NAVY,i,1.05,2.47,.91,1.56,.04);
            m.box(BLACK,i,1.38,2.494,.73,.6,.025);
            for (int j=0;j<6;j++) m.box(STEEL,i,1.14+.09*j,2.517,.67,.029,.035);
            m.box(GOLD,i,.43,2.495,.76,.062,.025);
        }
        m.box(BLACK,0,.145,1,2.88,.26,.92);
        m.box(STEEL,0,.315,1,2.97,.115,.96);
        for (int s:new int[]{-1,1}) {
            double x=1.177*s;
            m.box(FRAME,x,1.09,1,.57,1.58,.89);
            m.box(NAVY,x,1.11,.55,.49,1.3,.086);
            m.box(GOLD,x,1.65,.497,.5,.122,.041);
            for (int j=0;j<5;j++) m.box(BLACK,x,.55+.075*j,.49,.35,.038,.06);
            m.box(BLACK,s*1.467,1.07,1,.032,1.39,.75);
            m.box(NAVY,s*1.486,1.25,1,.037,.89,.69);
            for (int j=0;j<6;j++) m.box(STEEL,s*1.49,.53+j*.066,1,.035,.025,.59);
            m.post(STEEL,.745*s,.86,.38,1.78,.075);
            m.post(BLACK,.745*s,.86,.38,.55,.13);
            m.post(GOLD,.745*s,.86,1.47,1.72,.12);
            m.post(COPPER,.9*s,1.47,.22,1.72,.042);
        }
        m.box(FRAME,0,1.835,1,2.975,.26,.964);
        m.box(STEEL,0,1.97,1,2.985,.045,.984);
        m.box(FRAME,0,1.45,.05,.97,.875,1.047);
        m.box(NAVY,0,1.89,.034,.98,.14,1.05);
        m.drum(BLACK,0,1.46,-.486,-.37,.424);
        m.drum(STEEL,0,1.46,-.491,-.476,.386);
        m.drum(BLACK,0,1.46,-.497,-.478,.342);
        for (int i=0;i<8;i++) {
            double a=i*Math.PI/4;
            WHEEL.brace(i==0?GOLD:NAVY,0,0,.33*Math.cos(a),.33*Math.sin(a),0,.074,.051);
        }
        WHEEL.drum(STEEL,0,0,-.061,.012,.124);
        WHEEL.drum(BLACK,0,0,-.074,.003,.067);
        m.box(BLACK,0,.426,1.12,1.28,.116,.68);
        m.box(STEEL,0,.525,1.12,1.16,.085,.64);
        m.box(COPPER,0,.588,1.12,.87,.039,.505);
        m.post(BLACK,0,1.16,1.36,1.72,.285);
        PRESS.post(STEEL,0,1.16,.19,1.12,.166);
        PRESS.box(FRAME,0,.153,1.12,1.68,.22,.69);
        PRESS.box(STEEL,0,.03,1.12,1.1,.089,.587);
        for (int i=-5;i<=5;i++)
            PRESS.box((i&1)==0?GOLD:BLACK,i*.13,.15,.761,.131,.149,.034);
        BED.finish();
        PRESS.finish();
        WHEEL.finish();
    }

    static void render(float drive) {
        BED.draw();
        GlStateManager.pushMatrix();
        try {
            // Eight full strokes per 256 tick counter rollover, no discontinuity at the boundary.
            GlStateManager.translate(0,.84+.213*Math.cos(drive*Math.PI/16),0);
            PRESS.draw();
        } finally { GlStateManager.popMatrix(); }
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0,1.46,-.519);
            GlStateManager.rotate(-drive*11.25F,0,0,1);
            WHEEL.draw();
        } finally { GlStateManager.popMatrix(); }
    }
}
