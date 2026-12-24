package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.pcb.Circuit;
import com.example.examplemod.fluid.ModFluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.example.examplemod.plant.Plant.*;
import static com.example.examplemod.plant.Substance.*;

/** Item counts and mB are units of gameplay. Recipe keys are stable across save versions. */
public final class Programs {
    private static final Map<Plant, List<Run>> TABLE = new EnumMap<>(Plant.class);
    private Programs() {}

    // Preserve the legacy positions of the outputs (2,3) and template (5).
    public static final int LINE_INPUTS=12;
    public static int inputSlot(int index) {
        if (index<0 || index>=LINE_INPUTS) throw new IllegalArgumentException("Invalid input "+index);
        return index<2?index:index==2?4:index+3;
    }

    // One Minecraft day is 24,000 server ticks. Sleep does not advance a batch.
    public static final int HOUR=24000/24;

    public static boolean is(ItemStack stack, String name) {
        return !stack.isEmpty() && stack.getItem() == Item.getByNameOrId(ExampleMod.MODID + ":" + name);
    }

    public static ItemStack part(String text) {
        if (text.isEmpty()) return ItemStack.EMPTY;
        String[] bits = text.split("\\*");
        String id = bits[0].contains(":") ? bits[0] : ExampleMod.MODID + ":" + bits[0];
        Item item = Item.getByNameOrId(id);
        if (item == null) throw new IllegalStateException("Missing process ingredient " + id);
        return new ItemStack(item, bits.length == 1 ? 1 : Integer.parseInt(bits[1]));
    }

    public static List<Run> list(Plant p) { return TABLE.get(p); }
    // The final research modes are selected by inserting a template, never by the arrows.
    public static int manualCount(Plant p) {
        return list(p).size()-(p==LAB_BENCH ? AssemblyPlan.MAX_TIER : 0);
    }
    public static Run get(Plant p, int index) {
        List<Run> runs = list(p);
        return runs.get(index < 0 || index >= runs.size() ? 0 : index);
    }

    public static final class Run {
        public final String key;
        public final int ticks, cost;
        public final ItemStack first, second, result, byproduct;
        public ItemStack third = ItemStack.EMPTY;
        private ItemStack[] additional=new ItemStack[0];

        Run more(String... parts) {
            if (parts.length>LINE_INPUTS-3) throw new IllegalArgumentException(key);
            additional=new ItemStack[parts.length];
            for (int i=0;i<parts.length;i++) additional[i]=part(parts[i]);
            return this;
        }

        public ItemStack ingredient(int slot) {
            if (slot==0) return first;
            if (slot==1) return second;
            if (slot==4) return third;
            return slot>=6 && slot-6<additional.length ? additional[slot-6] : ItemStack.EMPTY;
        }

        public int extraCount() { return additional.length; }
        public int temperature, pressure = 101, generation, enthalpy;
        public FluidStack feed, cofeed, output, secondary;
        public ItemStack requiredModule=ItemStack.EMPTY;
        Run cofeed(Fluid f, int n) { cofeed=new FluidStack(f,n); return this; }
        Run module(String id) { requiredModule=part(id); return this; }
        public String operation = "";
        public int tier;
        public Technology requires;
        public FactoryOrder order;
        Run shipment(FactoryOrder value) { order=value; return this; }
        Run needs(Technology tech) { requires=tech; return this; }
        Run tier(int level) { tier=level; return this; }

        Run(String key, int ticks, int cost, String a, String b, String out, String side) {
            this.key = key;
            this.ticks = ticks;
            this.cost = cost;
            first = part(a);
            second = part(b);
            result = part(out);
            byproduct = part(side);
        }

        Run third(String name) { third = part(name); return this; }
        public boolean reusableStencil;
        Run stencil(String name) { reusableStencil=true; return third(name); }
        Run at(int t, int p) { temperature = t; pressure = p; return this; }
        Run input(Fluid f, int n) { feed = new FluidStack(f,n); return this; }
        Run product(Fluid f, int n) { output = new FluidStack(f,n); return this; }
        Run extra(Fluid f, int n) { secondary = new FluidStack(f,n); return this; }
        Run generate(int fe) { generation = fe; return this; }
        public boolean controlled;
        Run controlled() { controlled=true; return this; }
        Run heat(int delta) { enthalpy = delta; return this; }
        Run action(String action) { operation = action; return this; }
    }

    private static Run add(Plant plant, String key, int ticks, int cost, String a, String b, String primary, String side) {
        Run r = new Run(key, ticks, cost, a, b, primary, side);
        TABLE.get(plant).add(r);
        return r;
    }

    private static Run fluid(Plant p, String key, int ticks, int cost, Fluid in, int volume, Fluid out, int volumeOut) {
        return add(p,key,ticks,cost,"","","","").input(in,volume).product(out,volumeOut);
    }

