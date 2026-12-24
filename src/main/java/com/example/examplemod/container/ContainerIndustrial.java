package com.example.examplemod.container;

import com.example.examplemod.fluid.ModFluidTank;
import com.example.examplemod.tileentity.TileEntityFluidTank;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import com.example.examplemod.workshop.Machine;
import com.example.examplemod.workshop.WorkshopRecipes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.items.SlotItemHandler;

import java.util.Arrays;

/** The server owns the inventory and valves. Window properties are signed 16-bit values. */
public final class ContainerIndustrial extends Container {
    public static final int AMOUNT = 0, TYPE = 1, FILTER = 2, MODE = 3, POWER = 4,
            PROGRAM = 5, TIME = 6, STATE = 7, ENABLED = 8, RETURN = 9, STEAM = 10,
            HEAT = 11, FUEL = 12, TEMP = 13, FIELDS = 14;
    private final TileEntity target;
    private final TileEntityFluidTank tank;
    private final TileEntityWorkshop machine;
    private final int[] values = new int[FIELDS];
    private final int[] last = new int[2 * FIELDS];
    private final int slots;

    public ContainerIndustrial(InventoryPlayer player, TileEntity target) {
        this.target = target;
        tank = target instanceof TileEntityFluidTank ? (TileEntityFluidTank) target : null;
        machine = target instanceof TileEntityWorkshop ? (TileEntityWorkshop) target : null;
        Arrays.fill(last, -1);
        if (machine != null) {
            Machine kind = machine.kind();
            for (int i = 0; i < kind.inputs; i++) {
                final int index = i;
                int x = kind == Machine.BOILER ? 18 : (kind.inputs == 1 ? 56 : 30 + 26 * i);
                addSlotToContainer(new SlotItemHandler(machine.inventory, i, x, 56) {
                    @Override public boolean isItemValid(ItemStack stack) {
                        if (kind.processesItems() && machine.getWorld().isRemote)
                            return WorkshopRecipes.get(kind, values[PROGRAM]).accepts(index, stack);
                        return machine.accepts(index, stack);
                    }
                    @Override public void onSlotChanged() { if (!machine.getWorld().isRemote) machine.markDirty(); }
                });
            }
            if (kind.processesItems()) {
                addSlotToContainer(new SlotItemHandler(machine.inventory, TileEntityWorkshop.OUTPUT, 166, 56) {
                    @Override public boolean isItemValid(ItemStack stack) { return false; }
                    @Override public void onSlotChanged() { if (!machine.getWorld().isRemote) machine.markDirty(); }
                });
            }
        }
        slots = inventorySlots.size();
        for (int i = 0; i < 36; i++) {
            addSlotToContainer(new Slot(player, (i + 9) % 36, 27 + 18 * (i % 9),
                    135 + 18 * (i / 9) + (i >= 27 ? 4 : 0)));
        }
    }

    public Machine kind() { return machine == null ? null : machine.kind(); }
    public int value(int key) { return values[key]; }
    public boolean inputsEmpty() {
        for (int i = 0; i < machine.kind().inputs; i++)
            if (!machine.inventory.getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return !target.isInvalid() && player.world == target.getWorld()
                && player.world.getTileEntity(target.getPos()) == target
                && player.getDistanceSq(target.getPos().getX() + .5, target.getPos().getY() + .5,
                        target.getPos().getZ() + .5) <= 64;
    }

    @Override public boolean enchantItem(EntityPlayer player, int action) {
        if (player.world.isRemote || player.isSpectator() || !canInteractWith(player)) return false;
        if (tank != null) {
            if (action == 0) {
                tank.cycleMode();
                return true;
            }
            if (action == 1) {
                ModFluidTank t = tank.getTank();
                if (t.getAllowedFluid() != null) return t.getFluidAmount() == 0 && tank.setIdentifiedFluid(null);
                return t.getFluidAmount() > 0 && tank.setIdentifiedFluid(t.getFluid().getFluid());
            }
        } else if (machine != null) {
            if (action == 0) {
                machine.toggle();
                return true;
            }
            if (action == 1 || action == 2) return machine.changeProgram(action == 1 ? -1 : 1);
        }
        return false;
    }

    private static int fluidKey(Fluid fluid) {
        Integer id = fluid == null ? null : FluidRegistry.getRegisteredFluidIDs().get(fluid);
        return id == null ? 0 : id + 1;
    }

    private void sample() {
        if (tank != null) {
            ModFluidTank t = tank.getTank();
            values[AMOUNT] = t.getFluidAmount();
            Fluid f = t.getFluid() == null ? null : t.getFluid().getFluid();
            values[TYPE] = fluidKey(f);
            values[FILTER] = fluidKey(t.getAllowedFluid());
            values[MODE] = tank.getMode();
            values[TEMP] = f == null ? 0 : f.getTemperature(t.getFluid());
        } else {
            values[AMOUNT] = machine.water.getFluidAmount();
            values[RETURN] = machine.condensate.getFluidAmount();
            values[STEAM] = machine.steam.getFluidAmount();
            values[POWER] = machine.energy();
            values[PROGRAM] = machine.program();
            values[TIME] = kind() == Machine.DYNAMO ? machine.wind() : machine.progress();
            values[STATE] = machine.status();
            values[ENABLED] = machine.enabled() ? 1 : 0;
            values[HEAT] = machine.heat();
            values[FUEL] = machine.fuel();
        }
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (target.getWorld().isRemote || listeners.isEmpty()) return;
        sample();
        for (int i = 0; i < last.length; i++) {
            int word = (values[i / 2] >>> ((i & 1) * 16)) & 65535;
            if (last[i] == word) continue;
            for (IContainerListener listener : listeners) listener.sendWindowProperty(this, i, word);
            last[i] = word;
        }
    }

    @Override public void updateProgressBar(int id, int data) {
        if (id < 0 || id >= last.length) return;
        int shift = 16 * (id & 1);
        values[id / 2] = (values[id / 2] & ~(65535 << shift)) | ((data & 65535) << shift);
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < 0 || index >= inventorySlots.size()) return ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (!slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        boolean moved = false;
        if (index < slots) {
            moved = mergeItemStack(stack, slots, slots + 36, true);
        } else {
            for (int i = 0; i < slots && !stack.isEmpty(); i++) {
                if (inventorySlots.get(i).isItemValid(stack)) moved |= mergeItemStack(stack, i, i + 1, false);
            }
            if (!moved) {
                moved = index < slots + 27 ? mergeItemStack(stack, slots + 27, slots + 36, false)
                        : mergeItemStack(stack, slots, slots + 27, false);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
