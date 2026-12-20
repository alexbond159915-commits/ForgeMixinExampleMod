package com.example.examplemod.tileentity;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.fluid.DirectionalFluidHandler;
import com.example.examplemod.fluid.ModFluidTank;
import com.example.examplemod.fluid.ModFluids;
import com.example.examplemod.workshop.Machine;
import com.example.examplemod.init.MachineSounds;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import com.example.examplemod.workshop.WorkshopRecipes;
import com.example.examplemod.workshop.WorkshopRecipes.Process;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

public final class TileEntityWorkshop extends TileEntity implements ITickable {
    public static final int OUTPUT = 3;
    public static final int IDLE = 0, RUN = 1, STOP = 2, MISSING = 3, FULL = 4,
            LOW_POWER = 5, DRY = 6, COLD = 7, NO_FUEL = 8, NO_SOURCE = 9, NEED_CONDENSATE = 10;
    public static final int HEAT_MAX = 200, PUMP_TICKS = 20, PUMP_FE = 8;
    // 20 mB in, 19 mB out. Small, intermittent returns stay in the inlet tank.
    public static final int CONDENSER_INPUT = 20, CONDENSER_OUTPUT = 19, CONDENSER_TICKS = 10;
    private Machine kind;
    private Buffer power;
    public static final int WIND_TICKS = 20, DYNAMO_FE = 6;
    private int program, progress, heat, fuel, status;
    private int wind, previousWind;
    private int panel, soundDelay;
    private boolean enabled = true;

    public final ModFluidTank water = new ModFluidTank(this, 8000, FluidRegistry.WATER);
    public final ModFluidTank condensate = new ModFluidTank(this, 2000, ModFluids.CONDENSATE.getForgeFluid());
    public final ModFluidTank steam = new ModFluidTank(this, 8000, ModFluids.STEAM.getForgeFluid());
    private final DirectionalFluidHandler feed = new DirectionalFluidHandler(water, true, false);
    private final DirectionalFluidHandler returned = new DirectionalFluidHandler(condensate, true, false);
    private final DirectionalFluidHandler vapor = new DirectionalFluidHandler(steam, false, true);
    private final DirectionalFluidHandler pumped = new DirectionalFluidHandler(water, false, true);

    public final ItemStackHandler inventory = new ItemStackHandler(4) {
        @Override protected void onContentsChanged(int slot) { markDirty(); }
    };

    // Automation may supply inputs or remove finished items, never the reverse.
    private final IItemHandler automation = new IItemHandler() {
        @Override public int getSlots() { return inventory.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return accepts(slot, stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return accepts(slot, stack) ? inventory.insertItem(slot, stack, simulate) : stack;
        }
        @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
            return slot == OUTPUT ? inventory.extractItem(slot, count, simulate) : ItemStack.EMPTY;
        }
    };

    // Forge constructs a tile with the zero-argument constructor before readFromNBT.
    public TileEntityWorkshop() { this(Machine.BOILER); }

    public TileEntityWorkshop(Machine kind) {
        this.kind = kind;
        this.power = new Buffer(kind);
    }

    public Machine kind() { return kind; }
    public int wind() { return wind; }

    /** At most one turn per second. A full buffer resists further cranking. */
    public boolean crank() {
        if (world == null || world.isRemote || kind != Machine.DYNAMO || !enabled || wind > 0
                || energy() + DYNAMO_FE > kind.capacity) return false;
        wind = WIND_TICKS;
        markDirty();
        syncPanel();
        MachineSounds.play(this, MachineSounds.CRANK, 0.52F, 1F);
        return true;
    }

    public float crankAngle(float partialTicks) {
        float remaining = previousWind + (wind - previousWind) * partialTicks;
        return 360F * (1F - remaining / WIND_TICKS);
    }

    public int panel() { return panel; }

    public int energy() { return power.getEnergyStored(); }
    public int program() { return program; }
    public int progress() { return progress; }
    public int heat() { return heat; }
    public int fuel() { return fuel; }
    public int status() { return status; }
    public boolean enabled() { return enabled; }
    public IFluidHandler waterInput() { return feed; }
    public IFluidHandler condensateInput() { return returned; }
    public IFluidHandler waterOutput() { return pumped; }

