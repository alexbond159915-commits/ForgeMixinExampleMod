package com.example.examplemod.plant;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import static com.example.examplemod.plant.Plant.*;
import static com.example.examplemod.plant.Programs.*;

/** Integration fixture for an empty, disposable server world only. Unlocks the research ledger. */
public final class SynthesisCheck {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static TilePlant build(World w,BlockPos pos,Plant kind,String mode) {
        w.setBlockState(pos,kind.block.getDefaultState());
        TilePlant unit=(TilePlant)w.getTileEntity(pos);
        for (MachineLayout.Cell cell:kind.layout.cells) {
            if (cell.symbol=='C') continue;
            IBlockState part=MachineLayout.part(cell.symbol).getDefaultState();
            if (cell.symbol=='W') part=part.withProperty(BlockWeldJoint.WELDED,true);
            w.setBlockState(cell.at(pos,unit.facing()),part);
        }
        check(unit.formed(),"incomplete "+kind);
        TileRegulator reg=kind.layout.inlet(w,pos,unit.facing());
        reg.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,null)
                .fill(new FluidStack(Substance.COMPRESSED_AIR.fluid(),4000),true);
        for (int i=0;i<list(kind).size() && !unit.recipe().key.equals(mode);i++) unit.change(1);
        check(unit.recipe().key.equals(mode),"missing "+mode);
        return unit;
    }

    private static void tick(TilePlant unit,int n) {
        for (int t=0;t<n;t++) {
            unit.getCapability(CapabilityEnergy.ENERGY,null).receiveEnergy(256,false);
            unit.update();
        }
    }

    private static void fill(TilePlant unit) {
        Run r=unit.recipe();
        check(unit.feed.fill(r.feed.copy(),true)==r.feed.amount,"feed "+r.key);
        check(unit.aux.fill(r.cofeed.copy(),true)==r.cofeed.amount,"cofeed "+r.key);
        unit.inventory.setStackInSlot(0,r.first.copy());
        unit.inventory.setStackInSlot(1,r.second.copy());
    }

    public static void run(World w,BlockPos origin) {
        check(Technology.TREE.length<=32,"study mask");
        for (Plant p:Plant.values()) for (Run r:list(p)) {
            if (r.requires==null || r.requires.column<12) continue;
            check(r.cofeed==null || p.dualFeed(),"missing B "+r.key);
            check(r.pressure<=101 || p.layout.pneumatic(),"missing regulator "+r.key);
            check(r.requiredModule.isEmpty() || new TilePlant(p).accepts(4,r.requiredModule),"module "+r.key);
            check(!r.controlled || p==STIRRED_REACTOR,"thermal logic "+r.key);
        }
        TilePlant flow=build(w,origin,FLOW_REACTOR,"fixation");
        ResearchData ledger=ResearchData.get(w);
        if (!ledger.done(Technology.FIXATION))
            check(flow.feed.fill(flow.recipe().feed.copy(),false)==0,"locked gas");
        // Unlock only the chemistry prerequisites. Factory studies need actual shipments.
        for (Technology tech:Technology.TREE) if (ledger.canStudy(tech))
            for (int i=0;i<tech.sets;i++) ledger.completeSet(tech);
        check(ledger.done(Technology.FOAMS) && ledger.done(Technology.FIXATION),"chemistry path");
        fill(flow);
        tick(flow,1);
        check(flow.state()==TilePlant.MESH,"no bypass without catalyst");
        flow.inventory.setStackInSlot(4,part("catalyst"));
        tick(flow,2200);
        check(flow.out.getFluidAmount()==400 && flow.out.getFluid().getFluid()==Substance.AMMONIA.fluid()
                && flow.feed.getFluidAmount()==0 && flow.aux.getFluidAmount()==0
                && is(flow.inventory.getStackInSlot(4),"catalyst"),"ammonia batch "+flow.state());

        TilePlant stirred=build(w,origin.east(6),STIRRED_REACTOR,"foam");
        fill(stirred);
        tick(stirred,340);
        check(stirred.state()==TilePlant.OVERHEAT && stirred.progress()==0,"latched trip "+stirred.state());
        check(stirred.inventory.getStackInSlot(2).isEmpty() && stirred.inventory.getStackInSlot(0).getCount()==2
                && stirred.feed.getFluidAmount()==200 && stirred.aux.getFluidAmount()==50,"fault consumed input");
        stirred.toggle();
        stirred.inventory.setStackInSlot(4,part("controller"));
        tick(stirred,2500);
        check(is(stirred.inventory.getStackInSlot(2),"pu_foam") && stirred.inventory.getStackInSlot(2).getCount()==6
                && stirred.feed.getFluidAmount()==0 && stirred.aux.getFluidAmount()==0,"regulated batch "+stirred.state());
        System.out.println("SynthesisCheck passed");
    }
}
