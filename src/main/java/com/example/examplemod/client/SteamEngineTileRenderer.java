package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.model.MachinePorts;
import com.example.examplemod.client.model.SteamEngineModel;
import net.minecraft.util.ResourceLocation;
import com.example.examplemod.tileentity.TileEntitySteamEngine;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the complete horizontal engine once, from its controller. */
@SideOnly(Side.CLIENT)
public final class SteamEngineTileRenderer
        extends TileEntitySpecialRenderer<TileEntitySteamEngine>
{
    private static final ResourceLocation METAL=new ResourceLocation(ExampleMod.MODID,"textures/blocks/steam_engine_materials.png");

    @Override
    public void render(TileEntitySteamEngine engine,
                       double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha)
    {
        if (engine == null || engine.getWorld() == null)
        {
            return;
        }

        /*
         * Wrap correctly across 359 -> 0 degrees, otherwise the model
         * visibly spins backwards for a single interpolated frame.
         */
        float delta = engine.rotor - engine.lastRotor;
        if (delta > 180.0F)
        {
            delta -= 360.0F;
        }
        else if (delta < -180.0F)
        {
            delta += 360.0F;
        }
        float angle = engine.lastRotor + delta * partialTicks;

        float oldX=OpenGlHelper.lastBrightnessX,oldY=OpenGlHelper.lastBrightnessY;
        boolean lit=GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull=GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.pushMatrix();
        try
        {
            // Start at the centre of the controller on the short front end.
            GlStateManager.translate(x + 0.5D, y + 0.5D, z + 0.5D);

            // In the SOUTH frame, width runs toward -X and depth toward -Z.
            switch (engine.getFacing())
            {
                case NORTH:
                    GlStateManager.rotate(180.0F, 0, 1, 0);
                    break;
                case WEST:
                    GlStateManager.rotate(-90.0F, 0, 1, 0);
                    break;
                case EAST:
                    GlStateManager.rotate(90.0F, 0, 1, 0);
                    break;
                case SOUTH:
                default:
                    break;
            }

            /*
             * Blockmodel quads receive Minecraft's baked light. Our
             * TESR previously used OpenGL's directional lighting without
             * matching normals/materials and turned almost pitch-black.
             * Use the actual block lightmap and the palette's baked
             * pixel shading. This keeps painted metal clearly readable.
             */
            // Sample air outside the front, exposed drive side and roof.
            net.minecraft.util.EnumFacing front = engine.getFacing();
            net.minecraft.util.math.BlockPos core = engine.getPos();
            net.minecraft.util.math.BlockPos right =
                    core.offset(front.rotateY());
            net.minecraft.util.math.BlockPos[] exterior = {
                    core.offset(front),
                    core.up().offset(front),
                    right.offset(front),
                    right.up().offset(front),
                    core.offset(front.rotateYCCW()),
                    core.up().offset(front.rotateYCCW()).offset(front.getOpposite()),
                    core.up(2),
                    right.up(2),
                    core.up(2).offset(front.getOpposite())
            };
            int blockLight = 0;
            int skyLight = 0;
            for (net.minecraft.util.math.BlockPos candidate : exterior)
            {
                if (!engine.getWorld().isBlockLoaded(candidate))
                {
                    continue;
                }
                int packed = engine.getWorld().getCombinedLight(candidate, 0);
                blockLight = Math.max(blockLight, packed & 0xFFFF);
                skyLight = Math.max(skyLight, (packed >>> 16) & 0xFFFF);
            }
            OpenGlHelper.setLightmapTextureCoords(
                    OpenGlHelper.lightmapTexUnit, blockLight, skyLight);

            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            // OBJ (length, height, axle) -> (axle - 1.5, height - 0.5,
            // 0.5 - length). The rear panel therefore lands at depth 2.
            GlStateManager.translate(0, -0.5D, 0);
            bindTexture(METAL);
            MachinePorts.steamEngine();
            GlStateManager.translate(-1.5D, 0, 0.5D);
            GlStateManager.rotate(90F, 0F, 1F, 0F);
            SteamEngineModel.INSTANCE.render(angle);
        }
        finally
        {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,oldX,oldY);
            if (cull) GlStateManager.enableCull();
            if (lit) GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }
}
