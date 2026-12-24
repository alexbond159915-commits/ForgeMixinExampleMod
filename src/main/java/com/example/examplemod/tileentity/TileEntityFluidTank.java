package com.example.examplemod.tileentity;

import com.example.examplemod.fluid.DirectionalFluidHandler;
import com.example.examplemod.init.MachineSounds;
import com.example.examplemod.fluid.IFluidIdentifierTarget;
import net.minecraft.block.state.IBlockState;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import com.example.examplemod.fluid.IFluidProvider;
import com.example.examplemod.fluid.IFluidReceiver;
import com.example.examplemod.fluid.ModFluidTank;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Filterable 16-bucket storage. Pipe valves do not restrict hand-held containers. */
public class TileEntityFluidTank
        extends TileEntity
        implements IFluidProvider, IFluidReceiver, IFluidIdentifierTarget
{
    private final ModFluidTank tank =
            new ModFluidTank(
                    this,
                    16000,
                    null
            );

    // Existing saves default to bidirectional access. A manual bucket still
    // operates the tank directly when its pipe valves are shut.
    private final IFluidHandler inlet = new DirectionalFluidHandler(tank, true, false);
    private final IFluidHandler outlet = new DirectionalFluidHandler(tank, false, true);
    private int mode;

    public int getMode() { return mode; }

    public void cycleMode() {
        mode = (mode + 1) % 4;
        MachineSounds.play(this, MachineSounds.VALVE, 0.36F, 1F);
        syncSettings();
    }

    private IFluidHandler pipeHandler() {
        switch (mode) {
            case 1: return inlet;
            case 2: return outlet;
            case 3: return null;
            default: return tank;
        }
    }

    private void syncSettings() {
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        handleUpdateTag(packet.getNbtCompound());
        world.markBlockRangeForRenderUpdate(pos.add(-1, -1, -1), pos.add(1, 1, 1));
    }

    @Override
    public IFluidHandler getFluidProvider()
    {
        return (mode == 0 || mode == 2) ? outlet : null;
    }

    @Override
    public IFluidHandler getFluidReceiver()
    {
        return (mode == 0 || mode == 1) ? inlet : null;
    }

    @Override
    public int getFluidPressure()
    {
        return 0;
    }

    @Override
    public int getFluidPriority()
    {
        return 0;
    }

    @Override
    public int getFluidOutputRate()
    {
        return 500;
    }

    @Override
    public int getFluidInputRate()
    {
        return 500;
    }

    @Override
    public Fluid getIdentifiedFluid()
    {
        Fluid identified = tank.getAllowedFluid();

        if (identified != null)
        {
            return identified;
        }

        if (tank.getFluid() != null
                && tank.getFluid().amount > 0)
        {
            return tank.getFluid().getFluid();
        }

        return null;
    }

    @Override
    public boolean setIdentifiedFluid(Fluid fluid)
    {
        if (!tank.setAllowedFluid(fluid)) return false;
        syncSettings();
        return true;
    }

    public ModFluidTank getTank()
    {
        return tank;
    }

    @Override
    public boolean hasCapability(
            Capability<?> capability,
            EnumFacing facing)
    {
        if (capability ==
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
        {
            return pipeHandler() != null;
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
            IFluidHandler handler = pipeHandler();
            return handler == null ? null : CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(handler);
        }

        return super.getCapability(
                capability,
                facing
        );
    }

    @Override
    public NBTTagCompound writeToNBT(
            NBTTagCompound nbt)
    {
        super.writeToNBT(nbt);

        nbt.setInteger("PipeMode", mode);
        tank.writeToNBTWithPressure(nbt);

        return nbt;
    }

    @Override
    public void readFromNBT(
            NBTTagCompound nbt)
    {
        super.readFromNBT(nbt);

        mode = nbt.getInteger("PipeMode") & 3;
        // An update can explicitly remove an old filter while the tank is empty.
        tank.readFromNBTWithPressure(nbt);
        if (!nbt.hasKey("IdentifiedFluid") && tank.getAllowedFluid() != null) {
            tank.setAllowedFluid(null);
        }
    }
}