    public static void register() {
        TABLE.clear();
        for (Plant p : Plant.values()) TABLE.put(p,new ArrayList<>());
        Fluid water = FluidRegistry.WATER, steam = ModFluids.STEAM.getForgeFluid();
        Fluid condensate = ModFluids.CONDENSATE.getForgeFluid(), solution = SOLUTION.fluid();
        for (Mineral m : Mineral.values()) {
            String id = m.id;
            add(JAW_CRUSHER,id,50,16,id,"","crushed_"+id+"*2","");
            add(BALL_MILL,id,50,18,"crushed_"+id,"","powder_"+id,"");
            Run r = add(m.separator,id,80,22,"powder_"+id+"*2","","grade_"+id+"*2","tailings");
            if (m.separator == WASHER || m.separator == FLOTATION_CELL) r.input(water,100);
        }

        add(ARC_FURNACE,"pig",90,28,"minecraft:iron_ingot*2","minecraft:coal","cast_iron*2","").at(1150,101);
        add(ARC_FURNACE,"steel",85,34,"cast_iron*2","minecraft:iron_ingot","steel_ingot*3","").at(1350,101);
        add(ARC_FURNACE,"stainless",120,45,"steel_ingot*3","ferrochrome","stainless_steel*4","").at(1500,101);
        add(ARC_FURNACE,"magnet_blank",80,24,"raw_iron","witherite","ferrite_magnet_blank","").at(850,101);
        add(ARC_FURNACE,"magnet",45,36,"ferrite_magnet_blank","copper_wire","ferrite_magnet","");
        add(ARC_FURNACE,"malachite",180,32,"grade_malachite*2","","copper_oxide*2","").at(820,101).extra(CARBON_DIOXIDE.fluid(),200);
        add(ARC_FURNACE,"chalcopyrite",280,56,"grade_chalcopyrite*2","grade_rock_quartz","copper_matte*2","tailings").at(1450,101).needs(Technology.SMELTING);
        for (String id : new String[]{"magnetite","hematite"})
            add(ARC_FURNACE,id,280,48,"grade_"+id+"*2","coke","cast_iron*3","tailings").at(1540,101).needs(Technology.DRESSING);
        add(ARC_FURNACE,"tin",260,48,"clean_cassiterite*2","coke","crude_tin*3","tailings").at(1480,101).needs(Technology.DRESSING);
        add(ARC_FURNACE,"chrome",320,72,"chromite_charge*2","coke*2","ferrochrome*2","tailings").at(1880,101).needs(Technology.SMELTING);
        add(ARC_FURNACE,"lime",70,22,"grade_calcite","","lime","").at(1080,101).extra(CARBON_DIOXIDE.fluid(),250);
        add(ARC_FURNACE,"glass",85,25,"grade_rock_quartz*2","borax","lab_glass*3","").at(1280,101);
        add(ARC_FURNACE,"ceramic",70,18,"minecraft:clay_ball*3","tailings","ceramic*3","").at(990,101);
        add(ARC_FURNACE,"silicon",360,88,"grade_rock_quartz*3","coke*2","technical_silicon*2","tailings").at(1940,101).needs(Technology.SMELTING);
        add(ARC_FURNACE,"shale",90,28,"grade_oil_shale*2","","activated_carbon","").product(SHALE_OIL.fluid(),1000).at(710,101);
        add(DRYING_CABINET,"carbon",70,12,"minecraft:coal","","activated_carbon","").at(520,101);
        add(DRYING_CABINET,"bauxite",160,22,"grade_bauxite*2","","dry_bauxite*2","").at(470,101);
        add(DRYING_CABINET,"gypsum",60,14,"gypsum","","minecraft:brick*2","").at(450,101);
        add(CENTRIFUGE,"pyrite",140,28,"grade_pyrite*2","","clean_pyrite*2","tailings");
        add(CENTRIFUGE,"salt",80,18,"grade_halite*2","","salt*3","potash_salt");
        add(WASHER,"brine",80,15,"grade_halite*2","","salt*2","calcium_salt").input(water,200);
        add(ELECTROLYZER,"aluminium",440,96,"alumina*2","bath_charge","aluminium_ingot*3","").at(1230,101).needs(Technology.SMELTING);
        add(ELECTROLYZER,"zinc",250,48,"zinc_sulfate*2","","zinc_ingot*2","leach_electrolyte").input(DISTILLED_WATER.fluid(),250).needs(Technology.SMELTING);
        add(ELECTROLYZER,"magnesium",360,80,"magnesium_salt*2","","magnesium_ingot*2","").at(1000,101).needs(Technology.REFINING);
        fluid(ELECTROLYZER,"water",180,40,DISTILLED_WATER.fluid(),100,HYDROGEN.fluid(),2000).extra(OXYGEN.fluid(),1000);
        add(CHEMICAL_REACTOR,"phosphate",65,17,"grade_apatite","sulfur","fertilizer*3","gypsum").input(water,100);
        add(CHEMICAL_REACTOR,"polymer",110,30,"activated_carbon","","polymer*4","").input(LIGHT_OIL.fluid(),300).at(390,300).heat(10);
        add(CHEMICAL_REACTOR,"soda",100,16,"salt*2","lime","soda","calcium_salt").input(CARBON_DIOXIDE.fluid(),250);
        add(CHEMICAL_REACTOR,"net",70,25,"titanium_ingot","grade_fluorite","catalyst*2","");

        String[] salts = {"salt","potash_salt","soda","calcium_salt"};
        for (String s : salts) {
            add(CHEMICAL_MIXER,"fresh_"+s,35,10,s,"","","").input(water,1000).product(solution,1000).action(s);
            add(CHEMICAL_MIXER,"add_"+s,35,10,s,"","","").input(solution,1000).product(solution,1000).action(s);
        }
        add(CHEMICAL_MIXER,"brine",80,18,"salt*16","","","").input(water,1000).product(solution,1000).action("brine");
        fluid(CHEMICAL_MIXER,"dilute",40,10,solution,500,solution,1000).action("dilute");
        fluid(CHEMICAL_REACTOR,"precipitate",50,15,solution,1000,solution,1000).action("precipitate").heat(4);
        add(FILTER_PRESS,"filter",45,10,"","","chalk","").input(solution,1000).product(solution,1000).action("filter");
        fluid(EVAPORATOR,"evaporate",70,22,solution,1000,solution,500).extra(DISTILLED_WATER.fluid(),500).at(376,101).action("evaporate").heat(-8);
        for (int i=0;i<3;i++)
            add(CRYSTALLIZER,salts[i],70,19,"","",salts[i],"").input(solution,1000).product(solution,1000).at(278,101).action("crystal"+i);
        fluid(DISTILLER,"clean",75,22,water,1000,DISTILLED_WATER.fluid(),1000).at(380,101);
        fluid(DISTILLER,"vacuum",85,15,water,1000,DISTILLED_WATER.fluid(),1000).at(340,30);
        fluid(FRACTIONATOR,"oil",125,32,SHALE_OIL.fluid(),1000,LIGHT_OIL.fluid(),600).extra(HEAVY_OIL.fluid(),400).at(490,101);
        add(SOLVENT_EXTRACTOR,"oil",80,18,"polymer","","lubricant*4","").input(HEAVY_OIL.fluid(),200);
        add(SOLVENT_EXTRACTOR,"plant",50,16,"minecraft:wheat*2","","","").input(water,500).product(PLANT_EXTRACT.fluid(),500);
        add(ABSORBER,"carbonate",50,12,"lime","","chalk","").input(CARBON_DIOXIDE.fluid(),250);
        add(ABSORBER,"carbon",45,14,"activated_carbon","","","").input(PLANT_EXTRACT.fluid(),500).product(water,500);
        add(AUTOCLAVE,"cure",95,25,"chalk","tailings","minecraft:stone*3","").input(steam,250).at(460,340);
        add(AUTOCLAVE,"coating",125,32,"polymer","lab_glass","minecraft:glass*3","").at(450,220);

        add(COMPRESSOR,"air",60,24,"","","","").product(COMPRESSED_AIR.fluid(),1000).at(315,400);
        fluid(AIR_SEPARATOR,"air",90,32,COMPRESSED_AIR.fluid(),1000,NITROGEN.fluid(),790).extra(OXYGEN.fluid(),210);
        fluid(CRYOCOOLER,"nitrogen",150,55,NITROGEN.fluid(),790,LIQUID_NITROGEN.fluid(),100).at(77,101);
        fluid(DISTILLER,"preheat",45,12,water,500,HOT_WATER.fluid(),500).at(356,101);
        fluid(HEAT_EXCHANGER,"exchange",60,0,HOT_WATER.fluid(),500,water,500).heat(15);
        fluid(HEAT_EXCHANGER,"recycle",60,0,HOT_STEAM.fluid(),500,condensate,5)
                .extra(HOT_WATER.fluid(),100).action("exchange").heat(4);
        fluid(RADIATOR,"cool",90,0,HOT_WATER.fluid(),500,water,500);
        fluid(COOLING_TOWER,"cool",35,6,HOT_WATER.fluid(),1000,water,950).extra(steam,50);
        fluid(SUPERHEATER,"steam",10,10,steam,500,HOT_STEAM.fluid(),500).at(573,101);
        fluid(STEAM_TURBINE,"steam",10,0,steam,500,condensate,5).generate(1000);
        fluid(STEAM_TURBINE,"hot",10,0,HOT_STEAM.fluid(),500,condensate,5).generate(1350);
        fluid(ALTERNATOR,"steam",10,0,steam,500,condensate,5).generate(940);
        add(CHIP_FAB,"wafer",90,42,"silicon","activated_carbon","silicon_wafer*4","").input(DISTILLED_WATER.fluid(),200);
        add(CHIP_FAB,"chip",160,52,"silicon_wafer","lead_frame*2","microchip*2","").input(LIQUID_NITROGEN.fluid(),50);
        add(CHIP_FAB,"control",120,40,"microchip*2","polymer","controller","");

        add(ASSEMBLY_LINE,"pump",140,64,"impeller","electric_motor","water_pump","").third("machine_frame").more("power_board");
        add(ASSEMBLY_LINE,"bank",160,80,"copper_plate*8","minecraft:paper*8","capacitor_bank","").third("machine_frame").more("power_board");
        add(ASSEMBLY_LINE,"cable",55,64,"copper_wire*4","minecraft:paper*2","power_cable*8","").third("minecraft:slime_ball");
        add(ASSEMBLY_LINE,"tank",85,64,"iron_plate*4","copper_plate","fluid_tank","").third("machine_frame");
        add(ASSEMBLY_LINE,"motor",90,72,"coil*3","bearing*3","electric_motor*2","").third("steel_ingot*2");
        add(ASSEMBLY_LINE,"controller",70,96,"microchip*3","polymer","controller*2","").third("tin_ingot");
        add(ASSEMBLY_LINE,"board",160,96,"silicon_wafer*2","copper_wire*3","microchip*4","").third("lead_frame*4");
        add(ASSEMBLY_LINE,"coil",55,64,"copper_wire*6","minecraft:iron_ingot*2","coil*2","").third("polymer");

        // The eight original keys remain available on unresearched and legacy cards.
        add(ASSEMBLY_LINE,"magnetizer",160,96,"capacitor_bank","coil*4","magnetizer","").third("steel_ingot*4").more("power_board").tier(1);
        add(ASSEMBLY_LINE,"servo",110,96,"neodymium_magnet*2","coil*2","servo_motor","").third("bearing*2").more("control_board").tier(2);
        add(ASSEMBLY_LINE,"high_speed",220,128,"centrifuge","servo_motor*2","high_speed_centrifuge","").third("stainless_steel*4").more("power_board").tier(2);
        add(ASSEMBLY_LINE,"pm_turbine",240,128,"steam_turbine","neodymium_magnet*4","pm_turbine","").third("coil*4").more("power_board").tier(2);

        // A simplified rare-earth stream from the existing apatite deposits.
        add(CENTRIFUGE,"rare_earth",160,32,"grade_apatite*6","","rare_earth_concentrate","tailings*5");
        add(SOLVENT_EXTRACTOR,"nd_extract",220,44,"rare_earth_concentrate*2","","nd_precipitate","tailings")
                .input(DISTILLED_WATER.fluid(),250).needs(Technology.SMELTING);
        add(ELECTROLYZER,"nd_metal",180,64,"neodymium_oxide","grade_fluorite","neodymium_ingot","")
                .at(1280,101).extra(OXYGEN.fluid(),100);
        add(ARC_FURNACE,"ferroboron",110,48,"cast_iron*2","borax","ferroboron*2","tailings").at(1550,101);
        add(ARC_FURNACE,"ndfeb",140,56,"ferroboron*3","neodymium_ingot","ndfeb_blank*4","").at(1460,101);
        add(MAGNETIZER,"ferrite",20,64,"ferrite_magnet_blank","","ferrite_magnet","");
        add(MAGNETIZER,"ndfeb",60,128,"ndfeb_blank","","neodymium_magnet","");

        // Match the standard rotor's output at twice the throughput. The higher
        // speed also recovers the same concentrate from a smaller apatite batch.
        add(HIGH_SPEED_CENTRIFUGE,"rutile",40,44,"powder_rutile*2","","grade_rutile*2","tailings");
        add(HIGH_SPEED_CENTRIFUGE,"pyrite",70,56,"grade_pyrite*2","","clean_pyrite*2","tailings");
        add(HIGH_SPEED_CENTRIFUGE,"salt",40,36,"grade_halite*2","","salt*3","potash_salt");
        add(HIGH_SPEED_CENTRIFUGE,"rare_earth",80,64,"grade_apatite*4","","rare_earth_concentrate","tailings*3");
        fluid(PM_TURBINE,"steam",10,0,steam,500,condensate,5).generate(1160);
        fluid(PM_TURBINE,"hot",10,0,HOT_STEAM.fluid(),500,condensate,5).generate(1560);

        // Chemistry III: recover a carbonate solution and make a porous ceramic.
        add(ARC_FURNACE,"silicate",105,48,"grade_rock_quartz*2","soda","sodium_silicate*2","")
                .at(1420,101).extra(CARBON_DIOXIDE.fluid(),250);
        add(CHEMICAL_MIXER,"water_glass",65,22,"sodium_silicate","","","")
                .input(DISTILLED_WATER.fluid(),1000).product(WATER_GLASS.fluid(),1000);
        add(FLOW_REACTOR,"sol_gel",95,42,"","","silica_gel","")
                .input(WATER_GLASS.fluid(),1000).cofeed(CARBON_DIOXIDE.fluid(),250)
                .product(solution,1000).action("sol_gel").at(320,150).heat(4);
        add(DRYING_CABINET,"dry_gel",70,22,"silica_gel","","silica_powder","").at(420,101);
        add(AUTOCLAVE,"membrane",140,52,"silica_powder*2","alumina","ceramic_membrane*2","")
                .input(steam,250).at(460,340);
        fluid(MEMBRANE_UNIT,"polish",80,48,DISTILLED_WATER.fluid(),1000,DEIONIZED_WATER.fluid(),900)
                .extra(water,100).at(0,480);
        fluid(MEMBRANE_UNIT,"osmosis",90,56,solution,1000,water,750)
                .extra(solution,250).action("osmosis").at(0,640);

        // Chemistry IV: the second inlet is independent of the primary fluid.
        // Catalytic mesh is a fixed module. It is not consumed with the charge.
        fluid(FLOW_REACTOR,"olefins",110,64,LIGHT_OIL.fluid(),500,OLEFIN_FEED.fluid(),400)
                .cofeed(steam,500).extra(condensate,5).module("catalyst").at(750,180);
        fluid(POLYMER_REACTOR,"dispersion",140,72,OLEFIN_FEED.fluid(),400,POLYMER_DISPERSION.fluid(),900)
                .cofeed(DEIONIZED_WATER.fluid(),500).at(345,380).heat(12);
        add(DRYING_CABINET,"resin",80,26,"","","binder_resin*3","")
                .input(POLYMER_DISPERSION.fluid(),900).product(DISTILLED_WATER.fluid(),400).at(375,101);
        add(LAMINATOR,"laminate",100,56,"binder_resin","silica_powder","dielectric_panel*2","").at(400,540);
        add(LAMINATOR,"jacket",55,40,"binder_resin","copper_wire*4","power_cable*8","").at(380,270);

        // Chemistry V: precision electronics and a removable production upgrade.
        add(PRECISION_FAB,"logic",280,96,"silicon_wafer*2","lead_frame*4","logic_chip*4","")
                .input(DEIONIZED_WATER.fluid(),250);
        add(PRECISION_FAB,"wafers",75,64,"silicon","activated_carbon","silicon_wafer*6","")
                .input(DEIONIZED_WATER.fluid(),100);
        add(ASSEMBLY_LINE,"flow_reactor",160,96,"chemical_reactor","servo_motor","flow_reactor","").third("stainless_steel*4").more("control_board").tier(3);
        add(ASSEMBLY_LINE,"membrane_unit",135,96,"filter_press","ceramic_membrane","membrane_unit","").third("water_pump").more("control_board").tier(3);
        add(ASSEMBLY_LINE,"polymer_reactor",210,128,"autoclave","servo_motor*2","polymer_reactor","").third("ceramic_membrane*2").more("stainless_steel*8","fluid_pipe*6","machine_frame*2","control_board").tier(4);
        add(ASSEMBLY_LINE,"laminator",155,112,"rolling_mill","servo_motor","laminator","").third("binder_resin*2").more("steel_ingot*8","bearing*4","control_board").tier(4);
        add(ASSEMBLY_LINE,"precision_fab",240,144,"chip_fab","dielectric_panel*4","precision_fab","").third("servo_motor*2").more("lab_glass*8","stainless_steel*12","microchip*6","ceramic_membrane*2","control_board").tier(5);
        add(ASSEMBLY_LINE,"processor",120,128,"logic_chip*2","controller","process_controller","").third("dielectric_panel").more("precision_board").tier(5);

        registerOrganics();
        registerRefinery();
        registerFeedstocks();
        registerResearch();
        registerMining();
        registerMetallurgy();
        registerMineralProcessing();
        registerSynthesis();
        registerWorks();

        for (String test : new String[]{"balance","ph_meter","conductometer","spectrometer","chromatograph",
                "mass_spec","xrf","electron_scope","test_tube","flask","beaker"})
            add(LAB_BENCH,test,30,6,"",test,"","").action("analyse");
        add(LAB_BENCH,"study_ferrite",100,24,"ferrite_magnet","coil","","").tier(1);
        add(LAB_BENCH,"study_ndfeb",180,48,"neodymium_magnet","coil","","").tier(2);
        add(LAB_BENCH,"study_filtrate",120,40,"chalk","conductometer","","")
                .input(solution,250).action("filtrate").tier(3);
        add(LAB_BENCH,"study_membrane",160,56,"ceramic_membrane","conductometer","","")
                .input(DEIONIZED_WATER.fluid(),250).tier(4);
        add(LAB_BENCH,"study_dielectric",200,80,"dielectric_panel","electron_scope","","").tier(5);
        add(LAB_BENCH,"study_oil",300,48,"seed_cake","spectrometer","","")
                .input(VEGETABLE_OIL.fluid(),250).tier(6);
        add(LAB_BENCH,"study_glycerol",500,64,"calcium_soap","spectrometer","","")
                .input(GLYCEROL.fluid(),250).tier(7);
        add(LAB_BENCH,"study_drive",600,80,"sealed_drive","mass_spec","","")
                .input(ALKYD_VARNISH.fluid(),250).tier(8);
        add(LAB_BENCH,"study_oil_cuts",700,96,"bitumen","spectrometer","","")
                .input(NAPHTHA.fluid(),250).tier(9);
        add(LAB_BENCH,"study_aromatics",900,112,"polystyrene","mass_spec","","")
                .input(BENZENE.fluid(),250).tier(10);
        for (Plant kind : Plant.values()) if (list(kind).isEmpty())
            add(kind,kind.id,1,0,"","","","");
        for (int level=1;level<=AssemblyPlan.MAX_TIER;level++) {
            if (get(LAB_BENCH,manualCount(LAB_BENCH)+level-1).tier!=level)
                throw new IllegalStateException("Lab sequence missing level "+level);
        }
    }

