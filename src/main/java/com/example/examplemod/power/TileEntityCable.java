package com.example.examplemod.power;

import net.minecraft.tileentity.TileEntity;

/** A loaded grid node. Wires carry no persistent energy or neighbour references. */
public final class TileEntityCable extends TileEntity {
    private int voltage=48, loss, temperature=293;

    void updateLoss(int volts,int lost,int count) {
        voltage=volts;
        loss=lost;
        int target=293 + Math.min(120, lost*12/Math.max(1,count));
        temperature+=Integer.signum(target-temperature);
    }

    public int voltage() { return voltage; }
    public int loss() { return loss; }
    public int kelvin() { return temperature; }
}