    private final class Buffer extends EnergyStorage {
        Buffer(Machine machine) {
            super(machine.capacity, machine == Machine.DYNAMO ? 0 : 256,
                    machine == Machine.BANK || machine == Machine.DYNAMO ? 256 : 0);
        }

        void restore(int value) { energy = Math.max(0, Math.min(capacity, value)); }

        boolean generate(int amount) {
            if (capacity - energy < amount) return false;
            energy += amount;
            markDirty();
            return true;
        }

        boolean spend(int amount) {
            if (energy < amount) return false;
            energy -= amount;
            markDirty();
            return true;
        }

        @Override public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !enabled) return 0;
            int accepted = super.receiveEnergy(amount, simulate);
            if (!simulate && accepted > 0) markDirty();
            return accepted;
        }

        @Override public int extractEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !enabled) return 0;
            int sent = super.extractEnergy(amount, simulate);
            if (!simulate && sent > 0) markDirty();
            return sent;
        }
    }

    public boolean accepts(int slot, ItemStack stack) {
        if (slot < 0 || slot >= kind.inputs || stack.isEmpty()) return false;
        if (kind == Machine.BOILER) {
            return TileEntityFurnace.getItemBurnTime(stack) > 0 && !stack.getItem().hasContainerItem(stack);
        }
        return WorkshopRecipes.get(kind, program).accepts(slot, stack);
    }

    public void toggle() {
        enabled = !enabled;
        markDirty();
    }

    public boolean changeProgram(int direction) {
        if (!kind.processesItems() || (direction != 1 && direction != -1)) return false;
        for (int i = 0; i < kind.inputs; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) return false;
        }
        program = Math.floorMod(program + direction, WorkshopRecipes.count(kind));
        progress = 0;
        markDirty();
        return true;
    }

    @Override public void update() {
        if (world == null) return;
        if (world.isRemote) {
            previousWind = wind;
            if (wind > 0) wind--;
            // Retry on approach or after a resource reload. The loop itself
            // follows the synchronized running state on every sound tick.
            if (kind == Machine.PUMP && panel != 0 && soundDelay-- <= 0) {
                ExampleMod.PROXY.ensurePumpSound(this);
                soundDelay = 9;
            }
            return;
        }
        if (kind == Machine.BOILER) status = tickBoiler();
        else if (kind == Machine.DYNAMO) {
            if (wind > 0) {
                wind--;
                if (enabled && power.generate(DYNAMO_FE)) status = RUN;
                else status = enabled ? FULL : STOP;
                markDirty();
            } else status = enabled ? IDLE : STOP;
        }
        else if (!enabled) status = STOP;
        else if (kind == Machine.PUMP) status = tickPump();
        else if (kind == Machine.CONDENSER) status = tickCondenser();
        else if (kind.processesItems()) status = tickProcess();
        else status = IDLE;

        if (kind == Machine.DYNAMO) return;
        int next = status == RUN ? 1 : 0;
        if (kind == Machine.BANK) {
            next = (energy() * 8 + kind.capacity - 1) / kind.capacity;
        } else if (kind == Machine.BOILER) {
            next = fuel > 0 ? 1 : 0;
        }
        if (next != panel) {
            panel = next;
            syncPanel();
        }
        if (kind == Machine.PUMP || kind == Machine.CONDENSER) return;
        if (soundDelay > 0) soundDelay--;
        if (status == RUN && soundDelay == 0) {
            soundDelay = MachineSounds.work(this);
        }
    }

    // One packet on a successful crank or a visible change, never per frame.
    private void syncPanel() {
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    private int tickProcess() {
        Process recipe = WorkshopRecipes.get(kind, program);
        if (!recipe.ready(inventory)) {
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            return MISSING;
        }
        // Reserve space before spending FE. All mutations run on the server thread.
        if (!inventory.insertItem(OUTPUT, recipe.output.copy(), true).isEmpty()) return FULL;
        if (!power.spend(recipe.fe)) return LOW_POWER;
        if (++progress >= recipe.ticks) {
            for (int i = 0; i < recipe.inputs.length; i++) {
                inventory.extractItem(i, recipe.inputs[i].getCount(), false);
            }
            inventory.insertItem(OUTPUT, recipe.output.copy(), false);
            progress = 0;
        }
        return RUN;
    }

    private int tickBoiler() {
        // Match the existing engine's expansion ratio: 1 mB liquid -> 100 mB steam.
        // Return water goes first. A full steam drum prevents another ignition.
        ModFluidTank source = condensate.getFluidAmount() > 0 ? condensate : water;
        boolean dry = source.getFluidAmount() == 0;
        boolean full = steam.getCapacity() - steam.getFluidAmount() < 100;
        boolean demand = enabled && !dry && !full;
        if (demand && fuel == 0 && accepts(0, inventory.getStackInSlot(0))) {
            fuel = TileEntityFurnace.getItemBurnTime(inventory.extractItem(0, 1, false));
        }
        boolean burning = fuel > 0;
        if (burning) {
            // Already ignited solid fuel keeps burning even if the feed is shut off.
            fuel--;
            heat = Math.min(HEAT_MAX, heat + 1);
            markDirty();
        } else if (heat > 0 && world.getTotalWorldTime() % 4 == 0) {
            heat--;
            markDirty();
        }
        if (!enabled) return STOP;
        if (dry) return DRY;
        if (full) return FULL;
        if (!burning) return NO_FUEL;
        if (heat < HEAT_MAX) return COLD;
        if (++progress == 2) {
            source.drain(1, true);
            steam.fill(new FluidStack(ModFluids.STEAM.getForgeFluid(), 100), true);
            progress = 0;
        }
        return RUN;
    }

    private boolean waterSource(BlockPos p) {
        if (!world.isBlockLoaded(p)) return false;
        IBlockState state = world.getBlockState(p);
        return state.getBlock() == Blocks.WATER && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    private boolean hasIntake() {
        BlockPos p = pos.down();
        if (!waterSource(p)) return false;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            EnumFacing next = side.rotateY();
            if (waterSource(p.offset(side)) && waterSource(p.offset(next))
                    && waterSource(p.offset(side).offset(next))) return true;
        }
        return false;
    }

    private int tickPump() {
        if (water.getCapacity() - water.getFluidAmount() < 250) return FULL;
        if (!hasIntake()) return NO_SOURCE;
        if (!power.spend(PUMP_FE)) return LOW_POWER;
        if (++progress >= PUMP_TICKS) {
            water.fill(new FluidStack(FluidRegistry.WATER, 250), true);
            progress = 0;
        }
        return RUN;
    }

    private int tickCondenser() {
        if (condensate.getFluidAmount() < CONDENSER_INPUT) return NEED_CONDENSATE;
        if (water.getCapacity() - water.getFluidAmount() < CONDENSER_OUTPUT) return FULL;

        if (++progress >= CONDENSER_TICKS) {
            // Reserve the entire output before consuming anything. Both
            // ports are one-way and only the server can commit a batch.
            FluidStack result = new FluidStack(FluidRegistry.WATER, CONDENSER_OUTPUT);
            if (water.fill(result, false) != CONDENSER_OUTPUT) {
                progress = CONDENSER_TICKS - 1;
                return FULL;
            }
            condensate.drain(CONDENSER_INPUT, true);
            water.fill(result, true);
            progress = 0;
            if (world instanceof WorldServer && world.isAirBlock(pos.up())) {
                // In 1.12 a count of zero sends ONE particle with an explicit
                // velocity, instead of a random spray. At most two per second.
                ((WorldServer) world).spawnParticle(EnumParticleTypes.CLOUD,
                        pos.getX() + 0.5D, pos.getY() + 1.035D, pos.getZ() + 0.5D,
                        0, 0D, 0.045D, 0D, 1D);
            }
        }
        markDirty();
        return RUN;
    }

    private IFluidHandler fluidPort(EnumFacing face) {
        if (kind == Machine.CONDENSER) {
            if (face == null || face == EnumFacing.UP) return null;
            return face == EnumFacing.DOWN ? pumped : returned;
        }
        if (kind == Machine.PUMP) return face == EnumFacing.DOWN ? null : pumped;
        if (kind != Machine.BOILER) return null;
        if (face == EnumFacing.UP) return vapor;
        if (face == EnumFacing.DOWN) return returned;
        return feed;
    }

    @Override public boolean hasCapability(Capability<?> cap, EnumFacing side) {
        if (cap == CapabilityEnergy.ENERGY) return kind.capacity > 0;
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return kind.inputs > 0;
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return fluidPort(side) != null;
        return super.hasCapability(cap, side);
    }

    @Override public <T> T getCapability(Capability<T> cap, EnumFacing side) {
        if (cap == CapabilityEnergy.ENERGY && kind.capacity > 0)
            return CapabilityEnergy.ENERGY.cast(power);
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && kind.inputs > 0)
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(automation);
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && fluidPort(side) != null)
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluidPort(side));
        return super.getCapability(cap, side);
    }

    @Override public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        tag.setString("Machine", kind.id);
        tag.setInteger("Wind", wind);
        tag.setInteger("Panel", panel);
        return tag;
    }

    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = new NBTTagCompound();
        if (kind == Machine.DYNAMO) tag.setInteger("Wind", wind);
        else tag.setInteger("Panel", panel);
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }

    @Override public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        // A visual update must not reinitialize the inventory or FE buffer.
        readPanel(packet.getNbtCompound());
    }

    private void readPanel(NBTTagCompound tag) {
        previousWind = wind = Math.max(0, Math.min(WIND_TICKS, tag.getInteger("Wind")));
        panel = Math.max(0, Math.min(8, tag.getInteger("Panel")));
        if (kind == Machine.PUMP && panel == 0) soundDelay = 0;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("Machine", kind.id);
        tag.setBoolean("Disabled", !enabled);
        tag.setInteger("Energy", energy());
        tag.setInteger("Program", program);
        if (kind == Machine.DYNAMO) {
            tag.setInteger("Wind", wind);
        }
        tag.setInteger("Progress", progress);
        if (kind.inputs > 0) tag.setTag("Inventory", inventory.serializeNBT());
        if (kind == Machine.BOILER || kind == Machine.PUMP || kind == Machine.CONDENSER)
            tag.setTag("Water", water.writeToNBT(new NBTTagCompound()));
        if (kind == Machine.BOILER || kind == Machine.CONDENSER)
            tag.setTag("Return", condensate.writeToNBT(new NBTTagCompound()));
        if (kind == Machine.BOILER) {
            tag.setTag("Steam", steam.writeToNBT(new NBTTagCompound()));
            tag.setInteger("Heat", heat);
            tag.setInteger("Fuel", fuel);
        }
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (Machine m : Machine.values()) {
            if (m.id.equals(tag.getString("Machine"))) kind = m;
        }
        enabled = !tag.getBoolean("Disabled");
        power = new Buffer(kind);
        power.restore(tag.getInteger("Energy"));
        readPanel(tag);
        program = Math.max(0, tag.getInteger("Program"));
        if (kind.processesItems() && program >= WorkshopRecipes.count(kind)) program = 0;
        int duration = kind.processesItems() ? WorkshopRecipes.get(kind, program).ticks
                : kind == Machine.PUMP ? PUMP_TICKS
                : kind == Machine.CONDENSER ? CONDENSER_TICKS : 2;
        progress = Math.max(0, Math.min(duration - 1, tag.getInteger("Progress")));
        // Old assembly programs 3..6 moved to the template machine.
        // Leave the actual stacks in place for manual retrieval.
        if (kind == Machine.ASSEMBLER && tag.getInteger("Program") != program) progress = 0;
        if (kind.inputs > 0 && tag.hasKey("Inventory", 10)) inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        if (kind == Machine.BOILER || kind == Machine.PUMP || kind == Machine.CONDENSER)
            water.readFromNBT(tag.getCompoundTag("Water"));
        if (kind == Machine.BOILER || kind == Machine.CONDENSER)
            condensate.readFromNBT(tag.getCompoundTag("Return"));
        if (kind == Machine.BOILER) {
            steam.readFromNBT(tag.getCompoundTag("Steam"));
            heat = Math.max(0, Math.min(HEAT_MAX, tag.getInteger("Heat")));
            fuel = Math.max(0, tag.getInteger("Fuel"));
        }
    }
}
