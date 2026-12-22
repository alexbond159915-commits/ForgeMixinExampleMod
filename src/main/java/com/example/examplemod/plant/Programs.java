package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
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

    // One Minecraft day is 24,000 server ticks. Sleep does not advance a batch.
    public static final int HOUR=24000/24;

    public static boolean is(ItemStack stack, String name) {
        return !stack.isEmpty() && stack.getItem() == Item.getByNameOrId(ExampleMod.MODID + ":" + name);
    }

    private static ItemStack part(String text) {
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
        public int temperature, pressure = 101, generation, enthalpy;
        public FluidStack feed, cofeed, output, secondary;
        public ItemStack requiredModule=ItemStack.EMPTY;
        Run cofeed(Fluid f, int n) { cofeed=new FluidStack(f,n); return this; }
        Run module(String id) { requiredModule=part(id); return this; }
        public String operation = "";
        public int tier;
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
        Run at(int t, int p) { temperature = t; pressure = p; return this; }
        Run input(Fluid f, int n) { feed = new FluidStack(f,n); return this; }
        Run product(Fluid f, int n) { output = new FluidStack(f,n); return this; }
        Run extra(Fluid f, int n) { secondary = new FluidStack(f,n); return this; }
        Run generate(int fe) { generation = fe; return this; }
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
        add(ARC_FURNACE,"malachite",90,25,"grade_malachite","minecraft:coal","copper_ingot","").at(800,101).extra(CARBON_DIOXIDE.fluid(),100);
        add(ARC_FURNACE,"chalcopyrite",110,30,"grade_chalcopyrite*2","minecraft:coal","copper_ingot*2","raw_iron").at(1150,101);
        for (String id : new String[]{"magnetite","hematite"})
            add(ARC_FURNACE,id,90,28,"grade_"+id,"minecraft:coal","minecraft:iron_ingot","").at(1200,101);
        add(ARC_FURNACE,"tin",75,23,"grade_cassiterite","minecraft:coal","tin_ingot","").at(930,101);
        add(ARC_FURNACE,"chrome",110,40,"grade_chromite","minecraft:coal","ferrochrome","").at(1450,101);
        add(ARC_FURNACE,"lime",70,22,"grade_calcite","","lime","").at(1080,101).extra(CARBON_DIOXIDE.fluid(),250);
        add(ARC_FURNACE,"glass",85,25,"grade_rock_quartz*2","borax","lab_glass*3","").at(1280,101);
        add(ARC_FURNACE,"ceramic",70,18,"minecraft:clay_ball*3","tailings","ceramic*3","").at(990,101);
        add(ARC_FURNACE,"silicon",135,55,"grade_rock_quartz","minecraft:coal*2","silicon","").at(1620,101);
        add(ARC_FURNACE,"shale",90,28,"grade_oil_shale*2","","activated_carbon","").product(SHALE_OIL.fluid(),1000).at(710,101);
        add(DRYING_CABINET,"carbon",70,12,"minecraft:coal","","activated_carbon","").at(520,101);
        add(DRYING_CABINET,"bauxite",80,17,"grade_bauxite","","alumina","tailings").at(480,101);
        add(DRYING_CABINET,"gypsum",60,14,"gypsum","","minecraft:brick*2","").at(450,101);
        add(CENTRIFUGE,"pyrite",100,28,"grade_pyrite*2","","sulfur","raw_iron");
        add(CENTRIFUGE,"salt",80,18,"grade_halite*2","","salt*3","potash_salt");
        add(WASHER,"brine",80,15,"grade_halite*2","","salt*2","calcium_salt").input(water,200);
        add(ELECTROLYZER,"aluminium",170,48,"alumina","grade_fluorite","aluminium_ingot*2","").at(1050,101);
        add(ELECTROLYZER,"zinc",110,26,"grade_sphalerite","","zinc_ingot","sulfur");
        add(ELECTROLYZER,"titanium",180,64,"grade_rutile*2","aluminium_ingot","titanium_ingot","alumina");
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
        add(CHIP_FAB,"chip",100,48,"silicon_wafer","copper_wire*2","microchip*2","").input(LIQUID_NITROGEN.fluid(),50);
        add(CHIP_FAB,"control",120,40,"microchip*2","polymer","controller","");

        add(ASSEMBLY_LINE,"pump",140,64,"impeller","electric_motor","water_pump","").third("machine_frame");
        add(ASSEMBLY_LINE,"bank",160,80,"copper_plate*8","minecraft:paper*8","capacitor_bank","").third("machine_frame");
        add(ASSEMBLY_LINE,"cable",55,64,"copper_wire*4","minecraft:paper*2","power_cable*8","").third("minecraft:slime_ball");
        add(ASSEMBLY_LINE,"tank",85,64,"iron_plate*4","copper_plate","fluid_tank","").third("machine_frame");
        add(ASSEMBLY_LINE,"motor",90,72,"coil*3","bearing*3","electric_motor*2","").third("steel_ingot*2");
        add(ASSEMBLY_LINE,"controller",70,96,"microchip*3","polymer","controller*2","").third("tin_ingot");
        add(ASSEMBLY_LINE,"board",90,96,"silicon_wafer*2","copper_wire*3","microchip*4","").third("tin_ingot");
        add(ASSEMBLY_LINE,"coil",55,64,"copper_wire*6","minecraft:iron_ingot*2","coil*2","").third("polymer");

        // The eight original keys remain available on unresearched and legacy cards.
        add(ASSEMBLY_LINE,"magnetizer",160,96,"capacitor_bank","coil*4","magnetizer","").third("steel_ingot*4").tier(1);
        add(ASSEMBLY_LINE,"servo",110,96,"neodymium_magnet*2","coil*2","servo_motor","").third("bearing*2").tier(2);
        add(ASSEMBLY_LINE,"high_speed",220,128,"centrifuge","servo_motor*2","high_speed_centrifuge","").third("stainless_steel*4").tier(2);
        add(ASSEMBLY_LINE,"pm_turbine",240,128,"steam_turbine","neodymium_magnet*4","pm_turbine","").third("coil*4").tier(2);

        // A simplified rare-earth stream from the existing apatite deposits.
        add(CENTRIFUGE,"rare_earth",160,32,"grade_apatite*6","","rare_earth_concentrate","tailings*5");
        add(SOLVENT_EXTRACTOR,"nd_extract",120,36,"rare_earth_concentrate*2","","neodymium_oxide","tailings")
                .input(DISTILLED_WATER.fluid(),250);
        add(ELECTROLYZER,"nd_metal",180,64,"neodymium_oxide","grade_fluorite","neodymium_ingot","")
                .at(1280,101).extra(OXYGEN.fluid(),100);
        add(ARC_FURNACE,"ferroboron",110,48,"cast_iron*2","borax","ferroboron*2","tailings").at(1550,101);
        add(ARC_FURNACE,"ndfeb",140,56,"ferroboron*3","neodymium_ingot","ndfeb_blank*4","").at(1460,101);
        add(MAGNETIZER,"ferrite",20,64,"ferrite_magnet_blank","","ferrite_magnet","");
        add(MAGNETIZER,"ndfeb",60,128,"ndfeb_blank","","neodymium_magnet","");

        // Match the standard rotor's output at twice the throughput. The higher
        // speed also recovers the same concentrate from a smaller apatite batch.
        add(HIGH_SPEED_CENTRIFUGE,"rutile",40,44,"powder_rutile*2","","grade_rutile*2","tailings");
        add(HIGH_SPEED_CENTRIFUGE,"pyrite",50,56,"grade_pyrite*2","","sulfur","raw_iron");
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
        add(PRECISION_FAB,"logic",140,96,"silicon_wafer*2","copper_wire*3","logic_chip*4","")
                .input(DEIONIZED_WATER.fluid(),250);
        add(PRECISION_FAB,"wafers",75,64,"silicon","activated_carbon","silicon_wafer*6","")
                .input(DEIONIZED_WATER.fluid(),100);
        add(ASSEMBLY_LINE,"flow_reactor",160,96,"chemical_reactor","servo_motor","flow_reactor","").third("stainless_steel*4").tier(3);
        add(ASSEMBLY_LINE,"membrane_unit",135,96,"filter_press","ceramic_membrane","membrane_unit","").third("water_pump").tier(3);
        add(ASSEMBLY_LINE,"polymer_reactor",210,128,"autoclave","servo_motor*2","polymer_reactor","").third("ceramic_membrane*2").tier(4);
        add(ASSEMBLY_LINE,"laminator",155,112,"rolling_mill","servo_motor","laminator","").third("binder_resin*2").tier(4);
        add(ASSEMBLY_LINE,"precision_fab",240,144,"chip_fab","dielectric_panel*4","precision_fab","").third("servo_motor*2").tier(5);
        add(ASSEMBLY_LINE,"processor",120,128,"logic_chip*2","controller","process_controller","").third("dielectric_panel").tier(5);

        registerOrganics();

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
        for (Plant kind : Plant.values()) if (list(kind).isEmpty())
            add(kind,kind.id,1,0,"","","","");
        for (int level=1;level<=AssemblyPlan.MAX_TIER;level++) {
            if (get(LAB_BENCH,manualCount(LAB_BENCH)+level-1).tier!=level)
                throw new IllegalStateException("Lab sequence missing level "+level);
        }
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
        add(ASSEMBLY_LINE,"hydrolysis_reactor",240,112,"autoclave","process_controller","hydrolysis_reactor","").third("titanium_ingot*4").tier(6);
        add(ASSEMBLY_LINE,"stirred_reactor",200,96,"chemical_mixer","logic_chip*2","stirred_reactor","").third("stainless_steel*4").tier(6);
        add(ASSEMBLY_LINE,"reflux_head",180,96,"heat_exchanger","lab_glass*2","reflux_head","").third("copper_plate*4").tier(7);
        add(ASSEMBLY_LINE,"polycondenser",250,120,"polymer_reactor","process_controller","polycondenser","").third("titanium_ingot*4").tier(7);
        add(ASSEMBLY_LINE,"sealed_drive",160,96,"servo_motor","sealed_winding*2","sealed_drive","").third("polyester_sheet*2").tier(7);
    }
}
