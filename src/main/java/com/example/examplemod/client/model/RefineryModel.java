package com.example.examplemod.client.model;

import com.example.examplemod.plant.Plant;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Moving equipment mounted on industrial frames. The renderer binds the mod's metal atlas. */
@SideOnly(Side.CLIENT)
public final class RefineryModel {
    private RefineryModel() {}

    public static void render(Plant kind,float tick) {
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_COLOR);
        if (kind==Plant.PUMPJACK) pumpjack(b,tick);
        else if (kind==Plant.COMPRESSOR) compressor(b,tick);
        else if (kind==Plant.DIESEL_GENSET) diesel(b,tick);
        else extruder(b,tick);
        t.draw();
    }

    private static void compressor(BufferBuilder b,float tick) {
        // Three slider cranks with a fixed rod length and 120-degree phase offsets.
        bar(b,-1.43,1.30,1.43,1.30,.085,-.36,.055,0);
        for (int i=-1;i<=1;i++) {
            double phase=tick*Math.PI/16+i*2*Math.PI/3;
            double offset=.112*Math.cos(phase),pinY=1.30+.112*Math.sin(phase);
            double slider=pinY+Math.sqrt(.32*.32-offset*offset);
            for (double dx:new double[]{-.17,.17})
                bar(b,i+dx,1.44,i+dx,1.87,.033,-.397,.047,0);
            bar(b,i-.206,1.86,i+.206,1.86,.10,-.394,.082,1);
            bar(b,i,1.30,i+offset,pinY,.09,-.40,.052,5);
            bar(b,i+offset,pinY,i,slider,.046,-.448,.04,2);
            bar(b,i-.142,slider,i+.142,slider,.096,-.413,.068,7);
            bar(b,i+offset,pinY-.032,i+offset,pinY+.032,.064,-.467,.037,0);
        }
    }

    private static void pumpjack(BufferBuilder b,float tick) {
        double phase=tick*Math.PI/32,cos=Math.cos(phase),sin=Math.sin(phase);
        double px=-1.48,py=1.56,hub=3.15;
        double qx=px+.32*cos,qy=py+.32*sin;
        // Solve for the rear clevis using two intersecting circles. The pitman stays rigid.
        double d=Math.hypot(qx,qy-hub);
        double angle=Math.atan2(qy-hub,qx)-Math.acos((d*d+1.5*1.5-1.6*1.6)/(3*d));
        double u=Math.cos(angle),v=Math.sin(angle);
        double rx=1.5*u,ry=hub+1.5*v,fx=-1.94*u,fy=hub-1.94*v;
        // Saddle, reduction gearbox, crankshaft and motor cooling ribs.
        bar(b,0,2.95,0,hub,.34,0,.62,0);
        bar(b,px,1,px,py,.68,0,.44,1);
        bar(b,px-.24,py,px+.24,py,.28,0,.54,3);
        bar(b,px,py-.125,px,py+.125,.18,0,.92,2);
        bar(b,-2.36,1.24,-1.82,1.24,.39,0,.56,1);
        for (int i=0;i<5;i++) bar(b,-2.32+.09*i,1.03,-2.32+.09*i,1.46,.036,0,.62,0);
        // I-section walking beam with paired crank webs, weights and connecting rods.
        bar(b,rx,ry,fx,fy,.22,0,.16,2);
        for (int side : new int[]{-1,1}) {
            double dx=side*.116*v,dy=-side*.116*u;
            bar(b,rx+dx,ry+dy,fx+dx,fy+dy,.044,0,.42,0);
            double z=side*.32;
            bar(b,px-.29*cos,py-.29*sin,qx,qy,.126,z,.112,0);
            double wx=px-.32*cos,wy=py-.32*sin;
            bar(b,wx-.19*sin,wy+.19*cos,wx+.19*sin,wy-.19*cos,.22,z,.18,5);
            bar(b,qx,qy,rx,ry,.086,side*.408,.072,2);
            bar(b,qx,qy-.064,qx,qy+.064,.134,side*.38,.18,7);
            bar(b,rx,ry-.08,rx,ry+.08,.16,side*.25,.44,0);
        }
        bar(b,0,hub-.103,0,hub+.103,.21,0,.84,7);
        // Stepped horsehead and wire bridle over the standing wellhead.
        for (int i=-2;i<=1;i++) {
            double y=i*.165,x=fx+(i==-2||i==1?.055:.115);
            bar(b,fx-.068,fy+y+.0825,x+.12,fy+y+.0825,.165,0,.49,i==-1?3:7);
        }
        double x=2.12;
        for (double z:new double[]{-.156,.156})
            bar(b,fx+.20,fy,x,fy-.62,.037,z,.036,3);
        bar(b,x-.106,fy-.62,x+.106,fy-.62,.092,0,.39,0);
        bar(b,x,1.12,x,fy-.62,.062,0,.062,2);
        bar(b,x,1,x,1.23,.32,0,.33,0);
        bar(b,x,1.23,x,1.32,.42,0,.42,7);
        bar(b,x,1.32,x,1.47,.16,0,.16,3);
    }

    private static void diesel(BufferBuilder b,float tick) {
        // Engine block with a bank of cylinders, exhaust manifold and stack.
        bar(b,.51,1.22,1.41,1.22,.39,0,.68,1);
        for (int i=0;i<4;i++) {
            double x=.63+i*.214;
            bar(b,x,1.41,x,1.72,.172,0,.50,0);
            bar(b,x,1.50,x,1.60,.19,0,.54,2);
            bar(b,x,1.72,x,1.78,.19,0,.52,5);
            bar(b,x,1.40,x,1.62,.075,-.30,.07,6);
        }
        bar(b,.56,1.40,1.39,1.40,.112,-.335,.106,3);
        bar(b,1.39,1.36,1.39,1.94,.118,-.335,.118,3);
        bar(b,1.39,1.88,1.39,1.96,.167,-.335,.164,0);
        // Recessed radiator and belt-driven fan on the opposite skid.
        bar(b,-1,1,-1,1.93,.89,.075,.62,0);
        bar(b,-1,1.08,-1,1.85,.78,-.254,.038,3);
        for (int i=0;i<6;i++) {
            double a=tick*Math.PI/8+i*Math.PI/3;
            bar(b,-1,1.46,-1+.32*Math.cos(a),1.46+.32*Math.sin(a),.092,-.325,.05,2);
        }
        bar(b,-1,1.38,-1,1.54,.16,-.35,.105,7);
        for (int i=-1;i<=1;i++) bar(b,-1.43,1.46+.21*i,-.57,1.46+.21*i,.025,-.43,.04,0);
    }

    private static void extruder(BufferBuilder b,float tick) {
        // Feed hopper above the throat. The other end has heater bands and a pair of nip rollers.
        bar(b,-1.4,1.25,-.5,1.25,.42,0,.52,1);
        for (int i=0;i<4;i++) {
            double size=.30+i*.16;
            bar(b,-1,1.46+i*.12,-1,1.58+i*.12,size,0,size,i==3?7:2);
        }
        bar(b,-1,1.94,-1,1.958,.64,0,.64,3);
        bar(b,.50,1.43,1.18,1.43,.36,0,.46,0);
        for (int i=0;i<3;i++) {
            double x=.59+.177*i;
            bar(b,x,1.19,x,1.67,.094,0,.54,6);
        }
        bar(b,1.03,1.43,1.46,1.43,.038,0,.42,1);
        for (int side:new int[]{-1,1}) {
            double y=1.43+side*.185,a=side*tick*Math.PI/16;
            for (int i=0;i<12;i++) {
                double start=a+i*Math.PI/6,end=start+Math.PI/6;
                bar(b,1.29+.14*Math.cos(start),y+.14*Math.sin(start),1.29+.14*Math.cos(end),
                        y+.14*Math.sin(end),.038,0,.6,i==0?7:2);
            }
            bar(b,1.29,y-.121,1.29,y+.121,.24,0,.58,0);
            bar(b,1.29,y,1.29+.131*Math.cos(a),y+.131*Math.sin(a),.04,0,.62,7);
        }
        for (double z:new double[]{-.36,.36}) bar(b,1.29,1,1.29,1.75,.081,z,.07,0);
    }

    private static void bar(BufferBuilder b,double x,double y,double x2,double y2,
                            double width,double z,double depth,int tile) {
        double scale=width*.5/Math.hypot(x2-x,y2-y),dx=(y-y2)*scale,dy=(x2-x)*scale;
        double low=z-depth*.5,high=z+depth*.5;
        double[] a={x+dx,x2+dx,x2-dx,x-dx},c={y+dy,y2+dy,y2-dy,y-dy};
        for (int i=0;i<4;i++) vertex(b,a[i],c[i],low,tile,i,.92F);
        for (int i=3;i>=0;i--) vertex(b,a[i],c[i],high,tile,i,.84F);
        for (int i=0;i<4;i++) {
            int j=(i+1)&3;
            float light=(float)(.76+.22*(a[j]-a[i])/Math.hypot(a[j]-a[i],c[j]-c[i]));
            vertex(b,a[i],c[i],low,tile,0,light);
            vertex(b,a[i],c[i],high,tile,1,light);
            vertex(b,a[j],c[j],high,tile,2,light);
            vertex(b,a[j],c[j],low,tile,3,light);
        }
    }

    private static void vertex(BufferBuilder b,double x,double y,double z,int tile,int i,float light) {
        double u=(tile%4+((i==1||i==2)?.94:.06))*.25;
        double v=(tile/4+(i>=2?.94:.06))*.25;
        b.pos(x,y,z).tex(u,v).color(light,light,light,1F).endVertex();
    }
}
