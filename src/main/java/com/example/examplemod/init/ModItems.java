package com.example.examplemod.init;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import com.example.examplemod.item.ItemBlockBase;
import com.example.examplemod.item.ItemFluidIdentifier;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class ModItems
{
    public static final List<Item> ALL_ITEMS =
            new ArrayList<Item>();

    public static final Item FLYWHEEL =
            new ItemBase("flywheel", ExampleMod.MACHINES_TAB);

    public static final Item FLUID_IDENTIFIER =
            new ItemFluidIdentifier();

    public static final Item RAW_IRON =
            new ItemBase("raw_iron", ExampleMod.CREATIVE_TAB);

    public static final Item RAW_COPPER =
            new ItemBase("raw_copper", ExampleMod.CREATIVE_TAB);

    public static final Item COPPER_INGOT =
            new ItemBase("copper_ingot", ExampleMod.CREATIVE_TAB);

    public static final Item WITHERITE =
            new ItemBase("witherite", ExampleMod.CREATIVE_TAB);

    public static final Item FERRITE_MAGNET =
            new ItemBase("ferrite_magnet", ExampleMod.CREATIVE_TAB);

    public static final Item FERRITE_MAGNET_BLANK =
            new ItemBase("ferrite_magnet_blank", ExampleMod.CREATIVE_TAB);

    public static final Item IRON_PLATE = new ItemBase("iron_plate", ExampleMod.MACHINES_TAB);
    public static final Item COPPER_PLATE = new ItemBase("copper_plate", ExampleMod.MACHINES_TAB);
    public static final Item COPPER_WIRE = new ItemBase("copper_wire", ExampleMod.MACHINES_TAB);
    public static final Item COIL = new ItemBase("coil", ExampleMod.MACHINES_TAB);
    public static final Item ELECTRIC_MOTOR = new ItemBase("electric_motor", ExampleMod.MACHINES_TAB);
    public static final Item MACHINE_FRAME = new ItemBase("machine_frame", ExampleMod.MACHINES_TAB);
    public static final Item IRON_GEAR = new ItemBase("iron_gear", ExampleMod.MACHINES_TAB);
    public static final Item IMPELLER = new ItemBase("impeller", ExampleMod.MACHINES_TAB);
    public static final Item BEARING = new ItemBase("bearing", ExampleMod.MACHINES_TAB);

    static { com.example.examplemod.plant.Parts.register(); }

    // ItemBlock representations of registered blocks.

    private ModItems()
    {
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event)
    {
        for (Block block : ModBlocks.ALL_BLOCKS)
        {
            ItemBlockBase itemBlock = new ItemBlockBase(block);
            event.getRegistry().register(itemBlock);
        }

        for (Item item : ALL_ITEMS)
        {
            event.getRegistry().register(item);
        }
    }
}
