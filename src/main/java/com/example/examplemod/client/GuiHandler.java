package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.health.CareContainer;
import com.example.examplemod.pcb.SolderContainer;
import com.example.examplemod.pcb.TileSolderBench;
import com.example.examplemod.plant.PlantContainer;
import com.example.examplemod.plant.PlanContainer;
import net.minecraft.util.EnumHand;
import com.example.examplemod.plant.TilePlant;
import com.example.examplemod.container.ContainerIndustrial;
import com.example.examplemod.container.ContainerMuffleFurnace;
import com.example.examplemod.tileentity.TileEntityFluidTank;
import com.example.examplemod.tileentity.TileEntityMuffleFurnace;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public class GuiHandler implements IGuiHandler {
    private static boolean industrial(int id, TileEntity tile) {
        return (id == ExampleMod.GUI_TANK && tile instanceof TileEntityFluidTank)
                || (id == ExampleMod.GUI_WORKSHOP && tile instanceof TileEntityWorkshop);
    }

    @Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id==ExampleMod.GUI_CARE) {
            CareContainer care=new CareContainer(player);
            return care.canInteractWith(player)?care:null;
        }
        if (id==ExampleMod.GUI_PLAN) {
            PlanContainer plan=new PlanContainer(player,x==0?EnumHand.MAIN_HAND:EnumHand.OFF_HAND);
            return plan.canInteractWith(player)?plan:null;
        }
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == ExampleMod.GUI_SOLDER && tile instanceof TileSolderBench)
            return new SolderContainer(player.inventory, (TileSolderBench) tile);
        if (id == ExampleMod.GUI_MUFFLE_FURNACE && tile instanceof TileEntityMuffleFurnace)
            return new ContainerMuffleFurnace(player.inventory, (TileEntityMuffleFurnace) tile);
        if (id == ExampleMod.GUI_PLANT && tile instanceof TilePlant)
            return new PlantContainer(player.inventory, (TilePlant) tile);
        return industrial(id, tile) ? new ContainerIndustrial(player.inventory, tile) : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id==ExampleMod.GUI_CARE) return new GuiCare(new CareContainer(player));
        if (id==ExampleMod.GUI_PLAN)
            return new GuiAssemblyPlan(new PlanContainer(player,x==0?EnumHand.MAIN_HAND:EnumHand.OFF_HAND));
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == ExampleMod.GUI_SOLDER && tile instanceof TileSolderBench)
            return new GuiSolderBench(new SolderContainer(player.inventory, (TileSolderBench) tile));
        if (id == ExampleMod.GUI_MUFFLE_FURNACE && tile instanceof TileEntityMuffleFurnace)
            return new GuiMuffleFurnace(player.inventory, (TileEntityMuffleFurnace) tile);
        if (id == ExampleMod.GUI_PLANT && tile instanceof TilePlant)
            return new GuiPlant(new PlantContainer(player.inventory, (TilePlant) tile));
        return industrial(id, tile) ? new GuiIndustrial(new ContainerIndustrial(player.inventory, tile)) : null;
    }
}
