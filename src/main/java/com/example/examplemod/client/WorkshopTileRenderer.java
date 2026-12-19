package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.block.BlockWorkshop;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import com.example.examplemod.workshop.Machine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** The casing remains a regular baked block. Only moving parts are drawn here. */
@SideOnly(Side.CLIENT)
public final class WorkshopTileRenderer extends TileEntitySpecialRenderer<TileEntityWorkshop> {
    private static final ResourceLocation FITTINGS = new ResourceLocation(
            ExampleMod.MODID, "textures/blocks/machine_fittings.png");
    private static final ResourceLocation PANELS = new ResourceLocation(
            ExampleMod.MODID, "textures/machines/workshop.png");

    @Override public void render(TileEntityWorkshop tile, double x, double y, double z,
                                 float partialTicks, int destroyStage, float alpha) {
        if (tile == null || tile.getWorld() == null) return;
        boolean crank = tile.kind() == Machine.DYNAMO;
        if (!crank && tile.panel() == 0) return;
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (!(state.getBlock() instanceof BlockWorkshop)) return;
        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        float oldBlock = OpenGlHelper.lastBrightnessX;
        float oldSky = OpenGlHelper.lastBrightnessY;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x + 0.5D, y + 0.5D, z + 0.5D);
            switch (state.getValue(BlockWorkshop.FACING)) {
                case EAST: GlStateManager.rotate(-90F, 0F, 1F, 0F); break;
                case WEST: GlStateManager.rotate(90F, 0F, 1F, 0F); break;
                case SOUTH: GlStateManager.rotate(180F, 0F, 1F, 0F); break;
                default: break;
            }
            if (crank) GlStateManager.rotate(tile.crankAngle(partialTicks), 0F, 0F, 1F);
            GlStateManager.scale(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.translate(-8F, -8F, -8F);
            // The opaque casing itself may have zero light. Match the air at the face.
            BlockPos front = tile.getPos().offset(state.getValue(BlockWorkshop.FACING));
            if (tile.getWorld().isBlockLoaded(front)) {
                int packed = tile.getWorld().getCombinedLight(front, 0);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                        packed & 65535, (packed >>> 16) & 65535);
            }
            GlStateManager.disableLighting();
            GlStateManager.color(1F, 1F, 1F, 1F);
            bindTexture(crank ? FITTINGS : PANELS);
            Tessellator tess = Tessellator.getInstance();
            BufferBuilder b = tess.getBuffer();
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            if (crank) {
                // Model pixels relative to the original north face. Axis (8,8).
                box(b, 7, 7, 2, 14, 9, 3, 0, 6, 7, 8);
                box(b, 12, 7, 0.1F, 14, 9, 2, 10, 0, 12, 2);
            } else {
                panel(b, tile);
            }
            tess.draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldBlock, oldSky);
            if (lit) GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }

    private static void panel(BufferBuilder b, TileEntityWorkshop tile) {
        // Eight 32px frames per row. The bank uses charge levels instead of time.
        int row;
        switch (tile.kind()) {
            case BOILER: row = 0; break;
            case MILL: row = 1; break;
            case DRAWER: row = 2; break;
            case ASSEMBLER: row = 3; break;
            case PUMP: row = 4; break;
            case BANK: row = 5; break;
            case CONDENSER: row = 6; break;
            default: return;
        }
        int frame = tile.kind() == Machine.BANK ? tile.panel() - 1
                : (int)(tile.getWorld().getTotalWorldTime() / 2L & 7L);
        // North faces run from +X to -X. UVs here use a 0..16 grid.
        face(b, 16,16,-0.025F, -16,0,0, 0,-16,0,
                frame*2, row*2, frame*2+2, row*2+2, 0.84F);
    }

    private static void box(BufferBuilder b, float x, float y, float z, float X, float Y, float Z,
                            int u, int v, int U, int V) {
        float w = X-x, h = Y-y, d = Z-z;
        face(b, X,Y,z, -w,0,0, 0,-h,0, u,v,U,V, 0.94F);
        face(b, x,Y,Z,  w,0,0, 0,-h,0, u,v,U,V, 0.82F);
        face(b, x,Y,z,  0,0,d, 0,-h,0, u,v,U,V, 0.74F);
        face(b, X,Y,Z,  0,0,-d,0,-h,0, u,v,U,V, 0.74F);
        face(b, x,Y,z,  w,0,0, 0,0,d,  u,v,U,V, 1F);
        face(b, x,y,Z,  w,0,0, 0,0,-d, u,v,U,V, 0.6F);
    }

    // Top-left, then down and across. Winding faces outwards even with culling on.
    private static void face(BufferBuilder b, float x, float y, float z,
                             float rx, float ry, float rz, float dx, float dy, float dz,
                             int u, int v, int U, int V, float light) {
        vertex(b, x, y, z, u, v, light);
        vertex(b, x+dx, y+dy, z+dz, u, V, light);
        vertex(b, x+dx+rx, y+dy+ry, z+dz+rz, U, V, light);
        vertex(b, x+rx, y+ry, z+rz, U, v, light);
    }

    private static void vertex(BufferBuilder b, float x, float y, float z, int u, int v, float l) {
        b.pos(x,y,z).tex(u/16D,v/16D).color(l,l,l,1F).endVertex();
    }
}
