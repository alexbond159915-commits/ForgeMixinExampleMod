package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.model.SteamEngineModel;
import com.example.examplemod.client.model.RefineryModel;
import com.example.examplemod.client.model.AssemblyLineModel;
import com.example.examplemod.client.model.ReactionVesselModel;
import com.example.examplemod.plant.AssemblyStructure;
import com.example.examplemod.plant.Plant;
import com.example.examplemod.plant.TilePlant;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class PlantRenderer extends TileEntitySpecialRenderer<TilePlant> {
    private static final ResourceLocation ATLAS=new ResourceLocation(ExampleMod.MODID,"textures/plant/running.png");
    private static final ResourceLocation MODEL=new ResourceLocation(ExampleMod.MODID,"models/machines/plant.obj");
    private static final ResourceLocation METAL=new ResourceLocation(ExampleMod.MODID,"textures/blocks/steam_engine_materials.png");
    private Map<String,List<float[]>> mesh;

    private static int row(Plant p) {
        switch (p) {
            case JAW_CRUSHER: return 0;
            case BALL_MILL: return 1;
            case VIBRATING_SCREEN: return 2;
            case FLOTATION_CELL: return 3;
            case HIGH_SPEED_CENTRIFUGE:
            case COMPRESSOR:
            case CENTRIFUGE: return 4;
            case ORGANIC_SYNTHESIZER:
            case AROMATIC_REACTOR:
            case STIRRED_REACTOR:
            case POLYMER_REACTOR:
            case CHEMICAL_MIXER: return 5;
            case CRYSTALLIZER: return 6;
            case MEMBRANE_UNIT:
            case ELECTROLYZER: return 7;
            case RADIATOR: return 8;
            case COOLING_TOWER: return 9;
            case PM_TURBINE:
            case STEAM_TURBINE: return 10;
            case DIESEL_GENSET:
            case ALTERNATOR: return 11;
            case PRECISION_FAB:
            case CHIP_FAB: return 12;
            case CATALYTIC_REFORMER:
            case OIL_COLUMN:
            case HYDROLYSIS_REACTOR:
            case POLYCONDENSER:
            case FLOW_REACTOR:
            case CHEMICAL_REACTOR: return 13;
            case WASHER: return 14;
            case INDUSTRIAL_EXTRUDER:
            case LAMINATOR:
            case SUPERHEATER: return 15;
            default: return -1;
        }
    }

    @Override public void render(TilePlant te,double x,double y,double z,float partial,int stage,float alpha) {
        if (te==null || te.getWorld()==null) return;
        Plant p=te.kind();
        int row=te.active()?row(p):-1;
        AssemblyStructure line=te.assemblyStructure();
        boolean column=p.stages>0 && te.formed();
        boolean pulse=p==Plant.MAGNETIZER && te.active();
        boolean vessel=p.windowed() && te.formed();
        boolean drive=p!=Plant.ASSEMBLY_LINE && p.mechanicalDrive() && te.formed();
        if (!drive && row<0 && !pulse && !column && !vessel && line==AssemblyStructure.NONE) return;
        EnumFacing front=te.facing();
        boolean lit=GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull=GL11.glIsEnabled(GL11.GL_CULL_FACE);
        float oldX=OpenGlHelper.lastBrightnessX,oldY=OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x+.5,y,z+.5);
            switch (front) {
                case SOUTH: GlStateManager.rotate(180,0,1,0); break;
                case EAST: GlStateManager.rotate(-90,0,1,0); break;
                case WEST: GlStateManager.rotate(90,0,1,0); break;
                default: break;
            }
            BlockPos air=te.getPos().offset(front);
            if (te.getWorld().isBlockLoaded(air)) {
                int light=te.getWorld().getCombinedLight(air,0);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,light&65535,light>>>16);
            }
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.color(1,1,1,1);
            long ticks=te.getWorld().getTotalWorldTime();
            if (vessel) ReactionVesselModel.render(te,partial);
            if (pulse || (p.organicReactor() && te.active())) pulseMeter(ticks,partial);
            if (row>=0) {
                GlStateManager.pushMatrix();
                try {
                    if (p==Plant.HIGH_SPEED_CENTRIFUGE || p==Plant.PM_TURBINE || p.dualFeed() || p==Plant.POLYCONDENSER
                            || p==Plant.MEMBRANE_UNIT || p==Plant.PRECISION_FAB || p==Plant.LAMINATOR) {
                        GlStateManager.translate(0,.125,0);
                        GlStateManager.scale(.75F,.75F,1F);
                    }
                    face(row,(int)((ticks/(p==Plant.HIGH_SPEED_CENTRIFUGE?1:2))&7));
                } finally {
                    GlStateManager.popMatrix();
                }
            }
            if (drive) {
                bindTexture(METAL);
                RefineryModel.render(p,te.drivePosition(partial));
            } else if (line!=AssemblyStructure.NONE) {
                boolean compact=line==AssemblyStructure.COMPACT;
                GlStateManager.translate(compact?.5:0,0,.5);
                GlStateManager.rotate(180,0,1,0);
                if (compact) GlStateManager.scale(2F/3F,1F,1F);
                AssemblyLineModel.render(te.drivePosition(partial));
            } else if (column) {
                bindTexture(METAL);
                GlStateManager.translate(.5,0,-.5);
                GlStateManager.rotate(180,0,1,0);
                for (int i=0;i<p.stages;i++) {
                    part("Column");
                    GlStateManager.translate(0,1,0);
                }
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,oldX,oldY);
            if (lit) GlStateManager.enableLighting();
            if (cull) GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private void pulseMeter(long ticks,float partial) {
        bindTexture(METAL);
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_COLOR);
        int lit=1+(int)(((ticks%20)+partial)*6/20);
        for (int i=0;i<Math.min(6,lit);i++) {
            double x=(3.45+1.55*i)/16D-.5;
            double v0=.31,v1=.43,u0=.81,u1=.93;
            b.pos(x,.034,-.505).tex(u0,v1).color(1F,1F,1F,1F).endVertex();
            b.pos(x,.089,-.505).tex(u0,v0).color(1F,1F,1F,1F).endVertex();
            b.pos(x+.07,.089,-.505).tex(u1,v0).color(1F,1F,1F,1F).endVertex();
            b.pos(x+.07,.034,-.505).tex(u1,v1).color(1F,1F,1F,1F).endVertex();
        }
        t.draw();
    }

    private void face(int row,int frame) {
        bindTexture(ATLAS);
        double u=frame/8D,v=row/16D;
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_QUADS,DefaultVertexFormats.POSITION_TEX_COLOR);
        vertex(b,.5,1,u,v); vertex(b,.5,0,u,v+.0625);
        vertex(b,-.5,0,u+.125,v+.0625); vertex(b,-.5,1,u+.125,v);
        t.draw();
    }

    private static void vertex(BufferBuilder b,double x,double y,double u,double v) {
        b.pos(x,y,-.502).tex(u,v).color(.84F,.84F,.84F,1F).endVertex();
    }

    private void part(String name) {
        if (mesh==null) {
            try { mesh=SteamEngineModel.parseModel(MODEL); }
            catch (IOException e) { throw new IllegalStateException("Cannot load "+MODEL,e); }
        }
        Tessellator t=Tessellator.getInstance();
        BufferBuilder b=t.getBuffer();
        b.begin(GL11.GL_TRIANGLES,DefaultVertexFormats.POSITION_TEX_COLOR);
        for (float[] v:mesh.get(name)) {
            float l=.76F+.16F*v[6]+.09F*v[7];
            b.pos(v[0],v[1],v[2]).tex(v[3],v[4]).color(l,l,l,1F).endVertex();
        }
        t.draw();
    }
}
