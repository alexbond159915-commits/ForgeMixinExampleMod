package com.example.examplemod.workshop;

import com.example.examplemod.init.ModBlocks;
import com.example.examplemod.init.ModItems;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Ordered, count-aware process sheets shared by the GUI, hoppers and server. */
public final class WorkshopRecipes {
    private static final Map<Machine, List<Process>> TABLE = new EnumMap<>(Machine.class);

    private WorkshopRecipes() {}

    public static void register() {
        TABLE.clear();
        for (Machine kind : Machine.values()) TABLE.put(kind, new ArrayList<>());

        add(Machine.MILL, 80, 24, new ItemStack(ModItems.IRON_PLATE), new ItemStack(Items.IRON_INGOT));
        add(Machine.MILL, 60, 24, new ItemStack(ModItems.COPPER_PLATE), new ItemStack(ModItems.COPPER_INGOT));
        add(Machine.DRAWER, 80, 16, new ItemStack(ModItems.COPPER_WIRE, 4), new ItemStack(ModItems.COPPER_INGOT));
        add(Machine.ASSEMBLER, 60, 24, new ItemStack(ModItems.COIL),
                new ItemStack(ModItems.COPPER_WIRE, 4), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.PAPER));
        add(Machine.ASSEMBLER, 120, 32, new ItemStack(ModItems.ELECTRIC_MOTOR),
                new ItemStack(ModItems.COIL, 2), new ItemStack(ModItems.BEARING, 2), new ItemStack(ModItems.IRON_PLATE, 2));
        add(Machine.ASSEMBLER, 80, 24, new ItemStack(ModItems.IMPELLER),
                new ItemStack(ModItems.COPPER_PLATE, 2), new ItemStack(Items.IRON_INGOT), new ItemStack(ModItems.BEARING));
        add(Machine.ASSEMBLER, 160, 40, new ItemStack(ModBlocks.WATER_PUMP),
                new ItemStack(ModItems.IMPELLER), new ItemStack(ModItems.ELECTRIC_MOTOR), new ItemStack(ModItems.MACHINE_FRAME));
        add(Machine.ASSEMBLER, 200, 40, new ItemStack(ModBlocks.CAPACITOR_BANK),
                new ItemStack(ModItems.COPPER_PLATE, 8), new ItemStack(Items.PAPER, 8), new ItemStack(ModItems.MACHINE_FRAME));
        add(Machine.ASSEMBLER, 60, 16, new ItemStack(ModBlocks.POWER_CABLE, 8),
                new ItemStack(ModItems.COPPER_WIRE, 4), new ItemStack(Items.PAPER, 2), new ItemStack(Items.SLIME_BALL));
        add(Machine.ASSEMBLER, 100, 24, new ItemStack(ModBlocks.FLUID_TANK),
                new ItemStack(ModItems.IRON_PLATE, 4), new ItemStack(ModItems.COPPER_PLATE), new ItemStack(ModItems.MACHINE_FRAME));
    }

    private static void add(Machine kind, int ticks, int fe, ItemStack result, ItemStack... ingredients) {
        TABLE.get(kind).add(new Process(result, ticks, fe, ingredients));
    }

    public static int count(Machine kind) {
        return TABLE.get(kind).size();
    }

    public static Process get(Machine kind, int index) {
        List<Process> recipes = TABLE.get(kind);
        return recipes.isEmpty() ? null : recipes.get(index >= 0 && index < recipes.size() ? index : 0);
    }

    public static final class Process {
        public final ItemStack output;
        public final ItemStack[] inputs;
        public final int ticks, fe;

        private Process(ItemStack output, int ticks, int fe, ItemStack[] inputs) {
            this.output = output;
            this.inputs = inputs;
            this.ticks = ticks;
            this.fe = fe;
        }

        public boolean accepts(int slot, ItemStack stack) {
            return slot >= 0 && slot < inputs.length && !stack.isEmpty()
                    && ItemStack.areItemsEqual(inputs[slot], stack)
                    && ItemStack.areItemStackTagsEqual(inputs[slot], stack);
        }

        public boolean ready(ItemStackHandler inventory) {
            for (int i = 0; i < inputs.length; i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!accepts(i, stack) || stack.getCount() < inputs[i].getCount()) return false;
            }
            return true;
        }
    }
}