    // Solid lots stand for a batch between operations. Quantities are game units.
    private static void registerMetallurgy() {
        Fluid distilled=DISTILLED_WATER.fluid();
        Fluid water=FluidRegistry.WATER;

        // Gravity concentrate -> magnetic cleaning -> reduction -> electrorefining.
        add(MAGNETIC_SEPARATOR,"tin_clean",160,28,"grade_cassiterite*2","","clean_cassiterite*2","tailings")
                .needs(Technology.DRESSING);
        add(ARC_FURNACE,"coking",240,32,"minecraft:coal*4","","coke*3","").at(1220,101);
        add(ELECTROLYZER,"tin_refine",260,48,"crude_tin*3","","tin_ingot*4","")
                .input(distilled,250).needs(Technology.REFINING);

        // Separate oxide and sulphide copper flows meet at anode casting.
        add(ARC_FURNACE,"copper_reduce",220,44,"copper_oxide*2","coke","anode_copper*2","")
                .at(1420,101).needs(Technology.DRESSING);
        add(ARC_FURNACE,"copper_convert",360,64,"copper_matte*2","","anode_copper*3","sulfur_cake")
                .input(OXYGEN.fluid(),250).at(1510,101).needs(Technology.SMELTING);
        add(ELECTROLYZER,"copper_refine",280,56,"anode_copper*2","","copper_ingot*3","anode_slime")
                .input(distilled,250).needs(Technology.DRESSING);
        add(SOLVENT_EXTRACTOR,"silver_recovery",420,72,"anode_slime*3","sorbent_cartridge","silver_ingot","tailings")
                .input(distilled,500).needs(Technology.SEMICONDUCTORS);

        // Pelletizing and refining. Dust from captured sulphur streams is processed separately.
        add(CHEMICAL_MIXER,"chrome_blend",160,24,"grade_chromite*2","lime","chromite_charge*2","")
                .input(water,100).needs(Technology.DRESSING);
        add(ARC_FURNACE,"iron_refine",280,52,"cast_iron*3","lime","minecraft:iron_ingot*3","tailings")
                .input(OXYGEN.fluid(),200).at(1830,101).needs(Technology.SMELTING);
        add(ARC_FURNACE,"pyrite_roast",240,36,"clean_pyrite*2","","grade_hematite","sulfur_cake*2").at(960,101);
        add(ABSORBER,"sulfur_recovery",200,28,"sulfur_cake*2","activated_carbon","sulfur*2","")
                .input(water,100).needs(Technology.DRESSING);
        add(ARC_FURNACE,"zinc_roast",260,44,"grade_sphalerite*2","","zinc_oxide*2","sulfur_cake")
                .at(1180,101).needs(Technology.DRESSING);
        add(ABSORBER,"sulfate_cycle",220,36,"sulfur_cake","","leach_electrolyte","")
                .input(water,250).needs(Technology.SMELTING);
        add(CHEMICAL_REACTOR,"zinc_leach",300,40,"zinc_oxide*2","leach_electrolyte*2","zinc_leachate*2","")
                .input(water,500).at(350,101).needs(Technology.SMELTING);
        add(FILTER_PRESS,"zinc_filter",180,24,"zinc_leachate*2","","zinc_sulfate*2","tailings");

        // Bayer-type digestion, separation, precipitation and calcination.
        add(CHEMICAL_REACTOR,"digest",360,56,"dry_bauxite*2","soda","aluminate_pulp*2","")
                .input(water,500).at(450,360).needs(Technology.SMELTING);
        add(FILTER_PRESS,"red_mud",180,28,"aluminate_pulp*2","","aluminate*2","red_mud");
        add(MAGNETIC_SEPARATOR,"iron_recovery",200,32,"red_mud*4","","grade_hematite","tailings*2")
                .needs(Technology.REFINING);
        add(CRYSTALLIZER,"hydrate",300,32,"aluminate*2","","al_hydroxide*2","")
                .input(distilled,250).at(330,101);
        add(ARC_FURNACE,"calcine",240,48,"al_hydroxide*2","","alumina*2","").at(1300,101);
        add(CHEMICAL_MIXER,"bath",180,32,"grade_fluorite*2","coke","bath_charge*2","").input(water,100);
        add(ARC_FURNACE,"nd_calcine",260,52,"nd_precipitate","","neodymium_oxide","").at(1100,101);

        // Brine by-products supply magnesium. Return the spent salt to the electrolyzer.
        add(EVAPORATOR,"bittern",340,36,"grade_halite*4","","salt*3","bittern*2")
                .input(water,1000).product(distilled,600).at(385,101).needs(Technology.REFINING);
        add(DRYING_CABINET,"dehydrate",220,28,"bittern*2","","magnesium_salt*2","").at(460,101);
        add(CHEMICAL_REACTOR,"rutile_purify",460,72,"grade_rutile*3","coke","titanium_feed*2","tailings")
                .at(890,101).needs(Technology.REFINING);
        add(CHEMICAL_REACTOR,"sponge",600,96,"titanium_feed*2","magnesium_ingot*2","titanium_sponge*2","magnesium_salt*2")
                .at(1120,101).needs(Technology.REFINING);
        add(ARC_FURNACE,"vacuum_melt",440,112,"titanium_sponge*2","","titanium_ingot*2","")
                .at(1960,30).needs(Technology.REFINING);

        add(CRYSTALLIZER,"si_purify",480,64,"technical_silicon*2","","silicon","tailings")
                .at(1690,101).needs(Technology.REFINING);
        add(PRECISION_FAB,"si_zone",640,96,"technical_silicon*2","sorbent_cartridge","silicon*2","")
                .input(DEIONIZED_WATER.fluid(),250).needs(Technology.SEMICONDUCTORS);
        add(DRYING_CABINET,"film_resistors",160,24,"activated_carbon","ceramic","resistor*24","").at(480,101);
        add(CHIP_FAB,"junctions",240,64,"silicon_wafer","copper_wire*4","transistor*16","")
                .input(distilled,150).needs(Technology.REFINING);
        add(PRECISION_FAB,"contacts",280,72,"silver_ingot","silicon_wafer*2","transistor*48","")
                .input(DEIONIZED_WATER.fluid(),200).needs(Technology.SEMICONDUCTORS);
    }

