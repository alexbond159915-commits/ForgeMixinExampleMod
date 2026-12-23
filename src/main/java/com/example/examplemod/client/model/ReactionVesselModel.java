package com.example.examplemod.client.model;

import com.example.examplemod.plant.Programs;
import com.example.examplemod.plant.TilePlant;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/** Interior of the sight vessel. Coordinates are relative to the centre of its controller. */
@SideOnly(Side.CLIENT)
public final class ReactionVesselModel {
    private static final double TURN=2*Math.PI;
    private static final int SEGMENTS=24;
    private ReactionVesselModel() {}

    public static void render(TilePlant te,float partial) {
        boolean moving=te.reacting();
        double tick=te.progress()+(moving?partial:0);
        double angle=tick*TURN/42;
        boolean texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blend=GL11.glIsEnabled(GL11.GL_BLEND);
        boolean writeDepth=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int sr=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dr=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sa=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),da=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        try {
            GlStateManager.disableTexture2D();
            GlStateManager.disableBlend();
            b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_COLOR);
            // Stainless shaft, two hubs and pitched blades on two levels.
            prism(b,0,1.55,0,.027,.449,.027,angle,0xC4CFD4);
            for (int j=0;j<2;j++) {
                double y=1.31+.32*j;
                prism(b,0,y,0,.066,.059,.066,angle,0x53646B);
                for (int k=0;k<3;k++) {
                    double a=angle+k*TURN/3+j*.67;
                    prism(b,.19*Math.cos(a),y,.19*Math.sin(a),.136,.045,.024,a,0xB4C7CC);
                    prism(b,.24*Math.cos(a),y+.041,.24*Math.sin(a),.085,.015,.045,a,0xDCE4E2);
                }
            }
            t.draw();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ONE,GL11.GL_ZERO);
            GlStateManager.depthMask(false);
            b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_COLOR);
            if (te.charged()) {
                Programs.Run run=te.recipe();
                double fraction=Math.min(1,tick/Math.max(1,te.duration()));
                int start="polyester".equals(run.key)?0x9CCFDA:"alkyd".equals(run.key)?0xEA9C4B:0xE2B168;
                int end="soap".equals(run.key)?0xE9E3BD:"esterify".equals(run.key)?0xDB8639:
                        "alkyd".equals(run.key)?0xAC5A22:0xC97D70;
                if ("styrene".equals(run.key)) { start=0x8AB6CD; end=0xDAEDE7; }
                if ("enamel".equals(run.key)) { start=0xDBAD54; end=0x9E3D22; }
                if ("terephthalate".equals(run.key)) { start=0x638FAA; end=0xE2DFCE; }
                if ("pet".equals(run.key)) { start=0x9CCADA; end=0xC2E8E3; }
                if ("glycol".equals(run.key)) { start=0xC9DAA0; end=0x80BFC3; }
                if ("ipa".equals(run.key)) { start=0xEAD398; end=0xA8BDE3; }
                if ("acetone".equals(run.key)) { start=0xA8BDE3; end=0xBCA8D3; }
                if ("acetic".equals(run.key)) { start=0xDCE7BE; end=0xE4DEB0; }
                if ("vinyl".equals(run.key)) { start=0xE4DEB0; end=0x91C4AC; }
                if ("triacetin".equals(run.key)) { start=0xE4DEB0; end=0xE4DBAF; }
                if ("hybrid".equals(run.key)) { start=0xACBDEB; end=0x819EA8; }
                liquid(b,tick,moving,blend(start,end,fraction));
            }
            glass(b);
            t.draw();
        } finally {
            GlStateManager.depthMask(writeDepth);
            GlStateManager.tryBlendFuncSeparate(sr,dr,sa,da);
            if (!blend) GlStateManager.disableBlend();
            if (texture) GlStateManager.enableTexture2D();
            GlStateManager.color(1F,1F,1F,1F);
        }
    }

    private static int blend(int a,int b,double f) {
        int rgb=0;
        for (int shift=0;shift<=16;shift+=8)
            rgb|=(int)(((a>>shift)&255)*(1-f)+((b>>shift)&255)*f)<<shift;
        return rgb;
    }

    private static void point(BufferBuilder b,double x,double y,double z,int rgb,int a) {
        b.pos(x,y,z).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,a).endVertex();
    }

    private static void prism(BufferBuilder b,double x,double y,double z,double w,double h,double d,double a,int rgb) {
        double cos=Math.cos(a),sin=Math.sin(a);
        for (int face=0;face<6;face++) {
            int tint=blend(rgb,0x152737,face==4?0:face==5?.45:.11+.07*face);
            for (int i=0;i<4;i++) {
                int corner=face<4?(face+((i==1 || i==2)?1:0))%4:i;
                double u=corner==0 || corner==3?-w:w,v=corner<2?-d:d;
                double dy=face==4 || (face<4 && i>1)?h:-h;
                point(b,x+u*cos-v*sin,y+dy,z+u*sin+v*cos,tint,255);
            }
        }
    }

    private static void liquid(BufferBuilder b,double tick,boolean moving,int rgb) {
        double speed=moving?1:0;
        for (int i=0;i<SEGMENTS;i++) {
            double a=TURN*i/SEGMENTS,c=TURN*(i+1)/SEGMENTS;
            double x=.375*Math.cos(a),z=.375*Math.sin(a),u=.375*Math.cos(c),v=.375*Math.sin(c);
            double y=1.61+speed*.018*Math.sin(a*3-tick*.22),h=1.61+speed*.018*Math.sin(c*3-tick*.22);
            int tint=blend(rgb,0xFFFFFF,.11+.09*Math.sin(3*a-tick*.22));
            point(b,x,1.115,z,rgb,120); point(b,u,1.115,v,rgb,120);
            point(b,u,h,v,tint,115); point(b,x,y,z,tint,115);
            double centre=1.61-speed*.09;
            point(b,x,y,z,tint,175); point(b,u,h,v,tint,175);
            point(b,u*.10,centre,v*.10,rgb,162); point(b,x*.10,centre,z*.10,rgb,162);
        }
        if (!moving) return;
        for (int i=0;i<14;i++) {
            double q=(tick/(28+i%5*4)+i*.38197)%1;
            double a=i*2.39+tick*.069,rad=.24+.072*Math.sin(i*17);
            double x=rad*Math.cos(a),z=rad*Math.sin(a),y=1.18+q*.42,d=.009+q*.009;
            point(b,x-d,y,z,0xFFFFFF,140); point(b,x,y+d,z,0xFFFFFF,225);
            point(b,x+d,y,z,0xFFFFFF,140); point(b,x,y-d,z,0xFFFFFF,115);
        }
    }

    private static void glass(BufferBuilder b) {
        for (int i=0;i<4;i++) {
            double a=i*TURN/4,c=Math.cos(a),s=Math.sin(a);
            for (int strip=0;strip<3;strip++) {
                double left=strip==0?-.395:strip==1?-.30:-.22;
                double width=strip==0?.79:strip==1?.047:.018;
                for (int k=0;k<4;k++) {
                    double u=left+((k==1 || k==2)?width:0)+(strip>0 && k>1?.15:0);
                    point(b,.398*c-u*s,k>1?1.88:1.12,.398*s+u*c,0xB2E7F5,strip==0?28:82);
                }
            }
        }
    }
}
