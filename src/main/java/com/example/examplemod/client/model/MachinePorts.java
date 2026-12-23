package com.example.examplemod.client.model;

import com.example.examplemod.plant.MachineLayout;
import com.example.examplemod.plant.Plant;
import com.example.examplemod.plant.Programs;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.EnumMap;

import static com.example.examplemod.client.model.IndustrialMesh.*;
import static com.example.examplemod.plant.Plant.*;
import static net.minecraft.util.EnumFacing.*;

/** Shared panel key and world markings. Directions are relative to a north-facing controller. */
@SideOnly(Side.CLIENT)
public final class MachinePorts {
    private static final EnumMap<Plant,MachinePorts> CACHE=new EnumMap<>(Plant.class);
    private static final int IN=0x39F9FF, SECOND=0x5898FF, OUT=0xFF9235, AIR=0xD993FF;
    private static final int FE=0xFFF046, ITEM=0xCAFFBF;
    private static IndustrialMesh engine;
    private final IndustrialMesh panel=new IndustrialMesh(), air=new IndustrialMesh();
    public final boolean feed, alternate, second, water, bottom, residue, itemsIn, itemsOut;

    public static MachinePorts of(Plant kind) {
        return CACHE.computeIfAbsent(kind,MachinePorts::new);
    }

    private MachinePorts(Plant p) {
        boolean a=p==LAB_BENCH,b=false,primary=false,secondary=false,in=p==LAB_BENCH || p==RESEARCH_LAB || p==QUARRY,out=p==QUARRY;
        for (Programs.Run r:Programs.list(p)) {
            a|=r.feed!=null;
            b|=r.cofeed!=null;
            primary|=r.output!=null;
            secondary|=r.secondary!=null;
            in|=!r.first.isEmpty() || !r.second.isEmpty();
            out|=!r.result.isEmpty() || !r.byproduct.isEmpty();
        }
        feed=a;
        second=b && p.dualFeed();
        alternate=feed && !p.dualFeed() && p!=POLYCONDENSER && free(p,1,0,0);
        water=p==CHEMICAL_MIXER || p==HEAT_EXCHANGER;
        // The controller can also empty A through the bottom or B through the side.
        bottom=primary || feed;
        residue=secondary || second;
        itemsIn=in;
        itemsOut=out;
        if (feed) new Face(panel,SOUTH).socket(IN,true,'A');
        if (alternate) new Face(panel,WEST).socket(IN,true,'A');
        if (second) new Face(panel,WEST).socket(SECOND,true,'B');
        if (water) new Face(panel,UP).socket(IN,true,'W');
        if (bottom) new Face(panel,DOWN).socket(OUT,false,'1');
        if (residue) new Face(panel,EAST).socket(OUT,false,'2');
        if (p==PUMPJACK) new Face(panel,SOUTH).socket(OUT,false,'1');

        Face front=new Face(panel,NORTH);
        double height=p==ASSEMBLY_LINE?-.271:.365;
        if (p==ASSEMBLY_LINE) panel.box(FRAME,0,.229,-.448,.957,.233,.114);
        if (!p.passive()) front.badge(-.29,height,true,!p.generator() && !p.relay(),p.generator() || p.relay() || p==BATTERY_RACK);
        if (p.relay()) new Face(panel,SOUTH).badge(0,.35,true,true,false);
        if (in || out) front.badge(.29,height,false,in,out);
        if (bottom) {
            front.rect(0,-.394,.173,.198,.507,BLACK);
            front.arrow(0,-.394,-1,.517,OUT);
        }

        for (MachineLayout.Cell c:p.layout.cells) if (c.symbol=='D') {
            for (EnumFacing face:EnumFacing.VALUES) {
                BlockPos adjacent=new BlockPos(-c.x,c.y,c.z).offset(face);
                if (free(p,-adjacent.getX(),adjacent.getY(),adjacent.getZ()))
                    new Face(air,face,-c.x,c.y+.5,c.z).socket(AIR,true,'D');
            }
        }
        panel.finish();
        air.finish();
    }

    private static boolean free(Plant p,int x,int y,int z) {
        for (MachineLayout.Cell c:p.layout.cells)
            if (c.x==x && c.y==y && c.z==z) return false;
        return true;
    }

    public void draw(boolean formed) {
        panel.draw();
        if (formed) air.draw();
    }

    /** Steam engine uses the south-facing coordinate system of its OBJ renderer. */
    public static void steamEngine() {
        if (engine==null) {
            engine=new IndustrialMesh();
            new Face(engine,NORTH,0,1.5,-2).rim(IN,true);
            new Face(engine,NORTH,0,.5,-2).rim(OUT,false);
            Face cable=new Face(engine,NORTH,-1,1.5,-2);
            cable.rim(FE,false);
            cable.badge(0,.34,true,false,true);
            engine.finish();
        }
        engine.draw();
    }