    // Append modes so existing controller keys and the assembly plan catalogue stay valid.
    private static void registerMineralProcessing() {
        Fluid water=FluidRegistry.WATER;
        Fluid clean=DISTILLED_WATER.fluid();

        // The four original drops are not members of Mineral. Do not register duplicate ores.
        add(JAW_CRUSHER,"native_iron",90,18,"raw_iron*2","","iron_fines*3","tailings");
        add(JAW_CRUSHER,"native_copper",80,18,"raw_copper*2","","copper_grit*3","tailings");
        add(WASHER,"native_copper",140,26,"copper_grit*3","","copper_oxide*2","tailings")
                .input(water,250).needs(Technology.DRESSING);
        add(JAW_CRUSHER,"witherite",80,18,"witherite","","crushed_witherite*2","");
        add(VIBRATING_SCREEN,"witherite",100,22,"crushed_witherite*2","","barium_concentrate","tailings");
        add(DRYING_CABINET,"dry_borax",180,20,"borax*2","","dry_borax*2","").at(690,101);
        add(CHEMICAL_MIXER,"borate_flux",140,28,"dry_borax*2","grade_rock_quartz","borate_flux*3","")
                .needs(Technology.SINTERING);
        add(ARC_FURNACE,"borate_glass",200,40,"grade_rock_quartz*3","borate_flux","lab_glass*6","")
                .at(1360,101).needs(Technology.SINTERING);

        // Agglomeration accepts the same iron fines from magnetic, oxide and pyrite streams.
        add(MAGNETIC_SEPARATOR,"fine_iron",180,28,"grade_magnetite*2","","iron_fines*3","tailings")
                .needs(Technology.SINTERING);
        add(BALL_MILL,"hematite_fines",180,30,"grade_hematite*2","","iron_fines*3","")
                .needs(Technology.SINTERING);
        add(CHEMICAL_MIXER,"balling",160,28,"iron_fines*3","lime","green_pellets*3","")
                .input(water,250).needs(Technology.SINTERING);
        add(ARC_FURNACE,"induration",240,44,"green_pellets*3","","iron_pellets*3","")
                .at(1520,101).needs(Technology.SINTERING);
        add(ARC_FURNACE,"pellet_iron",320,56,"iron_pellets*3","coke","cast_iron*4","furnace_slag")
                .at(1600,101).needs(Technology.SINTERING);
        add(ARC_FURNACE,"barium_ferrite",260,48,"grade_hematite*3","barium_concentrate","ferrite_magnet_blank*4","")
                .at(1410,101).extra(CARBON_DIOXIDE.fluid(),100).needs(Technology.SINTERING);

        // Fluxes, basic steelmaking and nonferrous casting.
        add(BALL_MILL,"basic_flux",120,28,"lime*3","grade_fluorite","basic_flux*4","")
                .needs(Technology.ALLOYS);
        add(ARC_FURNACE,"oxygen_steel",320,72,"cast_iron*4","basic_flux","steel_ingot*4","furnace_slag")
                .input(OXYGEN.fluid(),250).at(1840,101).needs(Technology.ALLOYS);
        add(ARC_FURNACE,"chrome_steel",400,80,"cast_iron*5","ferrochrome","stainless_steel*6","furnace_slag")
                .input(OXYGEN.fluid(),350).at(1870,101).needs(Technology.ALLOYS);
        add(ARC_FURNACE,"bronze",180,36,"copper_ingot*3","tin_ingot","bronze_ingot*4","")
                .at(1330,101).needs(Technology.ALLOYS);
        add(ARC_FURNACE,"brass",180,36,"copper_ingot*2","zinc_ingot","brass_ingot*3","")
                .at(1210,101).needs(Technology.ALLOYS);
        add(ARC_FURNACE,"magnalium",220,44,"aluminium_ingot*3","magnesium_ingot","magnalium_ingot*4","")
                .at(990,101).needs(Technology.ALLOYS);
        add(ARC_FURNACE,"titanium_alloy",480,120,"titanium_ingot*3","aluminium_ingot","titanium_alloy*4","")
                .at(1970,30).needs(Technology.RECOVERY);

        // Alternate shale retort. Ash and recovered slag feed the refractory line.
        add(FLOTATION_CELL,"kerogen",190,28,"grade_oil_shale*2","","kerogen_concentrate*2","tailings")
                .input(water,250).needs(Technology.RECOVERY);
        add(ARC_FURNACE,"retort",260,48,"kerogen_concentrate*2","","shale_char*2","shale_ash*2")
                .product(SHALE_OIL.fluid(),1500).at(765,101).needs(Technology.RECOVERY);
        add(ARC_FURNACE,"blend_coke",220,40,"minecraft:coal*2","shale_char*2","coke*3","")
                .at(1220,101).needs(Technology.RECOVERY);
        add(MAGNETIC_SEPARATOR,"slag_recovery",180,30,"furnace_slag*4","","grade_magnetite","slag_sand*3")
                .needs(Technology.RECOVERY);
        add(CHEMICAL_MIXER,"slag_binder",180,32,"slag_sand*3","shale_ash*2","slag_cement*4","")
                .input(water,500).needs(Technology.RECOVERY);
        add(ARC_FURNACE,"refractory",300,56,"alumina*2","minecraft:clay_ball*2","firebrick*4","")
                .at(1740,101).needs(Technology.ALLOYS);

        // Gold ore and the ordinary drops returned by the quarry, including dye metadata.
        add(JAW_CRUSHER,"gold",120,24,"minecraft:gold_ore","","gold_sand*2","");
        add(WASHER,"gold_pan",160,32,"gold_sand*2","","gold_concentrate*2","tailings")
                .input(water,350).needs(Technology.DRESSING);
        add(ARC_FURNACE,"dore",280,56,"gold_concentrate*2","borate_flux","dore","furnace_slag")
                .at(1470,101).needs(Technology.ALLOYS);
        add(ELECTROLYZER,"gold_refine",380,72,"dore","","minecraft:gold_ingot*2","anode_slime")
                .input(clean,250).needs(Technology.RECOVERY);
        add(BALL_MILL,"nether_quartz",80,22,"minecraft:quartz*2","","powder_rock_quartz*2","");
        add(BALL_MILL,"diamond_grit",320,56,"minecraft:diamond","","diamond_grit*8","")
                .needs(Technology.OPTICS);
        add(ARC_FURNACE,"blue_filter",240,52,"lab_glass*2","minecraft:dye","blue_filter*2","")
                .at(1200,101).needs(Technology.OPTICS).second.setItemDamage(4);
        add(PRECISION_FAB,"prism_cut",400,80,"minecraft:emerald","diamond_grit","emerald_prism*2","")
                .input(clean,250).needs(Technology.OPTICS);
        add(CHIP_FAB,"photocell",320,80,"silicon_wafer","minecraft:redstone*4","photocell*4","")
                .input(clean,200).needs(Technology.OPTICS);
        add(PRECISION_FAB,"gold_contacts",360,96,"minecraft:gold_ingot","silicon_wafer*2","transistor*40","")
                .input(DEIONIZED_WATER.fluid(),200).needs(Technology.OPTICS);
    }

