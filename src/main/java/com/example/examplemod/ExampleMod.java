package com.example.examplemod;

import com.example.examplemod.client.GuiHandler;
import com.example.examplemod.power.TileEntityCable;
import com.example.examplemod.tileentity.TileEntityWorkshop;
import com.example.examplemod.workshop.WorkshopRecipes;
import com.example.examplemod.network.PacketFluidIdentifierSelection;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import com.example.examplemod.fluid.ModFluids;
import com.example.examplemod.init.ModItems;
import com.example.examplemod.tileentity.TileEntityMuffleFurnace;
import com.example.examplemod.tileentity.TileEntitySteamEngine;
import com.example.examplemod.tileentity.TileEntitySteamEnginePowerPort;
import com.example.examplemod.tileentity.TileEntitySteamEngineFluidPort;
import com.example.examplemod.fluid.TileEntityFluidPipe;
import com.example.examplemod.tileentity.TileEntityFluidTank;
import com.example.examplemod.world.CopperOreWorldGenerator;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import com.example.examplemod.recipe.MuffleFurnaceRecipes;
import com.example.examplemod.init.ModBlocks;

import org.apache.logging.log4j.Logger;

@Mod(
        modid = ExampleMod.MODID,
        name = ExampleMod.NAME,
        version = ExampleMod.VERSION
)
public class ExampleMod
{
    public static final String MODID = "examplemod";
    public static final String NAME = "Example Mod";
    public static final String VERSION = "1.0";

    public static final int GUI_MUFFLE_FURNACE = 1;
    public static final int GUI_TANK = 2;
    public static final int GUI_WORKSHOP = 3;
    public static final int GUI_PLANT = 4;
    public static final int GUI_PLAN = 5;
    public static final int GUI_SOLDER = 6;
    public static final int GUI_CARE = 7;

    public static final SimpleNetworkWrapper NETWORK =
            NetworkRegistry.INSTANCE.newSimpleChannel(MODID);

    @Mod.Instance(MODID)
    public static ExampleMod INSTANCE;

    @SidedProxy(
            clientSide = "com.example.examplemod.client.ClientProxy",
            serverSide = "com.example.examplemod.CommonProxy"
    )
    public static CommonProxy PROXY;

    public static final CreativeTabs CREATIVE_TAB =
            new CreativeTabs("examplemod")
            {
                @Override
                public ItemStack createIcon()
                {
                    return new ItemStack(ModItems.RAW_COPPER);
                }
            };

    public static final CreativeTabs MACHINES_TAB =
            new CreativeTabs("examplemod.machines")
            {
                @Override
                public ItemStack createIcon()
                {
                    return new ItemStack(ModItems.FLYWHEEL);
                }
            };

    private static Logger logger;

