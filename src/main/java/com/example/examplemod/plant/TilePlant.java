package com.example.examplemod.plant;

import com.example.examplemod.fluid.DirectionalFluidHandler;
import com.example.examplemod.fluid.ModFluidTank;
import com.example.examplemod.plant.PlantPhysics.Lining;
import com.example.examplemod.plant.Programs.Run;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import static com.example.examplemod.plant.Plant.*;

public final class TilePlant extends TileEntity implements ITickable {
    public static final int IDLE=0, RUN=1, STOP=2, INPUT=3, FULL=4, POWER=5, FLUID=6,
            HEAT=7, PRESSURE=8, TOWER=9, CARD=10, SAMPLE=11, COMPOSITION=12, WATER=13,
            VACUUM=14, TRIPPED=15, FRAME=16, LOGGED=17, SERVICE=18, REDSTONE=19, STUDY=20, RESEARCHED=21,
            COFEED=22, MESH=23, SAMPLE_FLUID=24, FILTRATE=25,
            WINDOW=26, SHELL=27, AGITATOR=28, JACKET=29, REFLUX=30, PUMP=31, SHARED=32, CATALYST=33,
            SKID=34, TRESTLE=35, SWING=36, TRAYS=37, CAP=38, DRY=39, HEAD=40, REAR_CAP=41, COVERED=42,
            MISSING=43, WELD=44, NO_AIR=45, LOCKED=46, PACKS=47, DISCOVERED=48, PREREQUISITE=49,
            OVERHEAT=54, COOLING=55, AWAIT_FREIGHT=56, WRONG_PRODUCER=57, SHORT_ROUTE=58,
            SEPARATE_SITES=59, MIXED_LOT=60;
    public static final int TRIP_DELTA=18;
    public static final int CAPACITY=8000;
    private Plant kind;
    private int index, progress, state, temperature=293, pressure=101, wear, remainingOil;
    private int energy, load, lastLoad, ambient=293, lastAmbient;
    private boolean enabled=true, active, tripped, measured, vacuum;
    private int time;
    private int driveTick;
    // Unfinished work belongs to this lab. The shared ledger tracks paid sets only.
    private int[] labWork;
    Quarry quarry;
    private BlockPos[] origins;
    private int routeError,routeUntil;

    int routeLength(int lane) {
        if (origins==null || origins[lane]==null || slot(lane).isEmpty()) return 0;
        BlockPos at=origins[lane];
        return (int)Math.hypot(pos.getX()-at.getX(),pos.getZ()-at.getZ());
    }

    private ItemStack reject(ItemStack cargo,int error) {
        routeError=error;
        routeUntil=time+12;
        return cargo;
    }

    // Only the inserter calls this method. Returns the exact unaccepted remainder.
    public ItemStack deliver(ItemStack cargo,Plant producer,BlockPos from) {
        if (kind!=SERIES_WORKS || world==null || world.isRemote || !unlocked() || cargo.isEmpty()) return cargo;
        Run r=recipe();
        for (int i=0;i<2;i++) {
            if (!matches(cargo,r.ingredient(i))) continue;
            if (r.order==null || r.order.source(i)==null) return inventory.insertItem(i,cargo,false);
            if (producer!=r.order.source(i) || from==null) return reject(cargo,WRONG_PRODUCER);
            if (!FactoryOrder.separated(pos,from)) return reject(cargo,SHORT_ROUTE);
            if (!slot(i).isEmpty() && !from.equals(origins[i])) return reject(cargo,MIXED_LOT);
            if (!slot(1-i).isEmpty() && origins[1-i]!=null && !FactoryOrder.separated(from,origins[1-i]))
                return reject(cargo,SEPARATE_SITES);
            ItemStack rest=inventory.insertItem(i,cargo,false);
            if (rest.getCount()<cargo.getCount()) {
                origins[i]=from.toImmutable();
                routeUntil=0;
                markDirty();
            }
            return rest;
        }
        return cargo;
    }

    boolean configureQuarry(int id) {
        if (kind!=QUARRY || (enabled && id!=5) || !quarry.configure(id)) return false;
        markDirty();
        return true;
    }
    private boolean reacting, charged;
    private int lastVisualMode=-1;
    private AssemblyStructure visibleStructure;
    private EnumFacing visibleFacing;
    private volatile Map<BlockPos,Block> covered=Collections.emptyMap();
    private int inletK=573;

    // Equivalent exposed surface of the hot-steam component. Ceramic
    // jackets reduce the loss. Ordinary boiler loops keep their old ratio.
    public void receiveSteamHeat(int amount,int exposure) {
        if (feed.getFluid()==null || feed.getFluid().getFluid()!=Substance.HOT_STEAM.fluid()) return;
        int n=feed.getFluidAmount();
        if (n<=0) return;
        int incoming=Math.max(293,573-Math.min(280,exposure));
        int added=Math.min(amount,n);
        inletK=(inletK*(n-added)+incoming*added+n/2)/n;
        markDirty();
    }

    public int feedTemperature() {
        if (feed.getFluid()==null) return ambient;
        if (feed.getFluid().getFluid()==Substance.HOT_STEAM.fluid()) return inletK;
        return feed.getFluid().getFluid().getTemperature(feed.getFluid());
    }

