package com.example.examplemod.tileentity;

import com.example.examplemod.block.BlockSteamEngine;
import com.example.examplemod.init.MachineSounds;
import com.example.examplemod.fluid.DirectionalFluidHandler;
import com.example.examplemod.fluid.IFluidProvider;
import com.example.examplemod.fluid.IFluidReceiver;
import com.example.examplemod.fluid.ModFluidTank;
import com.example.examplemod.fluid.ModFluids;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerConcatenate;

/**
 * Simplified implementation of the smallest HBM steam-engine principle:
 * consume steam, produce spent/condensed fluid, generate power, and spin
 * a rotor while working.
 */
public class TileEntitySteamEngine
        extends TileEntity
        implements ITickable, IFluidReceiver, IFluidProvider
{
    private static final int STEAM_CAPACITY = 2000;
    private static final int CONDENSATE_CAPACITY = 20;

    private static final int STEAM_PER_OPERATION = 100;
    private static final int CONDENSATE_PER_OPERATION = 1;
    private static final int RAW_ENERGY_PER_OPERATION = 200;
    private static final double EFFICIENCY = 0.85D;

    private static final int ENERGY_PER_OPERATION =
            (int) (RAW_ENERGY_PER_OPERATION * EFFICIENCY);

    private static final int ENERGY_CAPACITY = 1000000;
    private static final int ENERGY_MAX_EXTRACT = 10000;

    // Degrees per tick. The rear port accepts two 100 mB strokes per tick.
    private static final float MAX_SPEED = 36F;

    private final ModFluidTank steamTank =
            new ModFluidTank(
                    this,
                    STEAM_CAPACITY,
                    ModFluids.STEAM.getForgeFluid()
            );

    private final ModFluidTank condensateTank =
            new ModFluidTank(
                    this,
                    CONDENSATE_CAPACITY,
                    ModFluids.CONDENSATE.getForgeFluid()
            );

    // Independent rear sockets for steam and condensate.
    private final DirectionalFluidHandler steamHandler =
            new DirectionalFluidHandler(
                    steamTank,
                    true,
                    false
            );

    private final DirectionalFluidHandler condensateHandler =
            new DirectionalFluidHandler(
                    condensateTank,
                    false,
                    true
            );

    private final IFluidHandler allFluidHandler =
            new FluidHandlerConcatenate(
                    steamHandler,
                    condensateHandler
            );

    /*
     * FE buffer is deliberately output-only for now.
     */
    private final OutputEnergyStorage energyStorage =
            new OutputEnergyStorage(
                    ENERGY_CAPACITY,
                    ENERGY_MAX_EXTRACT
            );

    public float rotor;
    public float lastRotor;

    /*
     * The TESR draws the flywheel and linkage across the full 2x2x3 structure.
     * Make sure Forge does not cull the renderer when the controller
     * alone is outside the camera frustum.
     */
    @net.minecraftforge.fml.relauncher.SideOnly(
            net.minecraftforge.fml.relauncher.Side.CLIENT)
    @Override
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox()
    {
        return new net.minecraft.util.math.AxisAlignedBB(
                pos.add(-3, -1, -3),
                pos.add(3, 4, 3)
        );
    }

    private boolean energyChanged;
    private int bearingWear;
    private int lubricated;

    public int bearingWear() { return bearingWear; }
    public boolean lubricate() {
        if (bearingWear==0 && lubricated>0) return false;
        bearingWear=0;
        lubricated=64000;
        markDirty();
        return true;
    }
    private float speed;
    private float flow;
    private float phaseCorrection;
    private int correctionTicks;

    // Existing pre-redesign multiblocks get the new ports on first server tick.
    private boolean portLayoutChecked;

    private void markAssembledCasingModels()
    {
        EnumFacing facing = getFacing();
        for (int depth = 0; depth < 3; depth++)
        {
            for (int height = 0; height < 2; height++)
            {
                for (int width = 0; width < 2; width++)
                {
                    net.minecraft.util.math.BlockPos part =
                            BlockSteamEngine.getStructurePos(
                                    pos, facing, width, height, depth);
                    if (!world.isBlockLoaded(part))
                    {
                        continue;
                    }
                    IBlockState partState = world.getBlockState(part);
                    if (partState.getBlock() ==
                            com.example.examplemod.init.ModBlocks.STEAM_ENGINE_CASING
                            && !partState.getValue(
                                    com.example.examplemod.block.BlockSteamEngineCasing.ASSEMBLED))
                    {
                        world.setBlockState(part, partState.withProperty(
                                com.example.examplemod.block.BlockSteamEngineCasing.ASSEMBLED,
                                true), 2);
                    }
                }
            }
        }
    }

    @Override
    public void update()
    {
        if (world == null)
        {
            return;
        }

        if (world.isRemote)
        {
            lastRotor = rotor;

            // Integrate locally even between packets. Never reverse to chase
            // an old packet when the crank crosses zero.
            float step = speed;
            if (correctionTicks > 0)
            {
                step += phaseCorrection;
                correctionTicks--;
            }
            rotor = (rotor + Math.max(0F, step)) % 360F;
            return;
        }

        // Existing worlds can contain casings saved before ASSEMBLED metadata
        // existed. Convert only known machine casings; leave loose blocks alone.
        if ((world.getTotalWorldTime() % 40L) == 0L)
        {
            markAssembledCasingModels();
        }

        if (!portLayoutChecked)
        {
            portLayoutChecked = true;
            upgradeLegacyPorts();
        }

        int availableOperations =
                steamTank.getFluidAmount()
                        / STEAM_PER_OPERATION;

        int outputSpace =
                (CONDENSATE_CAPACITY
                        - condensateTank.getFluidAmount())
                        / CONDENSATE_PER_OPERATION;

        int energySpace =
                (energyStorage.getMaxEnergyStored()
                        - energyStorage.getEnergyStored())
                        / ENERGY_PER_OPERATION;

        int operations =
                Math.min(
                        availableOperations,
                        Math.min(
                                outputSpace,
                                energySpace
                        )
                );

        boolean running = operations > 0;

        if (running)
        {
            int steamAmount =
                    operations * STEAM_PER_OPERATION;

            steamTank.drain(
                    new FluidStack(
                            ModFluids.STEAM.getForgeFluid(),
                            steamAmount
                    ),
                    true
            );

            condensateTank.fill(
                    new FluidStack(
                            ModFluids.CONDENSATE.getForgeFluid(),
                            operations
                    ),
                    true
            );

            energyStorage.addEnergy(
                    operations * ENERGY_PER_OPERATION
            );
        }

        if (operations>0) {
            bearingWear=Math.min(100000,bearingWear+Math.max(0,operations-lubricated));
            lubricated=Math.max(0,lubricated-operations);
        }
        updateFlywheel(operations);
        // Power can still leave the buffer after the drive stops.
        if (energyChanged && world.getTotalWorldTime() % 10L == 0L) syncDrive();
    }

    private void syncDrive()
    {
        energyChanged = false;
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    private void updateFlywheel(int operations)
    {
        if (operations == 0 && speed == 0F && flow == 0F) return;
        // A boiler delivers one stroke every other tick. Average real work
        // (including the gaps) rather than counting consecutive active ticks.
        flow += 0.125F * (operations - flow);
        if (flow < 0.001F) flow = 0F;
        float target = MAX_SPEED * (float) Math.sqrt(Math.min(1F, flow / 2F));
        // Mild bearing drag after prolonged running. Legacy FE and fluid ratios are unchanged.
        if (bearingWear>50000) target*=1F-(bearingWear-50000)/500000F;
        boolean starting = speed == 0F;
        speed += MathHelper.clamp(target - speed, -0.8F, 1.5F);
        if (speed < 0.01F) speed = 0F;

        lastRotor = rotor;
        rotor = (rotor + speed) % 360F;
        if (rotor < lastRotor && flow > 0.1F)
        {
            MachineSounds.play(this, MachineSounds.EXHAUST, 0.45F, 0.78F + 0.42F * speed / MAX_SPEED);
        }
        markDirty();
        // Send the start and the very last stop, even between sync intervals.
        if (starting || speed == 0F || world.getTotalWorldTime() % 4L == 0L)
        {
            syncDrive();
        }
    }

    /**
     * Migrate the old front/side ports to the one-sided rear panel.
     * Reconfiguration is guarded: replacing an old port must not trigger
     * the normal full-machine break callbacks or duplicate item drops.
     * Storage, rotor state and FE buffer stay on this controller.
     */
    private void upgradeLegacyPorts()
    {
        final EnumFacing front = getFacing();
        com.example.examplemod.block.SteamEngineStructure.reconfigure(
                world, pos, new Runnable()
                {
                    @Override
                    public void run()
                    {
                        for (int depth = 0; depth < 3; depth++)
                        {
                            for (int height = 0; height < 2; height++)
                            {
                                for (int width = 0; width < 2; width++)
                                {
                                    if (width == 0 && height == 0 && depth == 0)
                                    {
                                        continue;
                                    }

                                    net.minecraft.util.math.BlockPos part =
                                            BlockSteamEngine.getStructurePos(
                                                    pos, front, width, height, depth);
                                    if (!world.isBlockLoaded(part))
                                    {
                                        continue;
                                    }

                                    IBlockState current = world.getBlockState(part);
                                    net.minecraft.block.Block block = current.getBlock();

                                    if (block != com.example.examplemod.init.ModBlocks.STEAM_ENGINE_CASING
                                            && block != com.example.examplemod.init.ModBlocks.STEAM_ENGINE_POWER_PORT
                                            && block != com.example.examplemod.init.ModBlocks.STEAM_ENGINE_FLUID_PORT)
                                    {
                                        // Do not overwrite non-engine blocks.
                                        continue;
                                    }

                                    IBlockState expected;
                                    if (depth == 2 && width == 1 && height == 1)
                                    {
                                        expected = com.example.examplemod.init.ModBlocks
                                                .STEAM_ENGINE_POWER_PORT.getDefaultState()
                                                .withProperty(
                                                        com.example.examplemod.block.BlockSteamEnginePowerPort.FACING,
                                                        front);
                                    }
                                    else if (depth == 2 && width == 0)
                                    {
                                        expected = com.example.examplemod.init.ModBlocks
                                                .STEAM_ENGINE_FLUID_PORT.getDefaultState()
                                                .withProperty(
                                                        com.example.examplemod.block.BlockSteamEngineFluidPort.FACING,
                                                        front)
                                                .withProperty(
                                                        com.example.examplemod.block.BlockSteamEngineFluidPort.OUTPUT,
                                                        height == 0);
                                    }
                                    else
                                    {
                                        expected = com.example.examplemod.init.ModBlocks
                                                .STEAM_ENGINE_CASING.getDefaultState()
                                                .withProperty(
                                                        com.example.examplemod.block.BlockSteamEngineCasing.ASSEMBLED,
                                                        true);
                                    }

                                    if (!current.equals(expected))
                                    {
                                        world.setBlockState(part, expected, 3);
                                    }
                                }
                            }
                        }
                    }
                });
    }

    @Override
    public IFluidHandler getFluidReceiver()
    {
        return steamHandler;
    }

    @Override
    public IFluidHandler getFluidProvider()
    {
        return condensateHandler;
    }

    @Override
    public int getFluidPressure()
    {
        /*
         * Both IFluidReceiver and IFluidProvider define this default
         * method, so the machine must resolve the interface conflict
         * explicitly. Pressure 0 is the normal base network channel.
         */
        return 0;
    }

    @Override
    public int getFluidPriority()
    {
        /*
         * Resolve the same Java 8 default-method conflict for priority.
         */
        return 0;
    }

    @Override
    public int getFluidInputRate()
    {
        return 200;
    }

    @Override
    public int getFluidOutputRate()
    {
        return 200;
    }

    public ModFluidTank getSteamTank()
    {
        return steamTank;
    }

    public ModFluidTank getCondensateTank()
    {
        return condensateTank;
    }

    public int getEnergyStored()
    {
        return energyStorage.getEnergyStored();
    }

    public int getMaxEnergyStored()
    {
        return energyStorage.getMaxEnergyStored();
    }

    public EnumFacing getFacing()
    {
        if (world == null)
        {
            return EnumFacing.NORTH;
        }

        return world
                .getBlockState(pos)
                .getValue(
                        BlockSteamEngine.FACING
                );
    }

    public static boolean isSteamInputSide(
            TileEntitySteamEngine engine,
            EnumFacing side)
    {
        return engine.getFacing().getOpposite() == side;
    }

    public static boolean isCondensateOutputSide(
            TileEntitySteamEngine engine,
            EnumFacing side)
    {
        return engine.getFacing().getOpposite() == side;
    }

    @Override
    public boolean hasCapability(
            Capability<?> capability,
            EnumFacing facing)
    {
        if (capability ==
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
        {
            // All physical pipe hookups now live on the rear ports.
            // Keep un-sided access for internal tools and compatibility.
            return facing == null;
        }

        /*
         * The energy capability is intentionally exposed to the
         * dedicated structural power port instead of the core block.
         */
        if (capability == CapabilityEnergy.ENERGY)
        {
            return facing == null;
        }

        return super.hasCapability(
                capability,
                facing
        );
    }

    @Override
    public <T> T getCapability(
            Capability<T> capability,
            EnumFacing facing)
    {
        if (capability ==
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
        {
            if (facing == null)
            {
                return CapabilityFluidHandler
                        .FLUID_HANDLER_CAPABILITY
                        .cast(allFluidHandler);
            }

        }

        if (capability == CapabilityEnergy.ENERGY
                && facing == null)
        {
            return CapabilityEnergy.ENERGY.cast(
                    energyStorage
            );
        }

        return super.getCapability(
                capability,
                facing
        );
    }

    private boolean isFluidSide(EnumFacing side)
    {
        return isSteamInputSide(this, side)
                || isCondensateOutputSide(this, side);
    }

    @Override
    public NBTTagCompound writeToNBT(
            NBTTagCompound compound)
    {
        super.writeToNBT(compound);

        // Separate NBT compounds: the old code overwrote steam with condensate.
        compound.setTag("SteamTank",
                steamTank.writeToNBTWithPressure(new NBTTagCompound()));
        compound.setTag("CondensateTank",
                condensateTank.writeToNBTWithPressure(new NBTTagCompound()));
        energyStorage.writeToNBTCustom(compound);

        compound.setFloat("Rotor", rotor);
        // Keep the legacy speed key for existing saves.
        compound.setFloat("Acceleration", speed);
        compound.setFloat("SteamFlow", flow);
        compound.setInteger("BearingWear",bearingWear);
        compound.setInteger("Lubrication",lubricated);
        return compound;
    }

    @Override
    public void readFromNBT(
            NBTTagCompound compound)
    {
        super.readFromNBT(compound);

        if (compound.hasKey("SteamTank", 10))
        {
            steamTank.readFromNBTWithPressure(
                    compound.getCompoundTag("SteamTank"));
        }
        if (compound.hasKey("CondensateTank", 10))
        {
            condensateTank.readFromNBTWithPressure(
                    compound.getCompoundTag("CondensateTank"));
        }
        else
        {
            // Legacy saves stored only one tank in root NBT. The last
            // write was condensate; preserve it when possible.
            condensateTank.readFromNBTWithPressure(compound);
        }
        energyStorage.readFromNBTCustom(compound);

        lastRotor = rotor = compound.getFloat("Rotor");
        speed = MathHelper.clamp(compound.getFloat("Acceleration"), 0F, MAX_SPEED);
        flow = Math.max(0F, compound.getFloat("SteamFlow"));
        bearingWear = Math.max(0,Math.min(100000,compound.getInteger("BearingWear")));
        lubricated = Math.max(0,Math.min(64000,compound.getInteger("Lubrication")));
        correctionTicks = 0;
    }

    @Override
    public NBTTagCompound getUpdateTag()
    {
        // Initial chunk load includes the speed, even when joining mid-turn.
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket()
    {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Rotor", rotor);
        tag.setFloat("Speed", speed);
        energyStorage.writeToNBTCustom(tag);
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet)
    {
        NBTTagCompound tag = packet.getNbtCompound();
        if (tag.hasKey("Energy")) energyStorage.readFromNBTCustom(tag);
        speed = MathHelper.clamp(tag.getFloat("Speed"), 0F, MAX_SPEED);
        float error = (tag.getFloat("Rotor") - rotor + 540F) % 360F - 180F;
        // Spread phase error over frames. At rest allow a small final
        // forward movement only, never an extra lap on a delayed stop.
        correctionTicks = 4;
        phaseCorrection = speed == 0F ? MathHelper.clamp(error, 0F, 4F) / 4F
                : MathHelper.clamp(error / 4F, -speed * 0.4F, 6F);
    }

    private final class OutputEnergyStorage
            extends EnergyStorage
    {
        private OutputEnergyStorage(
                int capacity,
                int maxExtract)
        {
            super(
                    capacity,
                    0,
                    maxExtract
            );
        }

        @Override
        public int extractEnergy(int amount, boolean simulate)
        {
            if (amount <= 0) return 0;
            int sent = super.extractEnergy(amount, simulate);
            if (!simulate && sent > 0)
            {
                energyChanged = true;
                markDirty();
            }
            return sent;
        }

        @Override
        public int receiveEnergy(
                int maxReceive,
                boolean simulate)
        {
            return 0;
        }

        @Override
        public boolean canReceive()
        {
            return false;
        }

        private void addEnergy(int amount)
        {
            energy += Math.min(capacity - energy, Math.max(0, amount));
            energyChanged = true;
        }

        private void writeToNBTCustom(
                NBTTagCompound compound)
        {
            compound.setInteger(
                    "Energy",
                    energy
            );
        }

        private void readFromNBTCustom(
                NBTTagCompound compound)
        {
            energy =
                    Math.max(
                            0,
                            Math.min(
                                    capacity,
                                    compound.getInteger("Energy")
                            )
                    );
        }
    }
}
