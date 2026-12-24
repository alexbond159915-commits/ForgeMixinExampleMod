package com.example.examplemod.plant;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Layers bottom up, rows from the operator towards the back, columns left to right. */
public enum MachineLayout {
    SINGLE(1, "C"),
    WORKS(3, ".C. B.B BBB", ".B. BHB BHB"),
    RACK(2, "C", "B"),
    BENCH(2, "BCB"),
    GANTRY(5,"B.C.B W!!!W B!!!B BBBBB","B...B .!!!. .!!!. B...B",
            "B...B .!!!. .!!!. B...B","BBBBB B!!!B B!!!B BBBBB"),
    LAB(2, "BCB", "BBB"),
    COLUMN(2, "C", "T"),
    COOLED(2, "C", "H"),
    TWIN(2, "C", "T", "T"),
    LINE(2, "FCF FFF", "!!! F!F"),
    COMPACT_LINE(2, "FC FF", "FF FF"),
    TURBINE(3, "BCB B.B", "HHH B.B"),
    FOUNDRY(3, ".C. B.B BBB", "BHB H.H BHB"),
    BATH(3, ".C. B.B BBB", ".H. H.H HHH"),
    GAS(3, "BCB B.B BBB", "KKK V.V HHH"),
    PILOT(3, ".C. B.B", ".D. V.H"),
    PRESS(3, ".C. B.B BBB", ".D. K.H VVV"),
    FLOW(3, ".C. B.B", ".T. V.D"),
    SHALE(3, "C", "T", "T", "T"),
    AIR(3, ".C. B.B", ".T. V.H", ".T. ..."),
    SEPARATOR(3, "BCB B.B BBB", "HHH V.V HHH"),
    CHILLER(4, "BCB W.W BBB", "VHV H.H VHV"),
    LITHO(4, "BCB W.W BBB", "HHH V.V HHH", "BBB ... BBB"),
    RESIN(4, ".C. W.W BBB", ".T. V.D HHH", ".T. ... ..."),
    ROLLER(4, "BBCBB BW.WB BBBBB", "HH.HH VK.DV HHHHH"),
    HYDRO(4, ".C. W.W BBB", ".O. KJD VHV", ".A. ... ..."),
    KETTLE(4, ".C. W.W", ".G. VJD", ".A. ..."),
    VACUUM(4, ".CP W.W", ".GR HJH", ".A. ..."),
    JACK(4, "SSCSS .W.W.", "!!U!! .....", "!!U!! .....", "!!!!! ....."),
    FRACTION(4, ".C. W.W", ".L. H.H", ".L. ...", ".L. ...", ".L. ...", ".L. ...", ".R. ..."),
    CLEAN_ROOM(5, "BBCBB BW.WB B...B BWBBW", "HHHHH H...H V...V HHHHH", "BBBBB B...B B...B BBBBB"),
    REFORMER(5, ".C. W.W BBB BBB", ".O. VJD K.H VHV", ".R. ... ... .H."),
    AROMATICS(5, "B.C.B BW.WB BBBBB", "H.G.H VVJDV HHHHH", "..A.. ..R.. ....."),
    EXTRUSION(5, "SCS W.W BBB", "!O! K.D VHV"),
    DIESEL(5, "SCS W.W BBB", "!J! V.V HHH"),
    SYNTHESIS(4, "B.C.B BW.WB B...B BBBBB", "H.G.H VVJDV H...H VHHHV", "..A.. ..... ..... .HHH.");

    public static final class Cell {
        public final int x,y,z;
        public final char symbol;
        Cell(int x,int y,int z,char symbol) { this.x=x; this.y=y; this.z=z; this.symbol=symbol; }
        public BlockPos at(BlockPos core,EnumFacing front) {
            return core.up(y).offset(front.rotateY(),-x).offset(front.getOpposite(),z);
        }
    }

    public final int tier,width,depth,height,centre;
    public final List<Cell> cells;
    private final List<Cell> fittings=new ArrayList<>();
    private Cell regulator;

