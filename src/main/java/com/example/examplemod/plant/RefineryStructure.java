package com.example.examplemod.plant;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import static com.example.examplemod.plant.Plant.*;

final class RefineryStructure {
    private RefineryStructure() {}

    private static Block block(World w,BlockPos p) {
        return w.isBlockLoaded(p)?w.getBlockState(p).getBlock():null;
    }

    private static boolean supports(World w,BlockPos base,EnumFacing side,int distance) {
        if (!w.isBlockLoaded(base)) return false;
        IBlockState state=w.getBlockState(base);
        if (!(state.getBlock() instanceof BlockPlant)) return false;
        Plant kind=((BlockPlant)state.getBlock()).kind;
        if (kind!=PUMPJACK && (distance!=1 || (kind!=DIESEL_GENSET && kind!=INDUSTRIAL_EXTRUDER))) return false;
        EnumFacing axis=state.getValue(BlockPlant.FACING).rotateY();
        return axis==side || axis==side.getOpposite();
    }

    private static BlockPos owner(World w,BlockPos skid,BlockPos except) {
        for (EnumFacing side:EnumFacing.Plane.HORIZONTAL) for (int i=1;i<=2;i++) {
            BlockPos base=skid.offset(side,i);
            if (!base.equals(except) && supports(w,base,side,i)) return base;
        }
        return null;
    }

    static int problem(World w,BlockPos base,EnumFacing front,Plant kind) {
        if (kind==OIL_COLUMN) {
            for (int i=1;i<=5;i++) if (block(w,base.up(i))!=Geology.tray) return TilePlant.TRAYS;
            return block(w,base.up(6))==Geology.reflux?0:TilePlant.CAP;
        }
        boolean pump=kind==PUMPJACK;
        int span=pump?2:1;
        for (int i=-span;i<=span;i++) {
            if (i==0) continue;
            BlockPos skid=base.offset(front.rotateY(),i);
            if (block(w,skid)!=Geology.skid) return TilePlant.SKID;
            if (owner(w,skid,base)!=null) return TilePlant.SHARED;
            for (int h=1;h<=(pump?3:1);h++) {
                BlockPos p=skid.up(h);
                if (!w.isBlockLoaded(p) || !w.isAirBlock(p)) return pump?TilePlant.SWING:TilePlant.COVERED;
            }
        }
        if (pump) {
            if (block(w,base.up())!=Geology.trestle || block(w,base.up(2))!=Geology.trestle) return TilePlant.TRESTLE;
            return w.isBlockLoaded(base.up(3)) && w.isAirBlock(base.up(3))?0:TilePlant.SWING;
        }
        if (kind==DIESEL_GENSET) return block(w,base.up())==Geology.jacket?0:TilePlant.HEAD;
        return block(w,base.up())==Geology.shell?0:TilePlant.SHELL;
    }

    static BlockPos controller(World w,BlockPos part) {
        Block b=block(w,part);
        if (b==Geology.skid) return owner(w,part,null);
        if (b==Geology.tray || b==Geology.reflux) {
            for (int i=1;i<=6;i++) {
                Block below=block(w,part.down(i));
                if (below==OIL_COLUMN.block) return part.down(i);
                if (below!=Geology.tray) break;
            }
        }
        if (b==Geology.trestle) for (int i=1;i<=2;i++)
            if (block(w,part.down(i))==PUMPJACK.block) return part.down(i);
        if (b==Geology.jacket && block(w,part.down())==DIESEL_GENSET.block) return part.down();
        if (b==Geology.shell && block(w,part.down())==INDUSTRIAL_EXTRUDER.block) return part.down();
        return null;
    }
}
