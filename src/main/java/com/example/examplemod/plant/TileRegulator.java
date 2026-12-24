package com.example.examplemod.plant;

import com.example.examplemod.fluid.DirectionalFluidHandler;
import com.example.examplemod.fluid.ModFluidTank;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** A dedicated pneumatic port. Its contents stay in this block when a controller is removed. */
public final class TileRegulator extends TileEntity {
    public static final int CAPACITY=4000;
    private final ModFluidTank tank=new ModFluidTank(this,CAPACITY,Substance.COMPRESSED_AIR.fluid());
    private final IFluidHandler input=new DirectionalFluidHandler(tank,true,false);

    public int amount() { return tank.getFluidAmount(); }
    void use(int amount) { tank.drain(amount,true); }

    @Override public boolean hasCapability(Capability<?> cap,EnumFacing face) {
        return cap==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(cap,face);
    }

    @Override public <T> T getCapability(Capability<T> cap,EnumFacing face) {
        if (cap==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(input);
        return super.getCapability(cap,face);
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Air",tank.writeToNBT(new NBTTagCompound()));
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag.getCompoundTag("Air"));
        if (tank.getFluid()!=null && !tank.canFillFluidType(tank.getFluid())) tank.setFluid(null);
        if (amount()>CAPACITY) tank.drain(amount()-CAPACITY,true);
    }
}
