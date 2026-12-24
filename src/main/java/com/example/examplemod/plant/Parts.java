package com.example.examplemod.plant;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.ItemBase;
import com.example.examplemod.pcb.Circuit;
import com.example.examplemod.pcb.SolderingIron;

public final class Parts {
    private Parts() {}

    public static void register() {
        new SolderingIron();
        for (FactoryOrder order:FactoryOrder.ALL)
            new ItemBase(order.key,ExampleMod.CREATIVE_TAB);
        new com.example.examplemod.health.FieldKit();
        new com.example.examplemod.health.PlantMask();
        for (Circuit circuit : Circuit.values()) {
            new ItemBase(circuit.mask, ExampleMod.MACHINES_TAB).setMaxStackSize(1);
            new ItemBase(circuit.etched, ExampleMod.MACHINES_TAB).setMaxStackSize(1);
        }
        for (Mineral mineral : Mineral.values()) {
            for (String prefix : new String[]{"", "crushed_", "powder_", "grade_"})
                new ItemBase(prefix + mineral.id, ExampleMod.CREATIVE_TAB);
        }
        for (String name : new String[] {
                "bandage", "splint", "clean_wrap", "repair_patch", "support_mesh", "reserve_cell",
                "ammonium_bicarbonate", "bicarbonate", "ammonium_salt", "urea", "amino_resin",
                "medical_gauze", "foam_prepolymer", "pu_foam", "amide_mix", "polyamide", "nylon_fibre",
                "hydrogel", "echo_lattice", "orbit_sample",
                "clean_cassiterite",
                "crude_tin",
                "coke",
                "copper_oxide",
                "copper_matte",
                "anode_copper",
                "sulfur_cake",
                "anode_slime",
                "silver_ingot",
                "chromite_charge",
                "clean_pyrite",
                "zinc_oxide",
                "leach_electrolyte",
                "zinc_leachate",
                "zinc_sulfate",
                "dry_bauxite",
                "aluminate_pulp",
                "aluminate",
                "red_mud",
                "al_hydroxide",
                "bath_charge",
                "nd_precipitate",
                "bittern",
                "magnesium_salt",
                "magnesium_ingot",
                "titanium_feed",
                "titanium_sponge",
                "technical_silicon",
                "resistor",
                "transistor",
                "lead_frame",
                "iron_fines",
                "copper_grit",
                "crushed_witherite",
                "barium_concentrate",
                "dry_borax",
                "borate_flux",
                "green_pellets",
                "iron_pellets",
                "furnace_slag",
                "basic_flux",
                "bronze_ingot",
                "brass_ingot",
                "magnalium_ingot",
                "titanium_alloy",
                "kerogen_concentrate",
                "shale_ash",
                "shale_char",
                "slag_sand",
                "slag_cement",
                "firebrick",
                "gold_sand",
                "gold_concentrate",
                "dore",
                "diamond_grit",
                "blue_filter",
                "emerald_prism",
                "photocell",
                "optical_sorter",
                "tailings",
                "rare_earth_concentrate",
                "neodymium_oxide",
                "neodymium_ingot",
                "ferroboron",
                "ndfeb_blank",
                "neodymium_magnet",
                "servo_motor",
                "cast_iron",
                "steel_ingot",
                "stainless_steel",
                "tin_ingot",
                "zinc_ingot",
                "aluminium_ingot",
                "titanium_ingot",
                "ferrochrome",
                "alumina",
                "lab_glass",
                "borax",
                "activated_carbon",
                "salt",
                "potash_salt",
                "calcium_salt",
                "soda",
                "chalk",
                "fertilizer",
                "sulfur",
                "lime",
                "gypsum",
                "polymer",
                "lubricant",
                "silicon",
                "silicon_wafer",
                "copper_clad", "etching_gel", "solder", "chip_die",
                "power_board", "control_board", "precision_board",
                "microchip",
                "controller",
                "catalyst",
                "test_tube",
                "flask",
                "beaker",
                "balance",
                "ph_meter",
                "conductometer",
                "spectrometer",
                "chromatograph",
                "mass_spec",
                "xrf",
                "electron_scope",
                "sodium_silicate",
                "silica_gel",
                "silica_powder",
                "ceramic_membrane",
                "binder_resin",
                "dielectric_panel",
                "logic_chip",
                "process_controller",
                "seed_cake",
                "malic_acid",
                "acid_beads",
                "oxide_bed",
                "calcium_soap",
                "polyester_sheet",
                "sealed_winding",
                "sealed_drive",
                "bitumen",
                "reforming_core",
                "coupling_core",
                "polystyrene",
                "synthetic_rubber",
                "terephthalate",
                "polymer_seal",
                "insulated_board",
                "acetylene_charge",
                "polyethylene",
                "polypropylene",
                "pet_granules",
                "vinyl_binder",
                "filter_cloth",
                "solvent_wipe",
                "wet_starch", "starch", "filter_paper", "silicate_gel", "zeolite",
                "dextrin", "fibreboard", "sorbent_cartridge", "plasticized_sheet",
                "pva_powder", "barrier_film", "hybrid_laminate", "circuit_substrate",
                "belt_web", "tool_billet", "gear_blank", "encoder_disc", "gearbox", "reinforced_cord",
                "traction_belt", "echo_shard", "pulse_cell", "pulse_charge", "survey_prism",
                "ore_scanner", "drill_head", "gantry"
        }) new ItemBase(name, ExampleMod.CREATIVE_TAB);
        for (String pack:Technology.PACKS) new ItemBase(pack,ExampleMod.CREATIVE_TAB);
        new PipeInsulation();
        new LabNotebook();
        new AssemblyPlan();
        new OilProbe();
        new AcetyleneTorch();
        new WeldingGoggles();
    }
}
