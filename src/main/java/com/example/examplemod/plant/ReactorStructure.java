package com.example.examplemod.plant;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The rear jacket leaves the feed below it accessible. The vacuum pump has its own FE input. */
final class ReactorStructure {
    private ReactorStructure() {}

    private static Block block(World w,BlockPos p) {
        return w.isBlockLoaded(p)?w.getBlockState(p).getBlock():null;
    }

    private static boolean organic(Block b) {
        return b instanceof BlockPlant && ((BlockPlant)b).kind.organicReactor();
    }

    private static boolean shared(World w,BlockPos base,BlockPos part,boolean reflux) {
        for (EnumFacing side:EnumFacing.Plane.HORIZONTAL) {
            BlockPos other=part.down().offset(side);
            if (other.equals(base) || !organic(block(w,other))) continue;
            IBlockState b=w.getBlockState(other);
            EnumFacing face=b.getValue(BlockPlant.FACING);
            if (reflux ? b.getBlock()==Plant.POLYCONDENSER.block && face.rotateY()==side : face==side)
                return true;
        }
        return false;
    }

    static int problem(World w,BlockPos base,EnumFacing face,Plant kind) {
        BlockPos vessel=base.up(), jacket=vessel.offset(face.getOpposite());
        if (block(w,vessel)!=(kind.windowed()?Geology.window:Geology.shell))
            return kind.windowed()?TilePlant.WINDOW:TilePlant.SHELL;
        if (kind==Plant.CATALYTIC_REFORMER) {
            if (block(w,vessel.up())!=Geology.reflux) return TilePlant.CAP;
        } else if (block(w,vessel.up())!=Geology.agitator) return TilePlant.AGITATOR;
        if (block(w,jacket)!=Geology.jacket) return TilePlant.JACKET;
        if (kind==Plant.AROMATIC_REACTOR && block(w,jacket.up())!=Geology.reflux) return TilePlant.REAR_CAP;
        if (block(w,jacket.down())==Plant.DIESEL_GENSET.block) return TilePlant.SHARED;
        if (shared(w,base,jacket,false)) return TilePlant.SHARED;
        if (kind==Plant.POLYCONDENSER) {
            BlockPos head=vessel.offset(face.rotateY().getOpposite());
            if (block(w,head)!=Geology.reflux) return TilePlant.REFLUX;
            if (shared(w,base,head,true)) return TilePlant.SHARED;
            if (block(w,head.down())!=Plant.VACUUM_PUMP.block) return TilePlant.PUMP;
        }
        return 0;
    }

    static boolean pumping(World w,BlockPos base,EnumFacing face) {
        BlockPos pos=base.offset(face.rotateY().getOpposite());
        TileEntity te=w.isBlockLoaded(pos)?w.getTileEntity(pos):null;
        if (!(te instanceof TilePlant)) return false;
        TilePlant pump=(TilePlant)te;
        return pump.kind()==Plant.VACUUM_PUMP && pump.enabled() && pump.active();
    }

    static BlockPos controller(World w,BlockPos part) {
        BlockPos refinery=RefineryStructure.controller(w,part);
        if (refinery!=null) return refinery;
        Block b=block(w,part);
        if (b==Geology.reflux) {
            if (block(w,part.down(2))==Plant.CATALYTIC_REFORMER.block) return part.down(2);
            if (block(w,part.down())==Geology.jacket) for (EnumFacing side:EnumFacing.Plane.HORIZONTAL) {
                BlockPos base=part.down(2).offset(side);
                if (block(w,base)==Plant.AROMATIC_REACTOR.block &&
                        w.getBlockState(base).getValue(BlockPlant.FACING)==side) return base;
            }
        }
        if (b==Geology.agitator || b==Geology.window || b==Geology.shell) {
            BlockPos base=b==Geology.agitator?part.down(2):part.down();
            return organic(block(w,base))?base:null;
        }
        for (EnumFacing side:EnumFacing.Plane.HORIZONTAL) {
            BlockPos base=part.down().offset(side);
            if (!organic(block(w,base))) continue;
            IBlockState state=w.getBlockState(base);
            EnumFacing face=state.getValue(BlockPlant.FACING);
            if (b==Geology.jacket && face==side) return base;
            if (b==Geology.reflux && state.getBlock()==Plant.POLYCONDENSER.block && face.rotateY()==side) return base;
        }
        return null;
    }
}