    // Append modes to preserve existing saves and the assembly plan catalogue.
    // These are abstract game batches. Time is counted in server ticks.
    // All quantities, control bands and package sizes are gameplay units. Existing modes stay in place.
    private static void registerWorks() {
        // A shipment counts once the finished goods fit. No research pack is spent by a factory.
        add(SERIES_WORKS,"rolled_section",200,40,"steel_ingot*3","iron_plate*2","rolled_section*4","")
                .shipment(FactoryOrder.SECTION);
        add(SERIES_WORKS,"insulation_panel",260,48,"fibreboard*4","polymer*2","insulation_panel*4","")
                .shipment(FactoryOrder.PANEL).needs(Technology.BINDERS);
        add(SERIES_WORKS,"machine_cabinet",380,80,"rolled_section*2","insulation_panel*2","machine_cabinet*2","")
                .shipment(FactoryOrder.CABINET).needs(Technology.INSULATION);
        add(SERIES_WORKS,"drive_unit",480,120,"machine_cabinet","controller","drive_unit","")
                .shipment(FactoryOrder.DRIVE).needs(Technology.FABRICATION);

        // These modes also give loose lots a use after a conveyor is dismantled.
        add(SERIES_WORKS,"bulk_beds",160,36,"rolled_section*2","iron_plate*2","plant_bed*8","")
                .needs(Technology.ROLLING);
        add(SERIES_WORKS,"bulk_frames",220,44,"rolled_section*3","machine_frame*2","assembly_frame*8","")
                .needs(Technology.ROLLING);
        add(SERIES_WORKS,"bulk_cable",200,52,"insulation_panel","copper_wire*8","power_cable*24","")
                .needs(Technology.INSULATION);
        add(SERIES_WORKS,"bulk_belts",300,64,"insulation_panel*2","belt_web*8","conveyor*32","")
                .needs(Technology.INSULATION);
        add(ASSEMBLY_LINE,"works_expansion",440,96,"machine_cabinet*2","electric_motor*2","series_works*2","")
                .third("control_board").more("iron_gear*4","bearing*4").tier(3).needs(Technology.FABRICATION);
        add(ASSEMBLY_LINE,"works_power",480,120,"machine_cabinet*2","zinc_ingot*4","battery_rack*2","")
                .third("copper_plate*4").more("power_board*2","electric_motor").tier(4).needs(Technology.FABRICATION);
        add(ASSEMBLY_LINE,"works_transfer",460,112,"drive_unit*2","conveyor*8","extractor*4","inserter*4")
                .third("iron_gear*8").more("minecraft:hopper*2","minecraft:piston*2","electric_motor*2")
                .tier(5).needs(Technology.AUTOMATION);
        add(ASSEMBLY_LINE,"works_control",560,144,"drive_unit*2","logic_chip*4","process_controller*4","")
                .third("dielectric_panel*2").more("precision_board*2").tier(6).needs(Technology.AUTOMATION);
    }

    private static void registerSynthesis() {
        Fluid pure=DEIONIZED_WATER.fluid();
        Fluid water=DISTILLED_WATER.fluid();
        // Closed nitrogen line with a reusable module. The pressure port stays separate from both gases.
        fluid(FLOW_REACTOR,"fixation",2*HOUR,72,NITROGEN.fluid(),200,AMMONIA.fluid(),400)
                .cofeed(HYDROGEN.fluid(),600).module("catalyst").at(390,360).heat(10).needs(Technology.FIXATION);
        add(STIRRED_REACTOR,"carbonate_capture",HOUR,48,"","","ammonium_bicarbonate*2","")
                .input(AMMONIA.fluid(),200).cofeed(CARBON_DIOXIDE.fluid(),200)
                .at(310,101).needs(Technology.FIXATION);
        add(CHEMICAL_REACTOR,"soda_loop",520,40,"ammonium_bicarbonate*2","salt*2","bicarbonate*2","ammonium_salt*2")
                .input(water,250).needs(Technology.FIXATION);
        add(DRYING_CABINET,"soda_recovery",360,24,"bicarbonate*2","","soda","")
                .product(CARBON_DIOXIDE.fluid(),100).at(385,101).needs(Technology.FIXATION);
        add(CHEMICAL_REACTOR,"ammonia_recovery",600,40,"ammonium_salt*2","lime","calcium_salt","")
                .input(water,100).product(AMMONIA.fluid(),150).needs(Technology.FIXATION);

        fluid(STIRRED_REACTOR,"urea_liquor",2*HOUR,88,AMMONIA.fluid(),400,UREA_SOLUTION.fluid(),500)
                .cofeed(CARBON_DIOXIDE.fluid(),200).at(375,340).heat(8).needs(Technology.CARBAMIDE);
        add(CRYSTALLIZER,"urea",640,48,"","","urea*4","").input(UREA_SOLUTION.fluid(),500)
                .product(water,300).needs(Technology.CARBAMIDE);
        add(CHEMICAL_MIXER,"nutrient_blend",280,28,"urea","potash_salt","minecraft:dye*6","")
                .input(FluidRegistry.WATER,250).needs(Technology.CARBAMIDE).result.setItemDamage(15);
        add(STIRRED_REACTOR,"resin_base",HOUR,56,"","","","")
                .input(PLANT_EXTRACT.fluid(),400).cofeed(GLYCEROL.fluid(),100)
                .product(RESIN_BASE.fluid(),400).extra(water,100).at(335,101).needs(Technology.CARBAMIDE);
        add(POLYCONDENSER,"amino_resin",2*HOUR,80,"urea*2","","amino_resin*4","")
                .input(RESIN_BASE.fluid(),400).extra(water,100).at(380,60).needs(Technology.CARBAMIDE);
        add(LAMINATOR,"resin_board",360,48,"amino_resin","minecraft:paper*4","fibreboard*4","")
                .at(370,101).needs(Technology.CARBAMIDE);

        add(FILTER_PRESS,"medical_gauze",320,24,"filter_paper*2","minecraft:string*2","medical_gauze*4","")
                .input(water,200).needs(Technology.FILTRATION);
        add(FILTER_PRESS,"mask",420,32,"medical_gauze*2","sorbent_cartridge","plant_mask","")
                .input(water,100).needs(Technology.FILTRATION);
        add(DRYING_CABINET,"clean_wrap",300,24,"medical_gauze*2","bandage*2","clean_wrap*4","")
                .at(370,101).needs(Technology.FILTRATION);
        fluid(STIRRED_REACTOR,"polyol",HOUR,64,VEGETABLE_OIL.fluid(),300,POLYOL_BLEND.fluid(),400)
                .cofeed(GLYCEROL.fluid(),100).module("oxide_bed").at(345,180).needs(Technology.FOAMS);
        add(POLYMER_REACTOR,"foam_base",HOUR,76,"zeolite","polymer","foam_prepolymer*4","")
                .input(OLEFIN_FEED.fluid(),200).cofeed(pure,100).at(350,240).needs(Technology.FOAMS);
        add(STIRRED_REACTOR,"foam",2*HOUR,84,"foam_prepolymer*2","","pu_foam*6","")
                .input(POLYOL_BLEND.fluid(),200).cofeed(pure,50).at(335,120).controlled().needs(Technology.FOAMS);
        add(LAMINATOR,"foam_seal",460,64,"pu_foam*2","barrier_film","polymer_seal*4","")
                .at(350,101).needs(Technology.FOAMS);

        add(ORGANIC_SYNTHESIZER,"amide_raw",2*HOUR,88,"","","amide_mix*4","")
                .input(OLEFIN_FEED.fluid(),300).cofeed(AMMONIA.fluid(),200)
                .module("coupling_core").at(360,220).needs(Technology.POLYAMIDES);
        add(POLYCONDENSER,"nylon",3*HOUR,96,"amide_mix*2","","polyamide*6","")
                .input(pure,100).extra(water,100).at(420,50).needs(Technology.POLYAMIDES);
        add(INDUSTRIAL_EXTRUDER,"nylon_fibre",480,96,"polyamide*2","","nylon_fibre*8","")
                .at(415,360).needs(Technology.POLYAMIDES);
        add(INDUSTRIAL_EXTRUDER,"nylon_cable",360,88,"polyamide","copper_wire*8","power_cable*24","")
                .at(405,320).needs(Technology.POLYAMIDES);
        add(STIRRED_REACTOR,"hydrogel",HOUR,64,"starch*2","","hydrogel*6","")
                .input(PVA_SOLUTION.fluid(),300).cofeed(pure,200).at(322,101).needs(Technology.BIOMATERIALS);
        add(FILTER_PRESS,"repair_patch",420,48,"hydrogel*2","pu_foam","repair_patch*4","")
                .input(pure,200).needs(Technology.BIOMATERIALS);
        add(LAMINATOR,"support",540,64,"nylon_fibre*2","repair_patch*2","support_mesh*3","")
                .needs(Technology.BIOMATERIALS);
        add(LAMINATOR,"reserve",520,64,"hydrogel*2","minecraft:redstone","reserve_cell*2","")
                .needs(Technology.BIOMATERIALS);

        // Echo materials only. No placed charge entity, explosion or portable gas source.
        add(STIRRED_REACTOR,"echo_lattice",3*HOUR,112,"echo_shard*2","nylon_fibre","echo_lattice*4","")
                .input(PHASE_GEL.fluid(),250).cofeed(ECHO_FLUX.fluid(),250)
                .at(348,200).controlled().needs(Technology.CONTAINMENT);
        add(LAMINATOR,"echo_cells",560,96,"echo_lattice*2","barrier_film*2","pulse_cell*12","")
                .needs(Technology.CONTAINMENT);
        add(ASSEMBLY_LINE,"deep_pulse",540,112,"pulse_cell*4","echo_lattice","pulse_charge*12","")
                .third("logic_chip").more("polyamide*2","minecraft:quartz*4").tier(7).needs(Technology.CONTAINMENT);
        add(LAMINATOR,"orbit_sample",720,112,"echo_lattice","polyamide*2","orbit_sample","")
                .input(PHASE_GEL.fluid(),250).needs(Technology.CONTAINMENT);
    }

