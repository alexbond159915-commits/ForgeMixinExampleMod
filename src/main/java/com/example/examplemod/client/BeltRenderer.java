package com.example.examplemod.client;

import com.example.examplemod.logistics.TileBelt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class BeltRenderer extends TileEntitySpecialRenderer<TileBelt> {
    @Override public void render(TileBelt te,double x,double y,double z,float partial,int stage,float alpha) {
        if (te.cargo().isEmpty()) return;
        float phase=2*te.position(partial)-1;
        EnumFacing dir=phase<0?te.arrival():te.outlet();
        double shift=Math.abs(phase)*.44;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x+.5+shift*dir.getXOffset(),y+.535,z+.5+shift*dir.getZOffset());
            GlStateManager.scale(.46F,.46F,.46F);
            GlStateManager.rotate(25,0,1,0);
            GlStateManager.color(1,1,1,1);
            Minecraft.getMinecraft().getRenderItem().renderItem(te.cargo(),ItemCameraTransforms.TransformType.FIXED);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1,1,1,1);
        }
    }
}