    private static final class Face {
        final IndustrialMesh mesh;
        final EnumFacing face;
        final double x,y,z;
        Face(IndustrialMesh mesh,EnumFacing face) { this(mesh,face,0,.5,0); }
        Face(IndustrialMesh mesh,EnumFacing face,double x,double y,double z) {
            this.mesh=mesh;
            this.face=face;
            this.x=x;
            this.y=y;
            this.z=z;
        }

        void point(double u,double v,double depth,int color,int i) {
            mesh.decal(face,x,y,z,u,v,depth,color,i);
        }

        void rect(double u,double v,double w,double h,double depth,int color) {
            point(u-w/2,v+h/2,depth,color,0); point(u+w/2,v+h/2,depth,color,1);
            point(u+w/2,v-h/2,depth,color,2); point(u-w/2,v-h/2,depth,color,3);
        }

        void ring(double inner,double outer,double depth,int paint) {
            for (int i=0;i<16;i++) {
                double a=i*Math.PI/8,b=a+Math.PI/8;
                point(inner*Math.cos(a),inner*Math.sin(a),depth,paint,0);
                point(outer*Math.cos(a),outer*Math.sin(a),depth,paint,1);
                point(outer*Math.cos(b),outer*Math.sin(b),depth,paint,2);
                point(inner*Math.cos(b),inner*Math.sin(b),depth,paint,3);
            }
        }

        void arrow(double u,double v,int sign,double depth,int color) {
            rect(u,v-.031*sign,.048,.084,depth,color);
            point(u-.074,v-.002*sign,depth,color,0);
            point(u-.011,v+.078*sign,depth,color,1);
            point(u+.011,v+.078*sign,depth,color,2);
            point(u+.074,v-.002*sign,depth,color,3);
        }

        void rim(int paint,boolean inlet) {
            ring(.198,.316,.506,BLACK);
            ring(.226,.289,.51,paint);
            for (int s:new int[]{-1,1}) {
                rect(0,s*.381,.185,.199,.513,BLACK);
                arrow(0,s*.381,inlet?-s:s,.516,paint);
            }
        }

        void socket(int paint,boolean inlet,char mark) {
            switch (face) {
                case UP: case DOWN:
                    double level=y+(face==UP?.493:-.493);
                    mesh.post(FRAME,x,z,level-.011,level+.011,.319); break;
                case EAST: case WEST:
                    double side=x+(face==EAST?.493:-.493);
                    mesh.shaft(FRAME,side-.011,side+.011,y,z,.319); break;
                default:
                    double end=z+(face==SOUTH?.493:-.493);
                    mesh.drum(FRAME,x,y,end-.011,end+.011,.319); break;
            }
            ring(.001,.205,.507,BLACK);
            ring(.152,.187,.509,STEEL);
            rim(paint,inlet);
            rect(.374,0,.185,.229,.511,BLACK);
            glyph(mark,.374,0,paint);
        }

        void badge(double u,double v,boolean power,boolean input,boolean output) {
            rect(u,v,.362,.206,.509,BLACK);
            if (power) {
                point(u+.009,v+.084,.515,FE,0); point(u+.053,v+.084,.515,FE,1);
                point(u-.006,v-.012,.515,FE,2); point(u-.063,v-.012,.515,FE,3);
                point(u+.006,v+.012,.515,FE,0); point(u+.063,v+.012,.515,FE,1);
                point(u-.036,v-.084,.515,FE,2); point(u-.045,v-.084,.515,FE,3);
            } else {
                rect(u,v,.111,.111,.515,ITEM);
                rect(u,v+.032,.031,.048,.517,FRAME);
            }
            if (input) arrow(u-.101,v,-1,.515,IN);
            if (output) arrow(u+.101,v,1,.515,OUT);
        }

        // 3 x 5 stencil. Always upright on the outside of the port.
        void glyph(char ch,double u,double v,int paint) {
            String bits;
            switch (ch) {
                case 'A': bits="010101111101101"; break;
                case 'B': bits="110101110101110"; break;
                case 'D': bits="110101101101110"; break;
                case 'W': bits="101101101111010"; break;
                case '1': bits="010110010010111"; break;
                case '2': bits="110001010100111"; break;
                default: throw new IllegalArgumentException("Invalid socket "+ch);
            }
            for (int i=0;i<bits.length();i++) if (bits.charAt(i)=='1')
                rect(u+(i%3-1)*.034,v+(2-i/3)*.033,.034,.033,.518,paint);
        }
    }
}
