package com.example.examplemod.client;

import com.example.examplemod.client.model.SteamEngineModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Same mesh and material as the world, viewed from the drive side. */
@SideOnly(Side.CLIENT)
public final class SteamEngineItemRenderer extends TileEntityItemStackRenderer {
    @Override public void renderByItem(ItemStack stack) {
        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.translate(0.5D, 0.5D, 0.5D);
            GlStateManager.scale(0.269F, 0.269F, 0.269F);
            GlStateManager.translate(-1.5D, -0.94D, -1.0D);
            SteamEngineModel.INSTANCE.render(42F);
        } finally {
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            if (lit) GlStateManager.enableLighting();
            if (cull) GlStateManager.enableCull();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.popMatrix();
        }
    }
}
