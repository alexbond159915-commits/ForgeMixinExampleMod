package com.example.examplemod.plant;

import com.example.examplemod.logistics.TileBelt;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.CapabilityItemHandler;
import java.util.ArrayList;
import java.util.List;

import static com.example.examplemod.plant.Plant.*;
import static com.example.examplemod.plant.Programs.*;
import static com.example.examplemod.plant.Technology.*;
import static net.minecraft.util.EnumFacing.*;

/** Forge integration fixture. Run once in a new disposable server world on a clear 70 x 26 plot. */
public final class WorksCheck {
    private final World world;
    private final List<TileBelt> belts=new ArrayList<>();
    private final List<TilePlant> plants=new ArrayList<>();
    private WorksCheck(World world) { this.world=world; }

    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private TilePlant build(BlockPos at,Plant kind,EnumFacing face,String key) {
        world.setBlockState(at,kind.block.getDefaultState().withProperty(BlockPlant.FACING,face));
        for (MachineLayout.Cell cell:kind.layout.cells) {
            if (cell.symbol=='C' || cell.symbol=='!') continue;
            world.setBlockState(cell.at(at,face),MachineLayout.part(cell.symbol).getDefaultState());
        }
        TilePlant t=(TilePlant)world.getTileEntity(at);
        check(t.formed(),"structure "+kind);
        if (kind==ASSEMBLY_LINE) {
            ItemStack plan=part("assembly_plan");
            for (int i=0;i<list(kind).size();i++) if (get(kind,i).key.equals(key)) AssemblyPlan.toggle(plan,i);
            t.inventory.setStackInSlot(5,plan);
        } else {
            for (int i=0;i<list(kind).size() && !t.recipe().key.equals(key);i++) t.change(1);
        }
        check(t.recipe().key.equals(key),"mode "+key);
        plants.add(t);
        return t;
    }

    private void connect(TilePlant source,EnumFacing direction) {
        for (int i=1;i<16;i++) {
            BlockPos p=source.getPos().offset(direction,i);
            Block b=Block.getBlockFromItem(part(i==1?"extractor":i==15?"inserter":"conveyor").getItem());
            IBlockState state=b.getStateFromMeta(direction.getHorizontalIndex());
            world.setBlockState(p,state);
            belts.add((TileBelt)world.getTileEntity(p));
        }
    }

    private void advance(int count) {
        for (int n=0;n<count;n++) {
            world.setTotalWorldTime(world.getTotalWorldTime()+1);
            for (TilePlant t:plants) {
                t.getCapability(CapabilityEnergy.ENERGY,null).receiveEnergy(256,false);
                t.update();
            }
            for (TileBelt belt:belts) belt.update();
        }
    }

    private static void finish(ResearchData data,Technology... studies) {
        for (Technology tech:studies) {
            while (!data.done(tech)) check(data.completeSet(tech),"cannot study "+tech);
        }
    }

    public static void run(World world,BlockPos center) {
        new WorksCheck(world).exercise(center);
    }

