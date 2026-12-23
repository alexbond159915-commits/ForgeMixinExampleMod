package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.plant.*;
import com.example.examplemod.pcb.Circuit;
import com.example.examplemod.pcb.TileSolderBench;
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
        for (Plant kind:Plant.values()) if (kind.id.equals(name)) {
            MachineLayout layout=kind.layout;
            info.add(I18n.format("plant.build",MachineLayout.rank(layout.tier),layout.width,layout.depth,layout.height));
            if (layout.tier>=2) info.add(I18n.format("plant.seePlan"));
            if (layout.count('W')>0) info.add(I18n.format("plant.weldCount",layout.count('W')));
            if (layout.pneumatic()) info.add(I18n.format("plant.airHint"));
        }
        for (com.example.examplemod.workshop.Machine small:com.example.examplemod.workshop.Machine.values())
            if (small.id.equals(name)) info.add(I18n.format("plant.build","I",1,1,1));
        if ("muffle_furnace".equals(name) || "fluid_tank".equals(name))
            info.add(I18n.format("plant.build","I",1,1,1));
        if ("steam_engine".equals(name)) info.add(I18n.format("plant.build","II",2,3,2));
        for (int i=0;i<Technology.PACKS.length;i++) if (Technology.PACKS[i].equals(name))
            info.add(I18n.format("plant.study.pack"+i));
        if ("solder_bench".equals(name)) info.add(I18n.format("plant.build","I",1,1,1));
        for (Circuit c:Circuit.values()) {
            if (name.equals(c.mask) || name.equals(c.etched)) {
                info.add(I18n.format("pcb.makes",TileSolderBench.part(c.result).getDisplayName()));
                int done=Integer.bitCount(TileSolderBench.joints(stack,c));
                info.add(I18n.format("pcb.cost",TileSolderBench.part(c.component).getDisplayName(),c.contacts-done));
                int mounted=TileSolderBench.mounted(stack,c);
                info.add(I18n.format("pcb.parts",c.missing(mounted,false),c.missing(mounted,true)));
                if (name.equals(c.etched)) {
                    info.add(I18n.format("pcb.pads",done,c.contacts));
                    info.add(I18n.format("pcb.damage",TileSolderBench.strikes(stack,c),c.tolerance));
                }
            }
        }
        String tipKey="chem.tip."+name;
        String tip=I18n.format(tipKey);
        if (!tipKey.equals(tip)) info.add(tip);
        for (Plant kind:Plant.values()) if (kind.id.equals(name) && (kind.organicReactor() || kind.refineryStructure())) {
            info.add(I18n.format("plant.layout."+name));
            if ("polycondenser".equals(name)) info.add(I18n.format("plant.pumpPos"));
        }
        if (stack.getItem() instanceof AssemblyPlan) {
            info.add(I18n.format("plant.planTip"));
            info.add(I18n.format("plant.planTip2"));
            int tier=AssemblyPlan.tier(stack);
            info.add(I18n.format("plan.tier",tier));
            info.add(I18n.format("plan.hint"+tier));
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
        } else if ("ferrite_magnet_blank_block".equals(name) || "ferrite_magnet_blank".equals(name)) {
            info.add(I18n.format("plan.lightning"));
        } else if ("lab_bench".equals(name)) {
            info.add(I18n.format("plant.labTip"));
        } else if ("neodymium_magnet".equals(name) || "magnetic_separator".equals(name)) {
            info.add(I18n.format("plan.boost"));
        } else if ("ndfeb_blank".equals(name) || "neodymium_ingot".equals(name)
                || "neodymium_oxide".equals(name) || "rare_earth_concentrate".equals(name)
                || "ferroboron".equals(name) || "magnetizer".equals(name) || "pm_turbine".equals(name)
                || "high_speed_centrifuge".equals(name) || "servo_motor".equals(name)) {
            info.add(I18n.format("plan.tip."+name));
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