    public int yieldFE() {
        Run r=recipe();
        if ((kind!=STEAM_TURBINE && kind!=PM_TURBINE) || !"hot".equals(r.key)) return r.generation;
        int saturated=Programs.get(kind,0).generation;
        // The wet fraction condenses before reaching the wheel. The total
        // condensate output includes the liquid that bypassed the blades.
        return inletK<373 ? saturated*Math.max(0,inletK-293)/80
                : saturated+(r.generation-saturated)*(inletK-373)/200;
    }
    public final ModFluidTank feed = new ModFluidTank(this,CAPACITY,null) {
        @Override public boolean canFillFluidType(FluidStack s) {
            if (s==null || !unlocked() || !super.canFillFluidType(s)) return false;
            if (kind==LAB_BENCH) return true;
            Run r=recipe();
            return r.feed!=null && s.getFluid()==r.feed.getFluid();
        }
    };
    public final ModFluidTank out = new ModFluidTank(this,CAPACITY,null);
    public final ModFluidTank side = new ModFluidTank(this,CAPACITY,null);
    public final ModFluidTank aux = new ModFluidTank(this,CAPACITY,null) {
        @Override public boolean canFillFluidType(FluidStack s) {
            if (!unlocked() || !super.canFillFluidType(s)) return false;
            if (!kind.dualFeed()) return s.getFluid()==FluidRegistry.WATER;
            Run r=recipe();
            return r.cofeed!=null && s.getFluid()==r.cofeed.getFluid();
        }
    };
    private final DirectionalFluidHandler input = new DirectionalFluidHandler(feed,true,false);
    private final DirectionalFluidHandler product = new DirectionalFluidHandler(out,false,true);
    private final DirectionalFluidHandler residue = new DirectionalFluidHandler(side,false,true);
    private final DirectionalFluidHandler auxInput = new DirectionalFluidHandler(aux,true,false);
    private final Port receive=new Port(true,false), send=new Port(false,true), storage=new Port(true,true);

    // Input A / B, two protected outputs, upgrade or third ingredient, journal or plan.
    public final ItemStackHandler inventory = new ItemStackHandler(6) {
        @Override protected void onContentsChanged(int slot) {
            if (origins!=null && slot<2 && getStackInSlot(slot).isEmpty()) origins[slot]=null;
            measured = false;
            if (kind==LAB_BENCH && (slot==0 || slot==1 || slot==5)) progress=0;
            if (slot == 5 && kind == ASSEMBLY_LINE) {
                progress = 0;
                index = Math.max(0,AssemblyPlan.next(getStackInSlot(5),-1,1));
            }
            markDirty();
        }
    };

    private final IItemHandler automation = new IItemHandler() {
        public int getSlots() { return inventory.getSlots(); }
        public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        public boolean isItemValid(int slot, ItemStack s) {
            if (kind==QUARRY) return accepts(slot,s);
            if (kind==RESEARCH_LAB) return Technology.accepts(slot,s);
            return (slot<2 || (kind==ASSEMBLY_LINE && slot!=5)) && accepts(slot,s);
        }
        public ItemStack insertItem(int slot, ItemStack s, boolean simulate) {
            return isItemValid(slot,s) ? inventory.insertItem(slot,s,simulate) : s;
        }
        public ItemStack extractItem(int slot, int n, boolean simulate) {
            if (kind==QUARRY) return slot>0 ? inventory.extractItem(slot,n,simulate) : ItemStack.EMPTY;
            if (kind==RESEARCH_LAB) return ItemStack.EMPTY;
            return slot==2 || slot==3 ? inventory.extractItem(slot,n,simulate) : ItemStack.EMPTY;
        }
    };

    public TilePlant() { this(JAW_CRUSHER); }
    public TilePlant(Plant kind) { this.kind=kind; enabled=kind!=QUARRY; resizeInventory(); }

