package com.example.examplemod.power;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.plant.TilePlant;
import com.example.examplemod.plant.Geology;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class PowerGrid {
    public static final int LIMIT = 256;
    static final int BUS_LIMIT = 12288;

    private PowerGrid() {}

    @SubscribeEvent public static void onTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        World world = event.world;
        Set<BlockPos> visited = new HashSet<>();
        for (TileEntity tile : world.loadedTileEntityList) {
            if (!(tile instanceof TileEntityCable) || tile.isInvalid() || !visited.add(tile.getPos())) continue;
            Circuit circuit = new Circuit();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(tile.getPos());
            while (!queue.isEmpty()) {
                BlockPos wire = queue.removeFirst();
                circuit.wires.add((TileEntityCable)world.getTileEntity(wire));
                if (world.getBlockState(wire).getBlock()!=Geology.busbar) circuit.heavy=false;
                if (Geology.aluminiumCable != null && world.getBlockState(wire).getBlock()==Geology.aluminiumCable)
                    circuit.aluminium++;
                for (EnumFacing side : EnumFacing.VALUES) {
                    BlockPos next = wire.offset(side);
                    if (!world.isBlockLoaded(next)) continue;
                    TileEntity other = world.getTileEntity(next);
                    if (other == null || other.isInvalid()) continue;
                    if (other instanceof TileEntityCable) {
                        if (visited.add(next)) queue.addLast(next);
                    } else if (other.hasCapability(CapabilityEnergy.ENERGY, side.getOpposite())) {
                        circuit.connect(other.getCapability(CapabilityEnergy.ENERGY, side.getOpposite()));
                    }
                }
            }
            circuit.distribute(world.getTotalWorldTime());
        }
    }

    static final class Circuit {
        private final List<TileEntityCable> wires = new ArrayList<>();
        // A single ordinary cable limits the whole connected component.
        private boolean heavy=true;
        private int aluminium;
        private int lost;
        private int voltage=48;
        private final Set<IEnergyStorage> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        private final List<IEnergyStorage> generators = new ArrayList<>();
        private final List<IEnergyStorage> loads = new ArrayList<>();
        private final List<IEnergyStorage> stores = new ArrayList<>();

        void connect(IEnergyStorage port) {
            if (port == null || !seen.add(port)) return;
            if (port.canReceive() && port.canExtract()) stores.add(port);
            else if (port.canExtract()) generators.add(port);
            else if (port.canReceive()) loads.add(port);
        }

        // A component has one shared transfer budget. Storage buffers surplus
        // and covers deficits, but two capacitors can never charge each other.
        void distribute(long tick) {
            if (loads.size() > 1) Collections.rotate(loads, (int) (tick % loads.size()));
            int left = route(generators, loads, heavy?BUS_LIMIT:LIMIT);
            if (left > 0) left = route(stores, loads, left);
            if (left > 0) route(generators, stores, left);
            for (TileEntityCable cable:wires) if (cable!=null) cable.updateLoss(voltage,lost,wires.size());
        }

        // A whole connected component is one equivalent line. Preserve
        // short legacy copper runs. FE/t and resistance use game units.
        static int lineLoss(int fe, int volts, int copper, int aluminium) {
            if (fe<=0) return 0;
            double current=fe/(double)volts;
            double resistance=Math.max(0,copper-8)*0.024+aluminium*0.040;
            return Math.min(fe-1,(int)Math.round(current*current*resistance));
        }

        private int route(List<IEnergyStorage> sources, List<IEnergyStorage> sinks, int budget) {
            for (IEnergyStorage sink : sinks) {
                for (IEnergyStorage source : sources) {
                    if (budget <= 0) return 0;
                    TilePlant.Port output=source instanceof TilePlant.Port?(TilePlant.Port)source:null;
                    TilePlant.Port input=sink instanceof TilePlant.Port?(TilePlant.Port)sink:null;
                    if (output!=null && output.ac() && (input==null || !input.acceptsAC())) continue;
                    if (output!=null && input!=null && output.sameUnit(input)) continue;
                    int demand = Math.min(budget, sink.receiveEnergy(budget, true));
                    if (demand <= 0) break;
                    int offer = Math.min(demand, source.extractEnergy(demand, true));
                    if (offer <= 0) continue;
                    int extracted = source.extractEnergy(offer, false);
                    if (extracted > 0) {
                        int volts=output==null?48:output.voltage();
                        voltage=Math.max(voltage,volts);
                        int loss=lineLoss(extracted,volts,heavy?(wires.size()+3)/4:wires.size()-aluminium,aluminium);
                        int delivered=extracted-loss;
                        int accepted=sink.receiveEnergy(delivered,false);
                        lost+=loss;
                        if (accepted<delivered && source.canReceive()) source.receiveEnergy(delivered-accepted,false);
                        budget -= extracted;
                    }
                }
            }
            return budget;
        }
    }
}