    private static void registerResearch() {
        for (Technology tech:Technology.TREE)
            add(RESEARCH_LAB,tech.key(),tech.ticks,tech.fe,"","","","");

        // Same inputs as the bench crafts. The last page of a plan automates the pack supply.
        add(ASSEMBLY_LINE,"basic_pack",80,32,"test_tube","copper_wire","basic_pack*4","").third("minecraft:paper");
        add(ASSEMBLY_LINE,"process_pack",100,48,"filter_paper","zeolite","process_pack*4","").third("test_tube").tier(3);
        add(ASSEMBLY_LINE,"organic_pack",120,64,"fibreboard","sorbent_cartridge","organic_pack*4","").third("flask").tier(3);
        add(ASSEMBLY_LINE,"precision_pack",160,80,"plasticized_sheet","barrier_film","precision_pack*4","").third("logic_chip").tier(6);

        Fluid clean=DISTILLED_WATER.fluid();
        Fluid pure=DEIONIZED_WATER.fluid();
        add(CHEMICAL_MIXER,"milling",240,16,"minecraft:wheat*4","","","")
                .input(FluidRegistry.WATER,1000).product(STARCH_MILK.fluid(),1000).needs(Technology.STARCH);
        add(CENTRIFUGE,"settle",320,24,"","","wet_starch*4","")
                .input(STARCH_MILK.fluid(),1000).product(FluidRegistry.WATER,750).needs(Technology.STARCH);
        add(DRYING_CABINET,"dry_starch",240,18,"wet_starch*2","","starch*2","")
                .at(335,101).needs(Technology.STARCH);

        add(CHEMICAL_MIXER,"repulp",280,18,"minecraft:paper*4","","","")
                .input(FluidRegistry.WATER,1000).product(CELLULOSE_PULP.fluid(),1000).needs(Technology.FIBRES);
        add(FILTER_PRESS,"papermaking",360,24,"starch","","filter_paper*6","")
                .input(CELLULOSE_PULP.fluid(),1000).product(FluidRegistry.WATER,800).needs(Technology.FIBRES);
        add(FILTER_PRESS,"seed_filter",240,26,"minecraft:pumpkin_seeds*6","filter_paper","seed_cake","")
                .product(CRUDE_SEED_OIL.fluid(),900).needs(Technology.FIBRES);

        add(CHEMICAL_MIXER,"aluminosilicate",320,22,"alumina","","silicate_gel*2","")
                .input(WATER_GLASS.fluid(),500).needs(Technology.SORBENTS);
        add(AUTOCLAVE,"zeolite",HOUR,44,"silicate_gel*2","","zeolite*4","")
                .input(clean,250).at(420,360).needs(Technology.SORBENTS);

        add(DRYING_CABINET,"dextrin",480,30,"starch*2","","dextrin*2","")
                .at(425,101).needs(Technology.BINDERS);
        add(CHEMICAL_MIXER,"paste",300,24,"dextrin*2","","","")
                .input(clean,500).product(DEXTRIN_GLUE.fluid(),500).at(330,101).needs(Technology.BINDERS);
        add(DRYING_CABINET,"fibreboard",420,32,"minecraft:paper*4","filter_paper","fibreboard*4","")
                .input(DEXTRIN_GLUE.fluid(),250).at(365,101).needs(Technology.BINDERS);

        add(FILTER_PRESS,"sorbent",360,28,"zeolite*2","filter_paper*2","sorbent_cartridge*4","")
                .needs(Technology.PURIFICATION);
        add(MEMBRANE_UNIT,"ultrapure",100,36,"sorbent_cartridge","","","")
                .input(clean,2000).product(pure,1950).extra(FluidRegistry.WATER,50)
                .at(0,320).needs(Technology.PURIFICATION);
        add(CENTRIFUGE,"polish_oil",300,30,"sorbent_cartridge","","","tailings")
                .input(CRUDE_SEED_OIL.fluid(),1000).product(VEGETABLE_OIL.fluid(),975).needs(Technology.PURIFICATION);

        fluid(STIRRED_REACTOR,"triacetin",2*HOUR,64,GLYCEROL.fluid(),150,TRIACETIN.fluid(),300)
                .cofeed(ACETIC_ACID.fluid(),200).extra(clean,50).module("acid_beads")
                .at(365,160).needs(Technology.ESTERS);
        add(LAMINATOR,"flexible",540,64,"vinyl_binder*2","fibreboard*2","plasticized_sheet*4","")
                .input(TRIACETIN.fluid(),150).at(350,255).needs(Technology.ESTERS);
        add(LAMINATOR,"flex_cable",160,44,"plasticized_sheet","copper_wire*8","power_cable*24","")
                .at(360,250).needs(Technology.ESTERS);

        add(HYDROLYSIS_REACTOR,"pva",2*HOUR,64,"vinyl_binder*2","","","")
                .input(pure,500).cofeed(HOT_WATER.fluid(),250).product(PVA_SOLUTION.fluid(),600)
                .extra(ACETIC_ACID.fluid(),150).module("acid_beads").at(368,195).needs(Technology.FILMS);
        add(DRYING_CABINET,"pva_dry",600,36,"","","pva_powder*4","")
                .input(PVA_SOLUTION.fluid(),600).product(clean,450).at(355,101).needs(Technology.FILMS);
        add(LAMINATOR,"barrier",500,60,"pva_powder*2","filter_paper*2","barrier_film*4","")
                .input(pure,100).at(350,210).needs(Technology.FILMS);

        add(CHEMICAL_MIXER,"sol",400,32,"silica_powder*2","","","")
                .input(pure,500).product(SILICA_SOL.fluid(),500).needs(Technology.COMPOSITES);
        fluid(STIRRED_REACTOR,"hybrid",HOUR,80,SILICA_SOL.fluid(),250,HYBRID_COATING.fluid(),500)
                .cofeed(PVA_SOLUTION.fluid(),300).extra(clean,50).at(340,140).needs(Technology.COMPOSITES);
        add(LAMINATOR,"hybrid_board",HOUR,80,"plasticized_sheet*2","barrier_film*2","hybrid_laminate*4","")
                .input(HYBRID_COATING.fluid(),250).at(380,450).needs(Technology.COMPOSITES);
        add(LAMINATOR,"cladding",480,64,"hybrid_laminate*2","copper_plate","circuit_substrate*4","")
                .at(370,320).needs(Technology.COMPOSITES);
        add(PRECISION_FAB,"encapsulate",240,96,"silicon_wafer*2","circuit_substrate","logic_chip*8","")
                .input(pure,250).needs(Technology.COMPOSITES);
    }

    // Keep old indices in both the template catalogue and machine mode lists.
    private static void registerMining() {
        Fluid pure=DEIONIZED_WATER.fluid();
        add(FILTER_PRESS,"webbing",240,24,"minecraft:wool*2","minecraft:string*4","belt_web*8","")
                .input(FluidRegistry.WATER,250).product(FluidRegistry.WATER,200);
        add(ASSEMBLY_LINE,"conveyor",120,48,"belt_web*3","bearing*2","conveyor*16","")
                .third("iron_plate*3").more("electric_motor");
        add(ASSEMBLY_LINE,"extractor",160,64,"conveyor*2","electric_motor","extractor*2","")
                .third("minecraft:hopper").more("iron_gear*2","minecraft:redstone*4");
        add(ASSEMBLY_LINE,"inserter",160,64,"conveyor*2","electric_motor","inserter*2","")
                .third("minecraft:piston").more("iron_gear*2","minecraft:redstone*4");
        add(ASSEMBLY_LINE,"splitter",200,80,"conveyor*3","electric_motor*2","splitter*2","")
                .third("bearing*4").more("minecraft:comparator","copper_wire*4");

        // Precision transmission: alloy, blank, finished gears and a sealed gear train.
        add(ARC_FURNACE,"tool_billet",800,112,"steel_ingot*8","ferrochrome*2","tool_billet*8","tailings*2")
                .at(1570,101).needs(Technology.DRIVES);
        add(ASSEMBLY_LINE,"lapped",400,80,"tool_billet*4","grade_rock_quartz","gear_blank*4","tailings")
                .third("lubricant").tier(7).needs(Technology.DRIVES);
        add(PRECISION_FAB,"index_disc",400,92,"circuit_substrate","lab_glass*2","encoder_disc*4","")
                .input(pure,250).needs(Technology.DRIVES);
        add(ASSEMBLY_LINE,"gearbox",720,160,"gear_blank*6","iron_gear*4","gearbox","")
                .third("bearing*6").more("lubricant*2","stainless_steel*4","encoder_disc","sealed_winding*2")
                .tier(7).needs(Technology.DRIVES);
        add(LAMINATOR,"cord",440,88,"filter_cloth*2","copper_wire*12","reinforced_cord*4","")
                .input(HYBRID_COATING.fluid(),250).at(345,230).needs(Technology.DRIVES);
        add(INDUSTRIAL_EXTRUDER,"traction",720,144,"reinforced_cord*4","synthetic_rubber*4","traction_belt*4","")
                .at(375,480).needs(Technology.DRIVES);
        add(ASSEMBLY_LINE,"bulk_transport",400,96,"traction_belt*2","gearbox","conveyor*64","")
                .third("bearing*8").more("steel_ingot*6","sealed_drive").tier(10).needs(Technology.DRIVES);

        // Fictional redstone resonance. The pulse is only a consumable for the drill.
        add(CHEMICAL_MIXER,"echo",600,72,"minecraft:ender_pearl","minecraft:redstone*8","","")
                .input(pure,500).product(ECHO_FLUX.fluid(),500).needs(Technology.RESONANCE);
        add(CRYSTALLIZER,"shards",HOUR,80,"minecraft:glowstone_dust*4","","echo_shard*8","")
                .input(ECHO_FLUX.fluid(),500).product(pure,400).needs(Technology.RESONANCE);
        add(STIRRED_REACTOR,"phase",2*HOUR,112,"echo_shard*2","","","")
                .input(ECHO_FLUX.fluid(),250).cofeed(HYBRID_COATING.fluid(),250)
                .product(PHASE_GEL.fluid(),500).needs(Technology.RESONANCE);
        add(LAMINATOR,"pulse_cell",540,96,"barrier_film*4","echo_shard*2","pulse_cell*8","")
                .input(PHASE_GEL.fluid(),250).needs(Technology.RESONANCE);
        add(ASSEMBLY_LINE,"pulse_charge",600,128,"pulse_cell*4","minecraft:redstone_block","pulse_charge*8","")
                .third("logic_chip").more("polyester_sheet*2","minecraft:quartz*4").tier(7).needs(Technology.RESONANCE);

        add(CHEMICAL_MIXER,"optics",440,96,"silica_powder*4","alumina*2","","")
                .input(SILICA_SOL.fluid(),500).product(LAPPING_SLURRY.fluid(),500).needs(Technology.SURVEY);
        add(PRECISION_FAB,"prism",800,120,"lab_glass*4","minecraft:diamond","survey_prism*4","")
                .input(LAPPING_SLURRY.fluid(),250).product(DISTILLED_WATER.fluid(),150).needs(Technology.SURVEY);
        add(ASSEMBLY_LINE,"spectral",1000,176,"survey_prism*4","encoder_disc*4","ore_scanner","")
                .third("spectrometer").more("process_controller*2","echo_shard*4","neodymium_magnet*8",
                        "insulated_board*4","sealed_winding*4","circuit_substrate*2","precision_board").tier(10).needs(Technology.SURVEY);
        add(ASSEMBLY_LINE,"drill",1600,208,"tool_billet*16","minecraft:diamond*8","drill_head","")
                .third("titanium_ingot*12").more("gearbox*2","sealed_drive*2","polymer_seal*6",
                        "lubricant*4","stainless_steel*12","traction_belt*4").tier(10).needs(Technology.MINING);
        add(ASSEMBLY_LINE,"bridge",1400,192,"steel_ingot*48","machine_frame*8","gantry","")
                .third("gearbox*2").more("sealed_drive*2","traction_belt*4","bearing*16","power_cable*24",
                        "process_controller*2","titanium_ingot*8").tier(10).needs(Technology.MINING);
        add(ASSEMBLY_LINE,"busbar",800,160,"copper_plate*32","aluminium_ingot*16","busbar*16","")
                .third("insulated_board*4").more("polymer_seal*4","ceramic*8","stainless_steel*8")
                .tier(10).needs(Technology.SURVEY);
        add(ASSEMBLY_LINE,"quarry",6000,240,"gantry*2","drill_head","quarry","")
                .third("ore_scanner*2").more("battery_rack*4","process_controller*8","sealed_drive*6",
                        "titanium_ingot*32","stainless_steel*64","power_cable*64","conveyor*32","extractor*4",
                        "insulated_board*16").tier(10).needs(Technology.MINING);
    }