    private int slotCount() { return kind==QUARRY?Quarry.SLOTS:kind==RESEARCH_LAB?Technology.PACKS.length:kind==ASSEMBLY_LINE ? Programs.LINE_INPUTS+3 : 6; }
    private void resizeInventory() {
        if (kind==SERIES_WORKS && origins==null) origins=new BlockPos[2];
        if (kind==QUARRY && quarry==null) quarry=new Quarry();
        if (kind==RESEARCH_LAB && labWork==null) labWork=new int[Technology.TREE.length];
        if (inventory.getSlots()!=slotCount()) inventory.setSize(slotCount());
    }
    private boolean lineClear() {
        for (int i=0;i<Programs.LINE_INPUTS;i++) if (!slot(Programs.inputSlot(i)).isEmpty()) return false;
        return true;
    }
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return new net.minecraft.util.math.AxisAlignedBB(pos.add(-3,-1,-3),pos.add(4,8,4));
    }
    public Plant kind() { return kind; }
    private boolean studying() { return kind==LAB_BENCH && slot(5).getItem() instanceof AssemblyPlan; }
    public int program() {
        if (!studying()) return index;
        return Programs.manualCount(kind)+Math.min(AssemblyPlan.tier(slot(5)),AssemblyPlan.MAX_TIER-1);
    }
    public int progress() { return progress; }
    public int state() { return state; }
    public int temperature() { return temperature; }
    public int pressure() { return pressure; }
    public int energy() { return energy; }
    public int capacity() { return kind==QUARRY ? Quarry.BUFFER : kind==BATTERY_RACK ? 500000 : 32000; }
    public int wear() { return wear; }
    public int powerFlow() { return lastLoad; }
    public boolean enabled() { return enabled; }
    public boolean active() { return active; }
    public boolean reacting() { return reacting; }
    public boolean charged() { return charged; }
    public boolean programmed() { return kind!=ASSEMBLY_LINE || AssemblyPlan.permits(slot(5),index); }
    private ItemStack slot(int i) { return inventory.getStackInSlot(i); }
    private boolean module(String name) { return kind!=QUARRY && kind!=RESEARCH_LAB && kind!=ASSEMBLY_LINE && Programs.is(slot(4),name); }
    public Run recipe() { return Programs.get(kind,program()); }

    private boolean unlocked() {
        if (world==null || world.isRemote) return true;
        Technology gate=recipe().requires;
        return gate==null || ResearchData.get(world).done(gate);
    }

    public boolean accepts(int i, ItemStack s) {
        if (kind==QUARRY) return i==0 && Programs.is(s,"pulse_charge");
        if (kind==RESEARCH_LAB) return Technology.accepts(i,s);
        if (i!=5 && !unlocked()) return false;
        if (s.isEmpty() || i<0 || i>=inventory.getSlots() || i==2 || i==3) return false;
        if (i==5) {
            if (s.getItem() instanceof AssemblyPlan) return kind==ASSEMBLY_LINE || kind==LAB_BENCH;
            return kind!=ASSEMBLY_LINE && s.getItem() instanceof LabNotebook;
        }
        if (i==4 && kind!=ASSEMBLY_LINE) {
            if (kind.acceptsProcessor() && (Programs.is(s,"process_controller") || Programs.is(s,"sealed_drive"))) return true;
            if (kind.organicReactor()) {
                for (Run option:Programs.list(kind)) if (matches(s,option.requiredModule)) return true;
            }
            if (kind==MAGNETIC_SEPARATOR && Programs.is(s,"neodymium_magnet")) return true;
            if (supportsSorter() && Programs.is(s,"optical_sorter")) return true;
            if (Programs.is(s,"controller") || Programs.is(s,"catalyst") || Programs.is(s,"lubricant")) return true;
            for (Lining lining:Lining.values()) if (Programs.is(s,lining.item)) return true;
            return false;
        }
        if (!programmed()) return false;
        if (kind==LAB_BENCH && i==0 && !studying()) return true;
        Run r=recipe();
        if (r.order!=null && r.order.source(i)!=null) return false;
        return matches(s,r.ingredient(i));
    }

    private boolean matches(ItemStack s, ItemStack requirement) {
        return !requirement.isEmpty() && ItemStack.areItemsEqual(s,requirement);
    }
    private boolean ready(int i, ItemStack requirement) {
        return requirement.isEmpty() || (matches(slot(i),requirement) && slot(i).getCount()>=requirement.getCount());
    }
    // Return the entire inlet through the lower outlet without deleting the sample.
    public boolean unloadFeed() {
        return unload(feed,out);
    }

    public boolean unloadAux() {
        return kind.dualFeed() && unload(aux,side);
    }

    private boolean unload(ModFluidTank source,ModFluidTank target) {
        FluidStack fluid=source.getFluid();
        if (fluid==null || !room(target,fluid)) return false;
        FluidStack drained=source.drain(fluid.amount,true);
        if (drained==null) return false;
        target.fill(drained,true);
        progress=0;
        measured=false;
        markDirty();
        return true;
    }

    boolean selectStudy(int id) {
        if (kind!=RESEARCH_LAB || world==null || world.isRemote || id<0 || id>=Technology.TREE.length
                || id==index || !ResearchData.get(world).canStudy(Technology.TREE[id])) return false;
        labWork[index]=progress;
        index=id;
        progress=labWork[index];
        markDirty();
        return true;
    }

    public boolean change(int direction) {
        if (kind==QUARRY || kind==RESEARCH_LAB) return false;
        if (direction!=1 && direction!=-1) return false;
        if (kind.dualFeed() && (feed.getFluidAmount()>0 || aux.getFluidAmount()>0)) return false;
        if (kind==ASSEMBLY_LINE && !lineClear()) return false;
        if (kind!=LAB_BENCH && (!slot(0).isEmpty() || !slot(1).isEmpty())) return false;
        if (kind==LAB_BENCH && (!slot(1).isEmpty() || studying())) return false;
        int target = kind==ASSEMBLY_LINE ? AssemblyPlan.next(slot(5),index,direction)
                : Math.floorMod(index+direction,Programs.manualCount(kind));
        if (target<0 || target==index) return false;
        index=target;
        routeUntil=0;
        if (kind.layout.pneumatic()) pressure=101;
        measured=false;
        progress=0;
        markDirty();
        return true;
    }

    public void toggle() {
        if (tripped && recipe().controlled && temperature>recipe().temperature+2) return;
        if (tripped) tripped=false;
        else enabled=!enabled;
        measured=false;
        markDirty();
    }

    public EnumFacing facing() {
        if (world==null) return EnumFacing.NORTH;
        IBlockState block=world.getBlockState(pos);
        return block.getBlock() instanceof BlockPlant ? block.getValue(BlockPlant.FACING) : EnumFacing.NORTH;
    }

    public AssemblyStructure assemblyStructure() {
        if (kind!=ASSEMBLY_LINE || world==null) return AssemblyStructure.NONE;
        // Reuse the last client tick for draws between ticks.
        if (world.isRemote && visibleStructure!=null) return visibleStructure;
        return AssemblyStructure.detect(world,pos,facing());
    }

    public float drivePosition(float partial) { return driveTick+(active ? partial : 0F); }

    // Only the controller owns the inventory. Frame blocks are ordinary recoverable blocks.
    private int structureProblem() {
        if (kind.layout==MachineLayout.SINGLE) return 0;
        EnumFacing front=facing();
        int issue=kind.layout.problem(world,pos,front);
        if (issue!=0) return issue;
        if (kind.refineryStructure()) return RefineryStructure.problem(world,pos,front,kind);
        if (kind.organicReactor()) return ReactorStructure.problem(world,pos,front,kind);
        return kind==ASSEMBLY_LINE && assemblyStructure()==AssemblyStructure.NONE ? FRAME:0;
    }

    public boolean formed() { return structureProblem()==0; }

    public boolean hasShell() { return !covered.isEmpty(); }
    boolean covers(BlockPos at,Block block) { return covered.get(at)==block; }

    private void updateShell(EnumFacing front) {
        if (visibleFacing==front) return;
        visibleFacing=front;
        Map<BlockPos,Block> parts=new HashMap<>();
        if (front!=null) {
            for (MachineLayout.Cell cell:kind.layout.cells) {
                if (cell.symbol=='C' || cell.symbol=='!') continue;
                Block block=MachineLayout.part(cell.symbol);
                if (block instanceof BlockReactorPart) parts.put(cell.at(pos,front),block);
            }
        }
        covered=parts;
        int r=Math.max(kind.layout.width/2,kind.layout.depth-1);
        world.markBlockRangeForRenderUpdate(pos.add(-r,0,-r),pos.add(r,kind.layout.height-1,r));
    }

    private void releaseShell() {
        if (world!=null && world.isRemote && hasShell()) updateShell(null);
    }

    @Override public void invalidate() {
        releaseShell();
        super.invalidate();
    }

    @Override public void onChunkUnload() {
        releaseShell();
        super.onChunkUnload();
    }

    private TileRegulator regulator() { return kind.layout.inlet(world,pos,facing()); }
    public int airStored() {
        TileRegulator inlet=regulator();
        return inlet==null?0:inlet.amount();
    }

    public IFluidHandler port(EnumFacing face) {
        if (face==null || kind==QUARRY || kind==RESEARCH_LAB || kind.relay() || kind==ASSEMBLY_LINE || kind==BATTERY_RACK || kind==HEAT_STORE || kind==VACUUM_PUMP) return null;
        if (face==EnumFacing.DOWN) return product;
        if (kind==PUMPJACK) return face==facing().getOpposite()?product:null;
        if (face==EnumFacing.UP) return kind==CHEMICAL_MIXER || kind==HEAT_EXCHANGER ? auxInput : null;
        EnumFacing front=facing();
        if (face==front.rotateY()) return residue;
        if (kind.dualFeed() && face==front.rotateY().getOpposite()) return auxInput;
        if (face==front || (kind==POLYCONDENSER && face!=front.getOpposite())) return null;
        return input;
    }

    // A redstone controller permits automatic starts. A removed card or
    // missing frame never authorizes continued production.
    @Override public void update() {
        if (world==null) return;
        if (world.isRemote) {
            if (kind.windowed() && reacting) progress=Math.min(progress+1,duration()-1);
            if (kind==ASSEMBLY_LINE) {
                EnumFacing front=facing();
                AssemblyStructure structure=AssemblyStructure.detect(world,pos,front);
                if (structure!=visibleStructure || front!=visibleFacing) {
                    visibleStructure=structure;
                    visibleFacing=front;
                    world.markBlockRangeForRenderUpdate(pos.add(-1,0,-1),pos.add(1,1,1));
                }
            } else if (kind.layout.tier>1) {
                updateShell(formed()?facing():null);
            }
            if (active && (kind.mechanicalDrive() || hasShell())) driveTick=(driveTick+1)&255;
            return;
        }
        time++;
        lastLoad=load;
        load=0;
        if (time==1 || time%80==0) {
            ambient=273+Math.round(25*world.getBiome(pos).getTemperature(pos));
            ambient=Math.max(235,Math.min(335,ambient));
        }
        if (time%10==1) exchangeHeat();
        state=tickProcess();
        boolean running=state==RUN || state==HEAT || state==PRESSURE;
        // An idle pneumatic circuit slowly vents. Never vent the lab's measured sample.
        if (!running && pressure>101 && time%10==0 && (kind.layout.pneumatic() || kind==COMPRESSOR)) {
            pressure=Math.max(101,pressure-4);
            markDirty();
        }
        if (kind.mechanicalDrive() && running) driveTick=(driveTick+1)&255;
        boolean sync=running!=active;
        if (kind.windowed()) {
            boolean moving=state==RUN;
            boolean filled=progress>0 || (running && state!=RUN);
            sync |= moving!=reacting || filled!=charged || index!=lastVisualMode || (moving && time%40==0);
            reacting=moving;
            charged=filled;
            lastVisualMode=index;
        }
        if (sync) {
            active=running;
            IBlockState block=world.getBlockState(pos);
            world.notifyBlockUpdate(pos,block,block,2);
        }
        if (running || temperature!=lastAmbient) {
            lastAmbient=temperature;
            markDirty();
        }
    }

    private void exchangeHeat() {
        Lining lining=Lining.find(kind==QUARRY || kind==RESEARCH_LAB?ItemStack.EMPTY:slot(4));
        int rate=(kind==RADIATOR || kind==COOLING_TOWER) ? 5 : 1;
        int loss=(temperature-ambient)*lining.leakage*rate/(lining.heatCapacity*1200);
        // During the hold the jacket offsets ambient losses as part of the rated FE/t.
        // External heat transfer can still push the charge outside the control band.
        if (kind.organicReactor() && state==RUN && enabled && energy>=recipe().cost) loss=0;
        if (kind!=HEAT_STORE) temperature-=loss;
        else if (time%200==1) temperature+=Integer.signum(ambient-temperature);
        vacuum=false;
        for (EnumFacing face:EnumFacing.VALUES) {
            BlockPos near=pos.offset(face);
            if (!world.isBlockLoaded(near)) continue;
            TileEntity other=world.getTileEntity(near);
            if (!(other instanceof TilePlant)) continue;
            TilePlant unit=(TilePlant)other;
            if (unit.kind==VACUUM_PUMP && unit.active) vacuum=true;
            if (kind!=HEAT_STORE && kind!=HEAT_EXCHANGER && kind!=RADIATOR) continue;
            if (!enabled || !unit.enabled) continue;
            int delta=temperature-unit.temperature;
            int move=Math.min(Math.abs(delta)/4,1+lining.conductivity/12);
            if (move==0) continue;
            move*=Integer.signum(delta);
            temperature-=move;
            unit.temperature+=move;
            unit.markDirty();
        }
    }

    private int tickProcess() {
        // Residual heat can dissipate even after a power cut. Tripping never consumes the charge.
        if (kind==STIRRED_REACTOR && recipe().controlled) {
            int target=recipe().temperature;
            if ((!enabled || tripped || state==POWER || (module("controller") && world.isBlockPowered(pos)))
                    && temperature>target && time%10==0) temperature=Math.max(target,temperature-2);
            if (tripped) return temperature>target+2 ? COOLING : OVERHEAT;
        }
        if (!enabled) return STOP;
        if (tripped) return TRIPPED;
        if (module("controller") && world.isBlockPowered(pos)) return REDSTONE;
        if (kind==BATTERY_RACK || kind.relay()) return lastLoad>0 ? RUN : IDLE;
        if (kind==HEAT_STORE) return IDLE;
        if (kind==VACUUM_PUMP) {
            if (!spend(8)) { pressure=101; return POWER; }
            pressure=30;
            return RUN;
        }
        int issue=structureProblem();
        if (issue!=0) return issue;
        if (kind==QUARRY) {
            if (world.isBlockPowered(pos)) return REDSTONE;
            return quarry.tick(this);
        }
        if (kind==RESEARCH_LAB) return research();
        if (!unlocked()) return LOCKED;
        if (kind==PUMPJACK && OilField.remaining(world,pos)<recipe().output.amount) return DRY;
        if (!programmed()) return CARD;
        Run r=recipe();
        if (kind==LAB_BENCH) return studying()?study(r):analyse(r);
        for (int i=0;i<3+r.extraCount();i++) {
            int input=Programs.inputSlot(i);
            if (r.order!=null && r.order.source(input)!=null &&
                    (origins[input]==null || !ready(input,r.ingredient(input)))) {
                progress=0;
                return time<routeUntil?routeError:AWAIT_FREIGHT;
            }
            if (!ready(input,r.ingredient(input))) {
                progress=0;
                return INPUT;
            }
        }
        FluidStack fluid=feed.getFluid();
        if (r.feed!=null && (fluid==null || fluid.getFluid()!=r.feed.getFluid() || fluid.amount<r.feed.amount)) {
            progress=0;
            return FLUID;
        }
        if (r.cofeed!=null && (aux.getFluid()==null || aux.getFluid().getFluid()!=r.cofeed.getFluid()
                || aux.getFluidAmount()<r.cofeed.amount)) {
            progress=0;
            return COFEED;
        }
        if (r.pressure<101 && !(kind==POLYCONDENSER ? ReactorStructure.pumping(world,pos,facing()) : vacuum))
            return VACUUM;
        if (wear>=8000 || (wear>0 && module("lubricant"))) {
            if (!module("lubricant")) return SERVICE;
            inventory.extractItem(4,1,false);
            wear=0;
            remainingOil=16000;
        }
        // Allow a worn reactor to be serviced with the mesh removed.
        if (!ready(4,r.requiredModule)) return kind.organicReactor()?CATALYST:MESH;
        int generated=yieldFE();
        if (generated>capacity()-energy) return FULL;
        if (!fits(2,r.result) || !fits(3,r.byproduct)) return FULL;
        if (r.output!=null && out.getCapacity()-out.getFluidAmount()<r.output.amount) return FULL;
        if (kind.organicReactor() && !room(out,r.output)) return FULL;
        // An osmosis batch computes the concentrate tag from its incoming salt content.
        if (r.secondary!=null && !"osmosis".equals(r.operation) && !room(side,r.secondary)) return FULL;
        // The compressor takes in ambient air. All other positive-pressure recipes
        // draw from a physically separate regulator, never from a reagent port.
        boolean pneumatic=r.pressure>101 && kind!=COMPRESSOR;
        TileRegulator air=pneumatic?regulator():null;
        if (pneumatic && (air==null || air.amount()==0)) return NO_AIR;
        if (pressure!=r.pressure) {
            int diff=r.pressure-pressure;
            boolean boost=pressure>=400 && diff>0;
            int rise=kind==COMPRESSOR?5:boost?4:10;
            if (pressure<400 && diff>0) rise=Math.min(rise,400-pressure);
            int step=Math.max(-25,Math.min(diff,rise));
            if (step>0 && r.pressure>101) {
                int volume=step*(boost?2:1);
                if (pneumatic && air.amount()<volume) return NO_AIR;
                if (!spend(kind==COMPRESSOR?24:boost?24:12)) return POWER;
                if (pneumatic) air.use(volume);
            }
            pressure+=step;
            return PRESSURE;
        }
        if (r.temperature>0) {
            int target=r.temperature;
            if (kind==DISTILLER) target=Math.max(target,PlantPhysics.boiling(pressure));
            int diff=target-temperature;
            // A reactor jacket holds a two-sided temperature band, even after a hotter recipe.
            boolean chilling=kind.organicReactor()?diff<0:target<290;
            // Before starting, normalize any residual heat from another recipe. During the
            // reaction the automatic jacket needs a controller. Otherwise the operator pauses.
            boolean manual=r.controlled && progress>0 && !module("controller");
            if (chilling ? diff<-2 && !manual : diff>2) {
                if (!spend(Math.max(8,r.cost))) return POWER;
                int inertia = Lining.find(slot(4)).heatCapacity + PlantPhysics.coolant(fluid)/1000;
                int step=Math.max(2,(chilling?42:90)/inertia);
                temperature+=Integer.signum(diff)*Math.min(Math.abs(diff),step);
                return HEAT;
            }
        }
        Batch batch=new Batch(r);
        if (!batch.prepare(r,fluid,temperature)) return COMPOSITION;
        if (batch.water>aux.getFluidAmount()) return WATER;
        if (!room(out,batch.main) || !room(side,batch.side)) return FULL;
        int steps=Math.min(workRate(),Math.max(1,duration()-progress));
        // Seal losses scale with work, including when a speed module is installed.
        int bleed=pneumatic?((progress+steps+19)/20-(progress+19)/20)*(r.pressure>400?4:2):0;
        if (bleed>0 && air.amount()<bleed) return NO_AIR;
        if (!spend(workCost()*steps)) return POWER;
        if (bleed>0) air.use(bleed);
        if (r.controlled && progress+steps<duration()) {
            temperature+=2*((progress+steps)/20-progress/20);
            if (temperature>=r.temperature+TRIP_DELTA) {
                tripped=true;
                progress=0;
                markDirty();
                com.example.examplemod.health.Injuries.vent(world,pos,"echo_lattice".equals(r.key));
                return COOLING;
            }
        }
        progress+=steps;
        if (progress>=duration()) {
            if (kind==PUMPJACK && !OilField.draw(world,pos,r.output.amount)) return DRY;
            for (int i=0;i<3+r.extraCount();i++) {
                int input=Programs.inputSlot(i);
                // The stencil is checked like any other input, but stays in the third feed slot.
                if (i!=2 || !r.reusableStencil) consume(input,r.ingredient(input));
            }
            if (r.feed!=null) feed.drain(r.feed.amount,true);
            if (r.cofeed!=null) aux.drain(r.cofeed.amount,true);
            if (batch.water>0) aux.drain(batch.water,true);
            if (!batch.first.isEmpty()) inventory.insertItem(2,batch.first,false);
            if (!batch.second.isEmpty()) inventory.insertItem(3,batch.second,false);
            if (batch.main!=null) out.fill(batch.main,true);
            if (batch.side!=null) side.fill(batch.side,true);
            if (r.order!=null) ResearchData.get(world).record(r.order);
            energy+=generated;
            if (pneumatic || kind==COMPRESSOR) pressure=101;
            if (kind!=ASSEMBLY_LINE) {
                int corrosion=PlantPhysics.corrosion(fluid);
                int strain=kind.generator() ? 1 : r.cost>0 ? 2 : 0;
                wear+=corrosion/Lining.find(slot(4)).durability+(remainingOil>0 ? 0 : strain);
                remainingOil=Math.max(0,remainingOil-r.ticks);
            }
            temperature=Math.max(60,Math.min(2000,temperature+r.enthalpy));
            LabNotebook.record(slot(5),kind.id+" / "+r.key+" / "+temperature+" K, "+pressure+" kPa");
            progress=0;
        }
        return RUN;
    }

    private int research() {
        Technology tech=Technology.TREE[index];
        ResearchData ledger=ResearchData.get(world);
        if (ledger.done(tech)) {
            progress=0;
            return DISCOVERED;
        }
        if (!ledger.canStudy(tech)) return PREREQUISITE;
        for (int i=0;i<tech.packs;i++) if (!Technology.accepts(i,slot(i))) return PACKS;
        if (!spend(tech.fe)) return POWER;
        if (++progress>=tech.ticks) {
            // All labs tick on the same server thread. Recheck before taking the final set.
            if (ledger.completeSet(tech)) {
                for (int i=0;i<tech.packs;i++) inventory.extractItem(i,1,false);
            }
            progress=0;
            if (ledger.done(tech)) return DISCOVERED;
        }
        return RUN;
    }

    // Samples, instruments and reference fluids are reusable. Progress belongs to this
    // specific sample/template combination and resets when any of them moves.
    private int study(Run r) {
        ItemStack card=slot(5);
        if (AssemblyPlan.tier(card)>=AssemblyPlan.MAX_TIER) return RESEARCHED;
        if (r.tier!=AssemblyPlan.tier(card)+1 || !ready(0,r.first) || !ready(1,r.second)) {
            progress=0;
            return STUDY;
        }
        if (r.feed!=null) {
            FluidStack sample=feed.getFluid();
            if (sample==null || sample.getFluid()!=r.feed.getFluid() || sample.amount<r.feed.amount) {
                progress=0;
                return SAMPLE_FLUID;
            }
            if ("filtrate".equals(r.operation) && !new Blend(sample).standardFiltrate()) {
                progress=0;
                return FILTRATE;
            }
        }
        if (!spend(r.cost)) return POWER;
        if (++progress>=r.ticks) {
            ItemStack updated=card.copy();
            if (AssemblyPlan.advance(updated,r.tier)) inventory.setStackInSlot(5,updated);
            progress=0;
        }
        return RUN;
    }

    private int analyse(Run r) {
        if (measured) return LOGGED;
        if (!ready(1,r.second) || !(slot(5).getItem() instanceof LabNotebook)) return SAMPLE;
        FluidStack liquid=feed.getFluid();
        pressure=PlantPhysics.pressure(liquid,temperature,CAPACITY);
        String result=Analysis.measure(r.key,slot(0),liquid,temperature,pressure);
        if (result==null) { progress=0; return SAMPLE; }
        if (!spend(r.cost)) return POWER;
        if (++progress>=r.ticks) {
            LabNotebook.record(slot(5),r.key+" / "+result+(liquid!=null && liquid.getFluid()==Substance.SOLUTION.fluid()
                    ? " / "+new Blend(liquid).summary() : ""));
            inventory.setStackInSlot(5,slot(5).copy());
            measured=true;
            progress=0;
        }
        return RUN;
    }

    private boolean supportsSorter() {
        return kind==WASHER || kind==VIBRATING_SCREEN || kind==FLOTATION_CELL;
    }

    private boolean sorting() { return supportsSorter() && module("optical_sorter"); }

    public int workCost() {
        int base=recipe().cost;
        if (sorting()) return (base*3+1)/2;
        return kind.acceptsProcessor() && module("sealed_drive") ? (3*base+3)/4 : base;
    }

    public int workRate() {
        return kind.acceptsProcessor() && module("process_controller") ? 2 : 1;
    }

    public int duration() {
        Run r=recipe();
        if (sorting() || (kind==MAGNETIC_SEPARATOR && module("neodymium_magnet"))) return Math.max(1,r.ticks/2);
        boolean catalyst=module("catalyst") && (kind==CHEMICAL_REACTOR || kind==AUTOCLAVE);
        return catalyst ? Math.max(1,r.ticks*2/3) : r.ticks;
    }
    boolean spend(int fe) {
        if (energy<fe) return false;
        energy-=fe;
        return true;
    }
    private boolean fits(int i,ItemStack s) { return s.isEmpty() || inventory.insertItem(i,s.copy(),true).isEmpty(); }
    private boolean room(ModFluidTank tank,FluidStack s) { return s==null || tank.fill(s,false)==s.amount; }
    private void consume(int slot,ItemStack s) { if (!s.isEmpty()) inventory.extractItem(slot,s.getCount(),false); }

    private IEnergyStorage power(EnumFacing face) {
        if (kind.passive()) return null;
        if (kind==BATTERY_RACK) return storage;
        if (kind.generator()) return send;
        if (!kind.relay()) return receive;
        if (face==facing()) return send;
        return face==facing().getOpposite()?receive:null;
    }

    public final class Port implements IEnergyStorage {
        private final boolean in, output;
        Port(boolean in,boolean output) { this.in=in; this.output=output; }
        public boolean canReceive() { return in; }
        public boolean canExtract() { return output; }
        public int getEnergyStored() { return energy; }
        public int getMaxEnergyStored() { return capacity(); }
        private TilePlant owner() { return TilePlant.this; }
        public boolean sameUnit(Port other) { return owner()==other.owner(); }
        public int voltage() { return kind==TRANSFORMER ? 240 : 48; }
        public boolean ac() { return kind==ALTERNATOR || kind==TRANSFORMER; }
        public boolean acceptsAC() { return kind==RECTIFIER || kind==TRANSFORMER; }
        @Override public int receiveEnergy(int n,boolean test) {
            if ((!enabled && kind!=QUARRY) || !in || tripped || n<=0) return 0;
            int take=Math.min(kind==QUARRY?Quarry.cost(9,2):256,Math.min(n,capacity()-energy));
            if (take>0 && !test) {
                energy+=take;
                load+=take;
                markDirty();
            }
            return take;
        }
        @Override public int extractEnergy(int n,boolean test) {
            if (!enabled || !output || tripped || n<=0) return 0;
            int give=Math.min(256,Math.min(n,energy));
            if (kind==FUSE_BOX && give>128) {
                if (!test) { tripped=true; markDirty(); }
                return test ? give : 0;
            }
            int loss=(kind==TRANSFORMER || kind==RECTIFIER) ? (give+31)/32 : 0;
            give=Math.max(0,Math.min(give,energy-loss));
            if (give>0 && !test) {
                energy-=give+loss;
                load+=give;
                markDirty();
            }
            return give;
        }
    }

    @Override public boolean hasCapability(Capability<?> cap, EnumFacing f) {
        if (cap==CapabilityEnergy.ENERGY) return power(f)!=null;
        if (cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return true;
        if (cap==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return port(f)!=null;
        return super.hasCapability(cap,f);
    }
    @Override public <T> T getCapability(Capability<T> cap, EnumFacing f) {
        if (cap==CapabilityEnergy.ENERGY) return CapabilityEnergy.ENERGY.cast(power(f));
        if (cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(automation);
        if (cap==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(port(f));
        return super.getCapability(cap,f);
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("Plant",kind.id);
        if (kind.mechanicalDrive()) tag.setInteger("DriveTick",driveTick);
        if (kind==QUARRY) quarry.save(tag);
        if (kind==SERIES_WORKS) for (int i=0;i<2;i++)
            if (!slot(i).isEmpty() && origins[i]!=null) tag.setLong("Origin"+i,origins[i].toLong());
        tag.setString("Mode",recipe().key);
        tag.setInteger("Progress",progress);
        if (kind==RESEARCH_LAB) {
            labWork[index]=progress;
            for (Technology tech:Technology.TREE) tag.setInteger(tech.key(),labWork[tech.ordinal()]);
        }
        tag.setInteger("Energy",energy);
        tag.setInteger("Temp",temperature);
        tag.setInteger("Pressure",pressure);
        tag.setInteger("InletK",inletK);
        tag.setInteger("Wear",wear);
        tag.setInteger("Oil",remainingOil);
        tag.setBoolean("Disabled",!enabled);
        tag.setBoolean("Tripped",tripped);
        tag.setTag("Inventory",inventory.serializeNBT());
        tag.setTag("Feed",feed.writeToNBT(new NBTTagCompound()));
        tag.setTag("Output",out.writeToNBT(new NBTTagCompound()));
        tag.setTag("Side",side.writeToNBT(new NBTTagCompound()));
        tag.setTag("Aux",aux.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (Plant p:Plant.values()) if (p.id.equals(tag.getString("Plant"))) kind=p;
        if (kind.mechanicalDrive()) driveTick=tag.getInteger("DriveTick")&255;
        resizeInventory();
        if (kind==QUARRY) quarry.load(tag);
        if (tag.hasKey("Inventory",10)) {
            // Forge restores Size before reading slot numbers. Older lines saved only six slots.
            NBTTagCompound saved=tag.getCompoundTag("Inventory").copy();
            saved.setInteger("Size",slotCount());
            inventory.deserializeNBT(saved);
        }
        if (kind==SERIES_WORKS) for (int i=0;i<2;i++)
            origins[i]=!slot(i).isEmpty() && tag.hasKey("Origin"+i,4)?BlockPos.fromLong(tag.getLong("Origin"+i)):null;
        feed.readFromNBT(tag.getCompoundTag("Feed"));
        out.readFromNBT(tag.getCompoundTag("Output"));
        side.readFromNBT(tag.getCompoundTag("Side"));
        aux.readFromNBT(tag.getCompoundTag("Aux"));
        index=0;
        boolean known=false;
        for (Run r:Programs.list(kind)) if (r.key.equals(tag.getString("Mode"))) {
            index=Programs.list(kind).indexOf(r);
            known=true;
            break;
        }
        if (kind==LAB_BENCH) {
            if (index>=Programs.manualCount(kind)) index=0;
            known=recipe().key.equals(tag.getString("Mode"));
        }
        progress=known && programmed()?Math.max(0,Math.min(duration()-1,tag.getInteger("Progress"))):0;
        if (kind==RESEARCH_LAB) {
            for (Technology tech:Technology.TREE)
                labWork[tech.ordinal()]=Math.max(0,Math.min(tech.ticks-1,tag.getInteger(tech.key())));
            progress=labWork[index];
        }
        energy=Math.max(0,Math.min(capacity(),tag.getInteger("Energy")));
        temperature=Math.min(2000,Math.max(60,tag.getInteger("Temp")));
        pressure=Math.min(1600,Math.max(10,tag.getInteger("Pressure")));
        inletK=tag.hasKey("InletK")?Math.max(293,Math.min(573,tag.getInteger("InletK"))):573;
        wear=Math.max(0,tag.getInteger("Wear"));
        remainingOil=Math.max(0,tag.getInteger("Oil"));
        enabled=!tag.getBoolean("Disabled");
        tripped=tag.getBoolean("Tripped");
    }

    @Override public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag=super.getUpdateTag();
        tag.setString("Plant",kind.id);
        if (kind.mechanicalDrive()) tag.setInteger("DriveTick",driveTick);
        tag.setBoolean("Active",active);
        if (kind.windowed()) {
            tag.setInteger("VisualMode",index);
            tag.setInteger("VisualTick",progress);
            tag.setBoolean("Reacting",reacting);
            tag.setBoolean("Charged",charged);
        }
        return tag;
    }
    @Override public void handleUpdateTag(NBTTagCompound tag) {
        for (Plant p:Plant.values()) if (p.id.equals(tag.getString("Plant"))) kind=p;
        if (kind.mechanicalDrive()) driveTick=tag.getInteger("DriveTick")&255;
        resizeInventory();
        active=tag.getBoolean("Active");
        if (kind.windowed()) {
            index=tag.getInteger("VisualMode");
            progress=tag.getInteger("VisualTick");
            reacting=tag.getBoolean("Reacting");
            charged=tag.getBoolean("Charged");
        }
    }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos,0,getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager m, SPacketUpdateTileEntity p) { handleUpdateTag(p.getNbtCompound()); }
}