    private void exercise(BlockPos center) {
        ResearchData data=ResearchData.get(world);
        finish(data,STARCH,FIBRES,SORBENTS,BINDERS,PURIFICATION,ESTERS,FILMS,DRESSING,SMELTING);
        check(!data.canStudy(COMPOSITES) && !data.completeSet(ROLLING),"lab bypass");
        TilePlant arc=build(center.west(32),ARC_FURNACE,NORTH,"steel");
        TilePlant dryer=build(center.east(32),DRYING_CABINET,NORTH,"fibreboard");
        TilePlant profiles=build(center.west(16),SERIES_WORKS,NORTH,"rolled_section");
        TilePlant panels=build(center.east(16),SERIES_WORKS,NORTH,"insulation_panel");
        TilePlant cabinets=build(center,SERIES_WORKS,NORTH,"machine_cabinet");
        TilePlant drives=build(center.north(16),SERIES_WORKS,SOUTH,"drive_unit");
        TilePlant line=build(center.north(16).east(16),ASSEMBLY_LINE,WEST,"controller");
        connect(arc,EAST);
        connect(dryer,WEST);
        connect(profiles,EAST);
        connect(panels,WEST);
        connect(cabinets,NORTH);
        connect(line,WEST);
        check(!profiles.accepts(0,part("steel_ingot")) && profiles.accepts(1,part("iron_plate")),"manual inputs");
        check(!profiles.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,null)
                .insertItem(0,part("steel_ingot"),false).isEmpty(),"hopper bypass");
        check(!profiles.deliver(part("steel_ingot"),ARC_FURNACE,arc.getPos().east()).isEmpty(),"short route");
        check(!profiles.deliver(part("steel_ingot"),DRYING_CABINET,arc.getPos()).isEmpty(),"wrong machine");
        check(!profiles.deliver(part("steel_ingot"),null,null).isEmpty(),"loose cargo");
        arc.inventory.setStackInSlot(0,part("cast_iron*12"));
        arc.inventory.setStackInSlot(1,part("minecraft:iron_ingot*6"));
        dryer.inventory.setStackInSlot(0,part("minecraft:paper*24"));
        dryer.inventory.setStackInSlot(1,part("filter_paper*6"));
        dryer.feed.fill(new FluidStack(Substance.DEXTRIN_GLUE.fluid(),1500),true);
        profiles.inventory.setStackInSlot(1,part("iron_plate*12"));
        panels.inventory.setStackInSlot(1,part("polymer*12"));
        line.inventory.setStackInSlot(0,part("microchip*12"));
        line.inventory.setStackInSlot(1,part("polymer*4"));
        line.inventory.setStackInSlot(4,part("tin_ingot*4"));
        advance(190);
        boolean saved=false;
        for (TileBelt belt:belts) if (!belt.cargo().isEmpty()) {
            belt.readFromNBT(belt.writeToNBT(new NBTTagCompound()));
            saved=true;
        }
        check(saved,"no freight in transit");
        advance(3210);
        check(data.batches(FactoryOrder.SECTION)==6,"steel dispatch "+profiles.state());
        check(data.batches(FactoryOrder.PANEL)==6,"fibre dispatch "+panels.state());
        check(cabinets.state()==TilePlant.LOCKED && data.batches(FactoryOrder.CABINET)==0,"locked cabinet");
        finish(data,ROLLING,INSULATION,COMPOSITES);
        check(!data.canStudy(DRIVES),"drive study bypass");
        advance(190);
        check(cabinets.routeLength(0)==16 && cabinets.routeLength(1)==16,"both sources");
        cabinets.readFromNBT(cabinets.writeToNBT(new NBTTagCompound()));
        check(cabinets.routeLength(1)==16,"input persistence");
        advance(4800);
        check(data.batches(FactoryOrder.CABINET)==8,"cabinet dispatch "+cabinets.state());
        finish(data,FABRICATION,DRIVES,RESONANCE,SURVEY);
        check(!data.canStudy(MINING),"quarry bypass");
        advance(4300);
        check(data.batches(FactoryOrder.DRIVE)==8,"drive dispatch "+drives.state());
        check(drives.inventory.getStackInSlot(2).getCount()==8,"wrong output count");
        check(drives.inventory.getStackInSlot(0).getCount()==16,"lost cabinet cargo");
        for (TileBelt belt:belts) check(belt.cargo().isEmpty(),"cargo still in transit");
        check(data.canStudy(AUTOMATION),"missing study");
        finish(data,AUTOMATION);
        check(data.canStudy(MINING),"cannot study mining");
        ResearchData restored=new ResearchData("test");
        restored.readFromNBT(data.writeToNBT(new NBTTagCompound()));
        check(restored.done(AUTOMATION) && restored.batches(FactoryOrder.DRIVE)==8,"order persistence");
        NBTTagCompound old=new NBTTagCompound();
        for (Technology parent:COMPOSITES.parents) old.setInteger(parent.id,parent.sets);
        old.setInteger(COMPOSITES.id,1);
        old.setInteger(MINING.id,MINING.sets);
        restored.readFromNBT(old);
        check(restored.canStudy(COMPOSITES) && restored.done(MINING),"legacy study lost");
        System.out.println("WorksCheck passed: six routes, four orders, 8 drives and 16 cabinets");
    }
}
