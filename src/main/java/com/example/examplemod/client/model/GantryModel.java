package com.example.examplemod.client.model;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import static com.example.examplemod.client.model.IndustrialMesh.*;

/** Four floor anchors, two travel rails, a moving bridge and a telescoping rotary head. */
@SideOnly(Side.CLIENT)
final class GantryModel {
    private static final IndustrialMesh FRAMEWORK=new IndustrialMesh();
    private static final IndustrialMesh BRIDGE=new IndustrialMesh();
    private static final IndustrialMesh HEAD=new IndustrialMesh();
    private static final IndustrialMesh BIT=new IndustrialMesh();

    static {
        IndustrialMesh m=FRAMEWORK;
        for (int s:new int[]{-1,1}) {
            double x=s*2;
            for (int z:new int[]{0,3}) {
                m.box(BLACK,x,.15,z,.96,.29,.96);
                m.box(STEEL,x,.43,z,.84,.29,.84);
                for (int a:new int[]{-1,1}) {
                    m.box(GOLD,x+a*.251,2,z,.149,2.88,.55);
                    m.box(FRAME,x,2,z+a*.185,.43,2.78,.11);
                }
                for (int k=0;k<6;k++) m.box(k%2==0?FRAME:STEEL,x,.77+k*.472,z,.752,.119,.709);
                m.box(GOLD,x,3.54,z,.95,.79,.92);
                m.box(BLACK,x,3.52,z-.463,.758,.294,.042);
                for (int k=-1;k<=1;k++) m.box(RED,x+k*.219,3.52,z-.49,.122,.234,.021);
            }
            m.box(FRAME,x,3.55,1.5,.51,.47,2.18);
            m.box(STEEL,x,3.852,1.5,.437,.135,2.08);
            m.box(BLACK,x,3.54,1.5,.53,.18,2.09);
            m.box(FRAME,x,.38,2,.77,.71,.96);
            m.box(GOLD,x,.798,2,.86,.129,.975);
            m.box(GOLD,0,3.53,1.5+s*1.5,3.232,.52,.52);
            m.box(FRAME,0,3.53,1.5+s*1.5,3.235,.196,.544);
            for (int n=-3;n<=3;n++) m.box(STEEL,n*.416,3.53,1.5+s*1.5,.101,.573,.609);
            BRIDGE.box(FRAME,s*1.72,3.408,0,.313,.414,.683);
            BRIDGE.box(GOLD,s*1.71,3.635,0,.338,.12,.697);
            BRIDGE.box(STEEL,0,3.353,s*.203,3.331,.195,.114);
        }
        m.box(BLACK,0,.122,3,3.13,.221,.951);
        m.box(NAVY,0,.544,3,3.09,.609,.836);
        for (int k=-5;k<=5;k++) m.box(STEEL,.255*k,.516,3.438,.148,.416,.062);
        m.box(FRAME,0,.907,3,3.114,.119,.87);
        BRIDGE.box(BLACK,0,3.48,0,3.198,.271,.32);
        HEAD.box(GOLD,0,3.39,0,.855,.783,.751);
        HEAD.box(FRAME,0,3.806,0,.744,.108,.618);
        HEAD.post(BLACK,0,0,2.66,3.08,.332);
        HEAD.post(STEEL,0,0,1.53,2.74,.184);
        BIT.post(FRAME,0,0,.46,1.92,.201);
        BIT.post(GOLD,0,0,.66,1.15,.307);
        BIT.post(BLACK,0,0,.55,.73,.331);
        for (int k=0;k<8;k++) {
            double angle=k*Math.PI/4;
            BIT.box(STEEL,.26*Math.cos(angle),.48,.26*Math.sin(angle),.131,.22,.134);
        }
        FRAMEWORK.finish(); BRIDGE.finish(); HEAD.finish(); BIT.finish();
    }

    static void render(float tick) {
        double t=tick*Math.PI/128;
        FRAMEWORK.draw();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0,0,1.5+.47*Math.sin(t));
            BRIDGE.draw();
            GlStateManager.translate(.92*Math.sin(t*2),0,0);
            HEAD.draw();
            GlStateManager.translate(0,.255*Math.cos(t*4),0);
            GlStateManager.rotate(tick*22.5F,0,1,0);
            BIT.draw();
        } finally {
            GlStateManager.popMatrix();
        }
    }
}