    MachineLayout(int tier,String... layers) {
        this.tier=tier;
        height=layers.length;
        String[] base=layers[0].split(" ");
        width=base[0].length();
        depth=base.length;
        centre=base[0].indexOf('C');
        List<Cell> plan=new ArrayList<>();
        for (int y=0;y<height;y++) {
            String[] rows=layers[y].split(" ");
            if (rows.length!=depth) throw new IllegalArgumentException(name());
            for (int z=0;z<depth;z++) {
                if (rows[z].length()!=width) throw new IllegalArgumentException(name());
                for (int x=0;x<width;x++) {
                    char c=rows[z].charAt(x);
                    if (c=='.') continue;
                    Cell cell=new Cell(x-centre,y,z,c);
                    plan.add(cell);
                    // Original machines retain their specialized clearance and sharing checks.
                    if ("BHKVDWT".indexOf(c)>=0) fittings.add(cell);
                    if (c=='D') regulator=cell;
                }
            }
        }
        cells=Collections.unmodifiableList(plan);
    }

    public static String rank(int tier) {
        switch (tier) {
            case 1:return "I";
            case 2:return "II";
            case 3:return "III";
            case 4:return "IV";
            case 5:return "V";
            default:throw new IllegalArgumentException("Complexity "+tier);
        }
    }

    public boolean pneumatic() { return regulator!=null; }
    public int count(char symbol) {
        int n=0;
        for (Cell cell:cells) if (cell.symbol==symbol) n++;
        return n;
    }

    public static Block part(char code) {
        switch (code) {
            case 'B': return Geology.bed;
            case 'K': return Geology.piston;
            case 'V': return Geology.receiver;
            case 'H': return Geology.fins;
            case 'W': return Geology.joint;
            case 'D': return Geology.regulator;
            case 'F': return Geology.frame;
            case 'T': return Geology.stage;
            case 'G': return Geology.window;
            case 'O': return Geology.shell;
            case 'J': return Geology.jacket;
            case 'A': return Geology.agitator;
            case 'R': return Geology.reflux;
            case 'P': return Plant.VACUUM_PUMP.block;
            case 'U': return Geology.trestle;
            case 'L': return Geology.tray;
            case 'S': return Geology.skid;
            default: throw new IllegalArgumentException("Unknown machine part "+code);
        }
    }

    public static boolean matches(World world,BlockPos pos,char c) {
        if (!world.isBlockLoaded(pos)) return false;
        if (c=='!') return world.isAirBlock(pos);
        if (c=='C') return world.getBlockState(pos).getBlock() instanceof BlockPlant;
        IBlockState state=world.getBlockState(pos);
        return state.getBlock()==part(c) && (c!='W' || state.getValue(BlockWeldJoint.WELDED));
    }

    int problem(World world,BlockPos pos,EnumFacing front) {
        for (Cell cell:fittings) {
            BlockPos target=cell.at(pos,front);
            if (!world.isBlockLoaded(target)) return TilePlant.MISSING;
            IBlockState state=world.getBlockState(target);
            if (state.getBlock()!=part(cell.symbol))
                return cell.symbol=='T'?TilePlant.TOWER:TilePlant.MISSING;
            if (cell.symbol=='W' && !state.getValue(BlockWeldJoint.WELDED)) return TilePlant.WELD;
        }
        if (this==GANTRY) for (Cell cell:cells)
            if (cell.symbol=='!' && !matches(world,cell.at(pos,front),'!')) return Quarry.CLEARANCE;
        return 0;
    }

    TileRegulator inlet(World w,BlockPos pos,EnumFacing front) {
        if (regulator==null) return null;
        BlockPos at=regulator.at(pos,front);
        if (!w.isBlockLoaded(at)) return null;
        net.minecraft.tileentity.TileEntity tile=w.getTileEntity(at);
        return tile instanceof TileRegulator?(TileRegulator)tile:null;
    }

    // Only called on use, never as a per-tick search.
    static boolean jointInPlan(World world,BlockPos joint) {
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
            BlockPos base=joint.add(dx,0,dz);
            if (!world.isBlockLoaded(base)) continue;
            IBlockState state=world.getBlockState(base);
            if (!(state.getBlock() instanceof BlockPlant)) continue;
            MachineLayout layout=((BlockPlant)state.getBlock()).kind.layout;
            for (Cell cell:layout.fittings)
                if (cell.symbol=='W' && cell.at(base,state.getValue(BlockPlant.FACING)).equals(joint)) return true;
        }
        return false;
    }
}