    private static void registerFeedstocks() {
        // The first gas cartridges must be obtainable before any welded machine.
        add(CHEMICAL_REACTOR,"torch_supply",360,48,"iron_plate*2","ceramic","acetylene_charge*8","")
                .input(OLEFIN_FEED.fluid(),400);
        add(ASSEMBLY_LINE,"organic_synthesizer",720,144,"stirred_reactor","flow_reactor","organic_synthesizer","")
                .third("servo_motor*3").more("stainless_steel*20","lab_glass*8","pressure_shell",
                        "process_controller*2","ceramic_membrane*4","heat_exchanger*2","fluid_pipe*16").tier(6);

        // Abstract game batches. The two separated streams also feed dedicated polymer modes.
        fluid(FRACTIONATOR,"olefin_split",500,48,OLEFIN_FEED.fluid(),400,ETHYLENE.fluid(),200)
                .extra(PROPYLENE.fluid(),200);
        fluid(ORGANIC_SYNTHESIZER,"glycol",2*HOUR,72,ETHYLENE.fluid(),200,ETHYLENE_GLYCOL.fluid(),250)
                .cofeed(DEIONIZED_WATER.fluid(),100).module("oxide_bed").at(360,250);
        fluid(ORGANIC_SYNTHESIZER,"ipa",HOUR,64,PROPYLENE.fluid(),200,ISOPROPANOL.fluid(),250)
                .cofeed(DEIONIZED_WATER.fluid(),100).module("acid_beads").at(345,180);
        fluid(ORGANIC_SYNTHESIZER,"acetone",HOUR,72,ISOPROPANOL.fluid(),250,ACETONE.fluid(),200)
                .cofeed(OXYGEN.fluid(),100).module("oxide_bed").extra(DISTILLED_WATER.fluid(),50).at(350,150);
        fluid(ORGANIC_SYNTHESIZER,"acetic",2*HOUR,80,ETHYLENE.fluid(),200,ACETIC_ACID.fluid(),200)
                .cofeed(OXYGEN.fluid(),200).module("oxide_bed").at(355,220);
        fluid(ORGANIC_SYNTHESIZER,"vinyl",2*HOUR,92,ETHYLENE.fluid(),200,VINYL_ACETATE.fluid(),300)
                .cofeed(ACETIC_ACID.fluid(),200).module("catalyst").at(365,270);
        add(POLYMER_REACTOR,"pe",HOUR,64,"","","polyethylene*4","")
                .input(ETHYLENE.fluid(),200).cofeed(DEIONIZED_WATER.fluid(),100).at(340,280);
        add(POLYMER_REACTOR,"pp",HOUR,68,"","","polypropylene*4","")
                .input(PROPYLENE.fluid(),200).cofeed(DEIONIZED_WATER.fluid(),100).at(345,330);
        add(POLYMER_REACTOR,"pvac",2*HOUR,76,"","","vinyl_binder*4","")
                .input(VINYL_ACETATE.fluid(),300).cofeed(DEIONIZED_WATER.fluid(),100).at(335,160);
        add(POLYCONDENSER,"pet",4*HOUR,96,"terephthalate*2","","pet_granules*6","")
                .input(ETHYLENE_GLYCOL.fluid(),250).module("oxide_bed").at(440,40);
        add(LAMINATOR,"pe_wire",140,48,"polyethylene","copper_wire*8","power_cable*16","").at(380,210);
        add(LAMINATOR,"nonwoven",200,48,"polypropylene*2","minecraft:string*2","filter_cloth*4","").at(385,250);
        add(FILTER_PRESS,"cloth_oil",300,24,"minecraft:pumpkin_seeds*8","filter_cloth","seed_cake*2","")
                .product(VEGETABLE_OIL.fluid(),900);
        add(LAMINATOR,"vinyl_sheet",240,44,"vinyl_binder*2","minecraft:paper*4","dielectric_panel*4","").at(345,180);
        add(CHEMICAL_MIXER,"wipes",180,20,"filter_cloth*2","","solvent_wipe*4","").input(ACETONE.fluid(),200);
        add(PRECISION_FAB,"clean_wafer",90,64,"silicon","solvent_wipe","silicon_wafer*8","")
                .input(DEIONIZED_WATER.fluid(),100);
        add(INDUSTRIAL_EXTRUDER,"pet_board",400,110,"pet_granules*3","copper_plate*2","insulated_board*6","")
                .input(INSULATING_VARNISH.fluid(),100).at(400,470);
    }