    /*
     * Forge's Universal Bucket must be enabled before fluid/bucket
     * registration begins. Static initialization guarantees that timing.
     */
    static
    {
        FluidRegistry.enableUniversalBucket();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event)
    {
        logger = event.getModLog();

        NETWORK.registerMessage(
                PacketFluidIdentifierSelection.Handler.class,
                PacketFluidIdentifierSelection.class,
                0,
                Side.SERVER
        );

        PROXY.preInit(event);

        ModFluids.registerFluids();
        com.example.examplemod.plant.Substance.register();
        GameRegistry.registerTileEntity(com.example.examplemod.plant.TilePlant.class, new ResourceLocation(MODID, "process_unit"));
        GameRegistry.registerTileEntity(com.example.examplemod.plant.TileRegulator.class, new ResourceLocation(MODID, "air_regulator"));
        GameRegistry.registerTileEntity(com.example.examplemod.pcb.TileSolderBench.class, new ResourceLocation(MODID, "solder_bench"));
        GameRegistry.registerTileEntity(com.example.examplemod.logistics.TileBelt.class, new ResourceLocation(MODID, "belt"));
        GameRegistry.registerWorldGenerator(new com.example.examplemod.plant.Geology(), 1);

        GameRegistry.registerTileEntity(
                TileEntityMuffleFurnace.class,
                new ResourceLocation(MODID, "muffle_furnace")
        );

        GameRegistry.registerTileEntity(
                TileEntityFluidPipe.class,
                new ResourceLocation(MODID, "fluid_pipe")
        );

        GameRegistry.registerTileEntity(
                TileEntityFluidTank.class,
                new ResourceLocation(MODID, "fluid_tank")
        );

        GameRegistry.registerTileEntity(
                TileEntitySteamEngine.class,
                new ResourceLocation(MODID, "steam_engine")
        );

        GameRegistry.registerTileEntity(
                TileEntitySteamEnginePowerPort.class,
                new ResourceLocation(MODID, "steam_engine_power_port")
        );

        GameRegistry.registerTileEntity(
                TileEntitySteamEngineFluidPort.class,
                new ResourceLocation(MODID, "steam_engine_fluid_port")
        );

        GameRegistry.registerTileEntity(TileEntityWorkshop.class, new ResourceLocation(MODID, "workshop"));
        GameRegistry.registerTileEntity(TileEntityCable.class, new ResourceLocation(MODID, "power_cable"));

        GameRegistry.registerWorldGenerator(
                new CopperOreWorldGenerator(),
                0
        );

        NetworkRegistry.INSTANCE.registerGuiHandler(
                this,
                new GuiHandler()
        );
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event)
    {
        logger.info(
                "DIRT BLOCK >> {}",
                Blocks.DIRT.getRegistryName()
        );

        MuffleFurnaceRecipes.registerRecipes();
        WorkshopRecipes.register();
        com.example.examplemod.plant.Programs.register();
        // Raw iron drops before the first iron-bearing muffle furnace is craftable.
        GameRegistry.addSmelting(ModItems.RAW_IRON, new ItemStack(Items.IRON_INGOT), 0.7F);

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "muffle_furnace"),
                null,
                new ItemStack(ModBlocks.MUFFLE_FURNACE),
                "KJK",
                "K K",
                "JJJ",
                'K', Blocks.STONE,
                'J', Items.IRON_INGOT
        );

        // Steam engine casing: 2x3 rectangle of copper ingots.
        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "steam_engine_casing_vertical"),
                null,
                new ItemStack(ModBlocks.STEAM_ENGINE_CASING),
                "MM",
                "MM",
                "MM",
                'M', ModItems.COPPER_INGOT
        );

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "steam_engine"),
                null,
                new ItemStack(ModBlocks.STEAM_ENGINE),
                "MMM",
                "MFM",
                "III",
                'M', ModBlocks.STEAM_ENGINE_CASING,
                'F', ModItems.FLYWHEEL,
                'I', ModItems.COPPER_INGOT
        );

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "fluid_duct"),
                null,
                new ItemStack(ModBlocks.FLUID_DUCT, 8),
                "III",
                "   ",
                "III",
                'I', Items.IRON_INGOT
        );

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "fluid_pipe"),
                null,
                new ItemStack(ModBlocks.FLUID_PIPE, 8),
                "I I",
                " I ",
                "I I",
                'I', Items.IRON_INGOT
        );

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "fluid_tank"),
                null,
                new ItemStack(ModBlocks.FLUID_TANK),
                "III",
                "I I",
                "III",
                'I', Items.IRON_INGOT
        );

        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "steam_engine_casing_horizontal"),
                null,
                new ItemStack(ModBlocks.STEAM_ENGINE_CASING),
                "MMM",
                "MMM",
                'M', ModItems.COPPER_INGOT
        );

        // HBM-style universal fluid identifier.
        GameRegistry.addShapedRecipe(
                new ResourceLocation(MODID, "fluid_identifier"),
                null,
                new ItemStack(ModItems.FLUID_IDENTIFIER),
                " I ",
                "RGR",
                " I ",
                'I', Items.IRON_INGOT,
                'R', Items.REDSTONE,
                'G', Blocks.GLASS
        );
    }
}
