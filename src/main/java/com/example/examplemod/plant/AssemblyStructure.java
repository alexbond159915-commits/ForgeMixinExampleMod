package com.example.examplemod.plant;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Local coordinates are (left from the operator, up, back). No blocks are replaced. */
public enum AssemblyStructure {
    NONE(new int[0][]),
    OPEN(new int[][] {
        {-1,0,0}, {1,0,0}, {-1,0,1}, {0,0,1}, {1,0,1}, {-1,1,1}, {1,1,1}
    }),
    COMPACT(new int[][] {
        {1,0,0}, {0,0,1}, {1,0,1}, {0,1,0}, {1,1,0}, {0,1,1}, {1,1,1}
    });

    private final int[][] frames;

    AssemblyStructure(int[][] frames) { this.frames=frames; }

    private static BlockPos at(BlockPos base, EnumFacing front, int[] offset) {
        return base.offset(front.rotateY(),offset[0]).up(offset[1]).offset(front.getOpposite(),offset[2]);
    }

    private static boolean loaded(IBlockAccess view, BlockPos p) {
        return !(view instanceof World) || ((World)view).isBlockLoaded(p);
    }

    private boolean matches(IBlockAccess view, BlockPos base, EnumFacing front) {
        for (int[] offset:frames) {
            BlockPos p=at(base,front,offset);
            if (!loaded(view,p) || view.getBlockState(p).getBlock()!=Geology.frame) return false;
        }
        if (this==OPEN) {
            // Moving tools need clearance above the front row and the rear centre.
            BlockPos top=base.up();
            for (int i=-1;i<=1;i++) if (!view.isAirBlock(top.offset(front.rotateY(),i))) return false;
            if (!view.isAirBlock(top.offset(front.getOpposite()))) return false;
        }
        return true;
    }

    private boolean contains(BlockPos base, EnumFacing front, BlockPos frame) {
        for (int[] offset:frames) if (at(base,front,offset).equals(frame)) return true;
        return false;
    }

    private static AssemblyStructure layout(IBlockAccess view, BlockPos base, EnumFacing front) {
        if (OPEN.matches(view,base,front)) return OPEN;
        return COMPACT.matches(view,base,front) ? COMPACT : NONE;
    }

    public static AssemblyStructure detect(IBlockAccess view, BlockPos base, EnumFacing front) {
        AssemblyStructure line=layout(view,base,front);
        if (line==NONE) return NONE;
        // A shared foundation must not hide a second machine inside this one.
        for (int dx=-2;dx<=2;dx++) for (int dz=-2;dz<=2;dz++) {
            if (dx==0 && dz==0) continue;
            BlockPos other=base.add(dx,0,dz);
            if (!loaded(view,other)) continue;
            IBlockState state=view.getBlockState(other);
            if (state.getBlock()!=Plant.ASSEMBLY_LINE.block) continue;
            EnumFacing facing=state.getValue(BlockPlant.FACING);
            AssemblyStructure peer=layout(view,other,facing);
            if (peer==NONE) continue;
            for (int[] offset:line.frames) {
                if (offset[1]==0 && peer.contains(other,facing,at(base,front,offset))) return NONE;
            }
        }
        return line;
    }

    static BlockPos controller(IBlockAccess view, BlockPos frame) {
        for (int dy=0;dy>=-1;dy--) for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
            BlockPos base=frame.add(dx,dy,dz);
            if (!loaded(view,base)) continue;
            IBlockState state=view.getBlockState(base);
            if (state.getBlock()!=Plant.ASSEMBLY_LINE.block) continue;
            EnumFacing facing=state.getValue(BlockPlant.FACING);
            if (detect(view,base,facing).contains(base,facing,frame)) return base;
        }
        return null;
    }
}
