package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Mesh origin is at the centre of the foundation. The operator looks towards -Z. */
@SideOnly(Side.CLIENT)
public final class AssemblyLineModel {
    private static final ResourceLocation MODEL=new ResourceLocation(ExampleMod.MODID,"models/machines/assembly_line.obj");
    private static final ResourceLocation METAL=new ResourceLocation(ExampleMod.MODID,"textures/blocks/steam_engine_materials.png");
    private static final double UPPER=.55, FOREARM=.62;
    private static Map<String,List<float[]>> mesh;

    private AssemblyLineModel() {}

    public static void render(float drive) {
        if (mesh==null) {
            try { mesh=SteamEngineModel.parseModel(MODEL); }
            catch (IOException e) { throw new IllegalStateException("Cannot load "+MODEL,e); }
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(METAL);
        double turn=drive/64D;
        double phase=turn-Math.floor(turn);
        part("Bed");
        // Meshing 16- and 10-tooth gears. The small wheel starts half a tooth out.
        rotatePart("Drive",-1.097,.309,.934,turn*1800,false);
        rotatePart("Pinion",-.781,.309,.934,18-turn*2880,false);
        double station=Math.floor(turn)+ease(phase,.035,.32);
        rotatePart("Carousel",0,.831,.13,station*90,true);
        arm(-1,phase,turn);
        arm(1,phase-.045,turn);
    }

    private static double ease(double t, double start, double end) {
        double f=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return f*f*(3-2*f);
    }

    private static void arm(int side, double phase, double turn) {
        // Move into position, then lower the bit onto the stationary fixture.
        double reach=ease(phase,.23,.55)-ease(phase,.772,.95);
        double press=ease(phase,.479,.601)-ease(phase,.704,.805);
        double dx=.565+.149*reach, dz=-.071+.516*reach;
        double dy=.455-.135*reach-.1205*press;
        // Solve in the vertical plane through the wrist. The elbow stays above the table.
        double span=Math.hypot(dx,dz), length=Math.hypot(span,dy);
        double cosine=(UPPER*UPPER+length*length-FOREARM*FOREARM)/(2*UPPER*length);
        double shoulder=Math.atan2(dy,span)+Math.acos(Math.max(-1,Math.min(1,cosine)));
        double x=UPPER*Math.cos(shoulder), y=UPPER*Math.sin(shoulder);
        double elbow=Math.atan2(dy-y,span-x);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(side*1.155,1.105,-.315);
            GlStateManager.rotate((float)Math.toDegrees(Math.atan2(-dz,-side*dx)),0,1,0);
            part("Shoulder");
            rotatePart("Upper",0,0,0,Math.toDegrees(shoulder),false);
            rotatePart("Forearm",x,y,0,Math.toDegrees(elbow),false);
            GlStateManager.translate(span,dy,0);
            part("Head");
            rotatePart("Spindle",0,0,0,side*turn*3240,true);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static void rotatePart(String name, double x, double y, double z, double angle, boolean vertical) {
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x,y,z);
            GlStateManager.rotate((float)(angle%360),0,vertical?1:0,vertical?0:1);
            part(name);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static void part(String name) {
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_TRIANGLES,DefaultVertexFormats.POSITION_TEX_COLOR);
        for (float[] v:mesh.get(name)) {
            float light=.82F+.14F*v[6]+.085F*v[7]-.045F*v[5];
            b.pos(v[0],v[1],v[2]).tex(v[3],v[4]).color(light,light,light,1F).endVertex();
        }
        t.draw();
    }
}