    private static void registerRefinery() {
        // Append to keep all old template keys and numeric recipe positions stable.
        add(ASSEMBLY_LINE,"steam_turbine",180,88,"steel_ingot*8","impeller*2","steam_turbine","")
                .third("electric_motor*2").more("machine_frame","coil*4","bearing*4","power_board").tier(1);
        add(ASSEMBLY_LINE,"fractionator",240,96,"distiller","stainless_steel*8","fractionator","")
                .third("machine_frame*2").more("electric_motor*2","steel_ingot*6","fluid_pipe*6","lab_glass*2","control_board").tier(3);
        add(ASSEMBLY_LINE,"air_separator",220,96,"compressor","filter_press","air_separator","")
                .third("steel_ingot*8").more("electric_motor*2","machine_frame*2","fluid_pipe*4","bearing*4","power_board").tier(3);
        add(ASSEMBLY_LINE,"autoclave",280,112,"fluid_tank*2","stainless_steel*8","autoclave","")
                .third("machine_frame*2").more("electric_motor*2","steel_ingot*6","copper_plate*8","fluid_pipe*4","control_board").tier(3);
        add(ASSEMBLY_LINE,"chip_fab",320,128,"silicon*4","lab_glass*6","chip_fab","")
                .third("stainless_steel*8").more("servo_motor*2","machine_frame*2","copper_wire*16","ceramic_membrane*2","control_board").tier(4);
        add(ASSEMBLY_LINE,"cryocooler",320,128,"air_separator","heat_exchanger*2","cryocooler","")
                .third("stainless_steel*10").more("servo_motor*2","machine_frame*2","copper_plate*16","fluid_pipe*8","power_board").tier(4);

        add(ASSEMBLY_LINE,"pumpjack",1200,192,"steel_ingot*48","stainless_steel*32","pumpjack","")
                .third("titanium_ingot*12").more("machine_frame*8","sealed_drive*2","process_controller*2",
                        "bearing*16","iron_gear*12","fluid_pipe*24","capacitor_bank*4","lubricant*8","power_cable*16").tier(8);
        add(ASSEMBLY_LINE,"oil_column",1000,176,"fractionator","heat_exchanger*3","oil_column","")
                .third("stainless_steel*24").more("copper_plate*32","fluid_tank*4","fluid_pipe*24","process_controller*2",
                        "ceramic_membrane*4","titanium_ingot*8","machine_frame*6").tier(8);
        add(ASSEMBLY_LINE,"reformer",1200,192,"flow_reactor","autoclave","catalytic_reformer","")
                .third("titanium_ingot*18").more("stainless_steel*24","heat_exchanger*2","sealed_drive*2",
                        "process_controller*3","lab_glass*12","fluid_pipe*16","capacitor_bank*4").tier(9);
        add(ASSEMBLY_LINE,"aromatics",1400,192,"stirred_reactor","chemical_reactor*2","aromatic_reactor","")
                .third("titanium_ingot*20").more("stainless_steel*28","sealed_drive*2","ceramic_membrane*6",
                        "process_controller*4","polyester_sheet*8","fluid_pipe*16","heat_exchanger*2").tier(9);
        add(ASSEMBLY_LINE,"extruder",1600,208,"rolling_mill*2","laminator","industrial_extruder","")
                .third("sealed_drive*4").more("stainless_steel*40","titanium_ingot*24","process_controller*4",
                        "bearing*24","iron_gear*16","polystyrene*8","synthetic_rubber*4","power_cable*24",
                        "gearbox*2").tier(10);
        add(ASSEMBLY_LINE,"genset",1800,224,"pm_turbine","sealed_drive*4","diesel_genset","")
                .third("titanium_ingot*24").more("stainless_steel*48","battery_rack*2","gearbox*4","fluid_pipe*32",
                        "polymer_seal*8","insulated_board*4","process_controller*4","sealed_winding*12","power_cable*32").tier(10);

        // These are abstract game batches. Each branch has a separate route for its bottom cut.
        add(PUMPJACK,"extract_crude",200,96,"","","","").product(CRUDE_OIL.fluid(),1000);
        fluid(OIL_COLUMN,"crude_cut",400,96,CRUDE_OIL.fluid(),1000,NAPHTHA.fluid(),400)
                .extra(OIL_BOTTOMS.fluid(),600).at(480,101);
        add(OIL_COLUMN,"bottoms",300,80,"","","bitumen*2","")
                .input(OIL_BOTTOMS.fluid(),600).product(DIESEL.fluid(),350).extra(HEAVY_OIL.fluid(),250).at(535,101);
        add(LAMINATOR,"tar_wrap",120,28,"bitumen","copper_wire*4","power_cable*8","").at(360,180);
        add(AUTOCLAVE,"reforming_core",500,56,"catalyst*2","ceramic_membrane","reforming_core","")
                .input(DEIONIZED_WATER.fluid(),250);
        add(CHEMICAL_REACTOR,"coupling_core",500,64,"oxide_bed","silica_powder*2","coupling_core","")
                .input(DEIONIZED_WATER.fluid(),250);
        fluid(CATALYTIC_REFORMER,"reforming",2*HOUR,96,NAPHTHA.fluid(),400,REFORMATE.fluid(),350)
                .extra(LIGHT_OIL.fluid(),50).module("reforming_core").at(510,400);
        fluid(OIL_COLUMN,"benzene_cut",HOUR,84,REFORMATE.fluid(),350,BENZENE.fluid(),150)
                .extra(AROMATIC_CUT.fluid(),200).at(395,101);
        fluid(OIL_COLUMN,"split_cut",HOUR,84,AROMATIC_CUT.fluid(),200,TOLUENE.fluid(),100)
                .extra(XYLENES.fluid(),100).at(415,101);
        fluid(AROMATIC_REACTOR,"styrene",3*HOUR,108,BENZENE.fluid(),150,STYRENE.fluid(),250)
                .cofeed(OLEFIN_FEED.fluid(),100).module("coupling_core").at(405,210);
        fluid(AROMATIC_REACTOR,"enamel",HOUR,72,TOLUENE.fluid(),100,INSULATING_VARNISH.fluid(),200)
                .cofeed(ALKYD_VARNISH.fluid(),100).at(328,101);
        add(AROMATIC_REACTOR,"terephthalate",2*HOUR,96,"","","terephthalate*2","")
                .input(XYLENES.fluid(),100).cofeed(OXYGEN.fluid(),100).module("coupling_core").at(420,250);
        add(POLYMER_REACTOR,"polystyrene",2*HOUR,72,"","","polystyrene*4","")
                .input(STYRENE.fluid(),250).cofeed(DEIONIZED_WATER.fluid(),250).product(DISTILLED_WATER.fluid(),200).at(360,190);
        add(POLYMER_REACTOR,"rubber",3*HOUR,88,"","","synthetic_rubber*4","")
                .input(STYRENE.fluid(),250).cofeed(OLEFIN_FEED.fluid(),200).at(365,240);
        add(INDUSTRIAL_EXTRUDER,"seals",600,112,"synthetic_rubber*2","activated_carbon","polymer_seal*8","").at(398,580);
        add(INDUSTRIAL_EXTRUDER,"boards",800,128,"terephthalate*2","polyester_sheet*4","insulated_board*4","")
                .input(INSULATING_VARNISH.fluid(),200).at(405,450);
        add(INDUSTRIAL_EXTRUDER,"cables",300,80,"polystyrene*2","copper_wire*8","power_cable*24","").at(390,330);
        add(DIESEL_GENSET,"diesel",20,0,"","","","").input(DIESEL.fluid(),10).generate(3840);
    }

    private static void registerOrganics() {
        Fluid distilled=DISTILLED_WATER.fluid();
        Fluid oil=VEGETABLE_OIL.fluid(), acids=FATTY_ACIDS.fluid(), glycerol=GLYCEROL.fluid();
        // Keep the original program order. Feedstocks are available before research VI.
        add(FILTER_PRESS,"press_seed",400,18,"minecraft:pumpkin_seeds*8","","seed_cake*2","")
                .product(CRUDE_SEED_OIL.fluid(),1000);
        add(CENTRIFUGE,"clarify",600,24,"activated_carbon","","","tailings")
                .input(CRUDE_SEED_OIL.fluid(),1000).product(oil,900);
        add(CHEMICAL_MIXER,"compost",240,12,"seed_cake*2","gypsum","fertilizer*2","").input(FluidRegistry.WATER,250);
        add(SOLVENT_EXTRACTOR,"fruit",400,16,"minecraft:apple*4","","","")
                .input(distilled,500).product(FRUIT_EXTRACT.fluid(),500);
        add(EVAPORATOR,"malate",600,28,"","","malic_acid*2","")
                .input(FRUIT_EXTRACT.fluid(),500).product(distilled,400).at(376,101);

        // Dedicated supported catalysts occupy the module socket and are reusable.
        add(AUTOCLAVE,"acid_beads",600,42,"binder_resin","ceramic_membrane","acid_beads*2","")
                .input(DEIONIZED_WATER.fluid(),250).at(370,230);
        add(CHEMICAL_REACTOR,"oxide_bed",700,40,"zinc_ingot","alumina","oxide_bed*2","")
                .input(OXYGEN.fluid(),500).at(510,101);
        fluid(HYDROLYSIS_REACTOR,"hydrolysis",3*HOUR,48,oil,900,acids,900)
                .cofeed(distilled,300).extra(glycerol,300).module("acid_beads").at(418,620);
        add(STIRRED_REACTOR,"soap",HOUR,32,"lime","","calcium_soap*2","")
                .input(acids,300).cofeed(distilled,100).product(FluidRegistry.WATER,100).at(350,101);
        fluid(STIRRED_REACTOR,"esterify",2*HOUR,40,acids,300,ESTER_BLEND.fluid(),500)
                .cofeed(glycerol,300).extra(distilled,100).module("acid_beads").at(385,150);
        add(SOLVENT_EXTRACTOR,"grease",400,24,"calcium_soap","","lubricant*6","").input(oil,300);
        add(POLYCONDENSER,"polyester",6*HOUR,64,"malic_acid*2","","","")
                .input(glycerol,300).product(POLYESTER_RESIN.fluid(),600).extra(distilled,150)
                .module("oxide_bed").at(405,45);
        add(POLYCONDENSER,"alkyd",9*HOUR,72,"malic_acid*2","","","")
                .input(ESTER_BLEND.fluid(),500).product(ALKYD_VARNISH.fluid(),800).extra(distilled,150)
                .module("oxide_bed").at(430,30);
        add(LAMINATOR,"composite",400,48,"silica_powder*2","minecraft:paper*4","dielectric_panel*8","")
                .input(POLYESTER_RESIN.fluid(),600).at(395,400);
        add(DRYING_CABINET,"insulate",500,24,"copper_wire*8","minecraft:iron_ingot*2","coil*4","")
                .input(ALKYD_VARNISH.fluid(),400).at(360,101);

        add(LAMINATOR,"sheet",360,48,"lab_glass*2","minecraft:paper*4","polyester_sheet*4","")
                .input(POLYESTER_RESIN.fluid(),600).at(385,340);
        add(DRYING_CABINET,"winding",320,32,"coil*2","","sealed_winding*2","")
                .input(ALKYD_VARNISH.fluid(),400).at(355,101);
        add(ASSEMBLY_LINE,"agitator_head",180,96,"servo_motor","impeller*2","agitator_head","").third("stainless_steel*2").tier(6);
        add(ASSEMBLY_LINE,"hydrolysis_reactor",240,112,"autoclave","process_controller","hydrolysis_reactor","").third("titanium_ingot*4").more("stainless_steel*14","fluid_pipe*8","heat_exchanger","machine_frame*3").tier(6);
        add(ASSEMBLY_LINE,"stirred_reactor",200,96,"chemical_mixer","logic_chip*2","stirred_reactor","").third("stainless_steel*4").more("bearing*8","fluid_pipe*8","machine_frame*3","precision_board").tier(6);
        add(ASSEMBLY_LINE,"reflux_head",180,96,"heat_exchanger","lab_glass*2","reflux_head","").third("copper_plate*4").tier(7);
        add(ASSEMBLY_LINE,"polycondenser",250,120,"polymer_reactor","process_controller","polycondenser","").third("titanium_ingot*4").more("stainless_steel*16","heat_exchanger*2","logic_chip*6","fluid_pipe*12","machine_frame*4").tier(7);
        add(ASSEMBLY_LINE,"sealed_drive",160,96,"servo_motor","sealed_winding*2","sealed_drive","").third("polyester_sheet*2").tier(7);

        // Append modes to preserve existing program indices and template keys.
        pcb("pcb_chip",Circuit.CHIP,240,64);
        pcb("pcb_power",Circuit.POWER,320,72);
        pcb("pcb_control",Circuit.CONTROL,400,80);
        pcb("pcb_precision",Circuit.PRECISION,560,128).tier(6);
    }

    private static Run pcb(String key,Circuit c,int ticks,int fe) {
        return add(ASSEMBLY_LINE,key,ticks,fe,"copper_clad*4",c.component+"*4",c.result+"*4","")
                .stencil(c.mask).more("etching_gel*4","solder*"+(4*c.contacts),
                        "resistor*"+(4*c.missing(0,false)),"transistor*"+(4*c.missing(0,true)));
    }
}
