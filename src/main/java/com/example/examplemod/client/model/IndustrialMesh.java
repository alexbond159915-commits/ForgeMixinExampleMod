package com.example.examplemod.client.model;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import java.util.Arrays;

/** Controller-space quads on the mod's 4 x 4 metal atlas. Built once per design. */
@SideOnly(Side.CLIENT)
final class IndustrialMesh {
    static final int FRAME=0, OLIVE=1, STEEL=2, BLACK=3, RED=5, COPPER=6, GOLD=7;
    // Painted sheet metal uses a tint on the brushed centre of the stainless tile.
    static final int TEAL=0x519199, ICE=0x82C4E4, NAVY=0x536F88, CREAM=0xFFE9B3;
    private static final int STRIDE=8;
    private float[] data=new float[2048];
    private int size;

    IndustrialMesh finish() {
        data=Arrays.copyOf(data,size);
        return this;
    }

    void draw() {
        if (size==0) return;
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i=0;i<size;i+=STRIDE)
            b.pos(data[i],data[i+1],data[i+2]).tex(data[i+3],data[i+4])
                    .color(data[i+5],data[i+6],data[i+7],1F).endVertex();
        t.draw();
    }

    private void vertex(double x,double y,double z,int paint,double brightness,int corner) {
        if (size==data.length) data=Arrays.copyOf(data,size*2);
        int tile=paint>15?STEEL:paint;
        int rgb=paint>15?paint:0xFFFFFF;
        double inset=paint>15?.22:.06;
        data[size++]=(float)x;
        data[size++]=(float)y;
        data[size++]=(float)z;
        data[size++]=(float)((tile%4+(corner==1||corner==2?1-inset:inset))*.25);
        data[size++]=(float)((tile/4+(corner>=2?1-inset:inset))*.25);
        data[size++]=(float)((rgb>>16&255)*brightness/255);
        data[size++]=(float)((rgb>>8&255)*brightness/255);
        data[size++]=(float)((rgb&255)*brightness/255);
    }

    // A flat decal with no internal faces. Local U goes right as seen from outside.
    void decal(EnumFacing face,double x,double y,double z,
               double u,double v,double depth,int paint,int corner) {
        switch (face) {
            case NORTH: vertex(x-u,y+v,z-depth,paint,1,corner); break;
            case SOUTH: vertex(x+u,y+v,z+depth,paint,1,corner); break;
            case EAST: vertex(x+depth,y+v,z-u,paint,1,corner); break;
            case WEST: vertex(x-depth,y+v,z+u,paint,1,corner); break;
            case UP: vertex(x+u,y+depth,z-v,paint,1,corner); break;
            case DOWN: vertex(x+u,y-depth,z+v,paint,1,corner); break;
        }
    }

    // Centre and full dimensions. Also supports thin sheet metal plaques.
    void box(int paint,double x,double y,double z,double w,double h,double d) {
        double l=x-w/2,r=x+w/2,f=z-d/2,b=z+d/2,lo=y-h/2,hi=y+h/2;
        for (int sign=-1;sign<=1;sign+=2) {
            double xx=sign<0?l:r, yy=sign<0?lo:hi, zz=sign<0?f:b;
            double light=sign<0?.90:.77;
            vertex(l,hi,zz,paint,light,0); vertex(r,hi,zz,paint,light,1);
            vertex(r,lo,zz,paint,light,2); vertex(l,lo,zz,paint,light,3);
            light=sign<0?.72:.82;
            vertex(xx,hi,f,paint,light,0); vertex(xx,hi,b,paint,light,1);
            vertex(xx,lo,b,paint,light,2); vertex(xx,lo,f,paint,light,3);
            light=sign<0?.54:1;
            vertex(l,yy,b,paint,light,0); vertex(r,yy,b,paint,light,1);
            vertex(r,yy,f,paint,light,2); vertex(l,yy,f,paint,light,3);
        }
    }

    void post(int paint,double x,double z,double bottom,double top,double radius) {
        taper(paint,x,z,bottom,top,radius,radius);
    }

    void taper(int paint,double x,double z,double bottom,double top,double r1,double r2) {
        turn(paint,1,x,bottom,z,top-bottom,r1,r2);
    }

    void shaft(int paint,double left,double right,double y,double z,double radius) {
        turn(paint,0,left,y,z,right-left,radius,radius);
    }

    void drum(int paint,double x,double y,double front,double rear,double radius) {
        turn(paint,2,x,y,front,rear-front,radius,radius);
    }

    // Turn the same profile around X, Y or Z. Facets get angular shading even
    // with Minecraft's item lighting disabled. Caps use a fan of paired triangles.
    private void turn(int paint,int axis,double x,double y,double z,double length,double r1,double r2) {
        int n=Math.max(r1,r2)>.245?16:8;
        double step=2*Math.PI/n;
        for (int i=0;i<n;i++) {
            double a=step*i,b=a+step;
            double light=.76+.13*Math.cos(a+step/2)+(axis==1?-.10:.17)*Math.sin(a+step/2);
            radial(axis,x,y,z,0,r1,a,paint,light,0);
            radial(axis,x,y,z,0,r1,b,paint,light,1);
            radial(axis,x,y,z,length,r2,b,paint,light,2);
            radial(axis,x,y,z,length,r2,a,paint,light,3);
            if ((i&1)!=0) continue;
            for (int end=0;end<2;end++) {
                double d=end*length,r=end==0?r1:r2;
                light=axis==1?(end==0?.58:1):(end==0?.88:.77);
                radial(axis,x,y,z,d,0,a,paint,light,0);
                for (int j=0;j<3;j++) radial(axis,x,y,z,d,r,a+step*j,paint,light,j+1);
            }
        }
    }

    private void radial(int axis,double x,double y,double z,double d,double r,double angle,
                        int paint,double light,int corner) {
        double u=r*Math.cos(angle),v=r*Math.sin(angle);
        vertex(x+(axis==0?d:u),y+(axis==1?d:v),z+(axis==2?d:axis==0?u:v),paint,light,corner);
    }

    void brace(int paint,double x1,double y1,double x2,double y2,double z,double width,double depth) {
        double s=width*.5/Math.hypot(x2-x1,y2-y1),a=(y1-y2)*s,b=(x2-x1)*s;
        double[] x={x1+a,x2+a,x2-a,x1-a},y={y1+b,y2+b,y2-b,y1-b};
        double f=z-depth*.5,r=z+depth*.5;
        for (int i=0;i<4;i++) {
            vertex(x[i],y[i],f,paint,.92,i);
        }
        for (int i=0;i<4;i++) vertex(x[i],y[i],r,paint,.77,i);
        for (int i=0;i<4;i++) {
            int j=(i+1)&3;
            vertex(x[i],y[i],f,paint,.72,0); vertex(x[j],y[j],f,paint,.72,1);
            vertex(x[j],y[j],r,paint,.72,2); vertex(x[i],y[i],r,paint,.72,3);
        }
    }
}
