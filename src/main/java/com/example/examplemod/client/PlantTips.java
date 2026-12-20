package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.plant.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID,value=Side.CLIENT)
public final class PlantTips {
    private PlantTips() {}

    @SubscribeEvent public static void describe(ItemTooltipEvent event) {
        ItemStack stack=event.getItemStack();
        ResourceLocation id=stack.getItem().getRegistryName();
        if (id==null || !ExampleMod.MODID.equals(id.getNamespace())) return;
        String name=id.getPath();
        List<String> info=event.getToolTip();
        if (stack.getItem() instanceof AssemblyPlan) {
            info.add(I18n.format("plant.planTip"));
            info.add(I18n.format("plant.planTip2"));
            List<Programs.Run> plans=Programs.list(Plant.ASSEMBLY_LINE);
            if (plans!=null) for (int i=0;i<plans.size();i++) {
                if (AssemblyPlan.permits(stack,i)) info.add("+ "+plans.get(i).result.getDisplayName());
            }
        } else if (stack.getItem() instanceof LabNotebook) {
            info.add(I18n.format("plant.logTip"));
            if (stack.hasTagCompound()) info.add(stack.getTagCompound().getInteger("Count")+" / 64");
        } else if ("assembly_line".equals(name) || "assembly_frame".equals(name)) {
            info.add(I18n.format("plant.structure"));
            info.add(I18n.format("plant.corner"));
            info.add(I18n.format("plant.posts"));
            info.add(I18n.format("plant.clearance"));
        } else if ("assembler".equals(name)) {
            info.add(I18n.format("plant.basic"));
        } else if ("ceramic".equals(name)) {
            info.add(I18n.format("plant.wrap"));
        } else {
            for (Mineral mineral : Mineral.values()) {
                if (name.equals(mineral.id+"_ore") || name.equals(mineral.id) ||
                        name.equals("powder_"+mineral.id) || name.equals("crushed_"+mineral.id)) {
                    info.add(mineral.formula+"   Y "+mineral.minY+"-"+mineral.maxY);
                    info.add(I18n.format("plant.route")+" "+I18n.format("tile.examplemod."+mineral.separator.id+".name"));
                    return;
                }
            }
            for (Plant p:Plant.values()) if (p.stages>0 && name.equals(p.id)) {
                info.add(I18n.format("plant.stages")+" "+p.stages);
            }
        }
    }
}
