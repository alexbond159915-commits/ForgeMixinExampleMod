package com.example.examplemod.plant;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Compute a proposed batch on copies. No input is removed until every output fits. */
final class Batch {
    final ItemStack first, second;
    FluidStack main, side;
    int water;
    Batch(Programs.Run recipe) {
        first = recipe.result.copy();
        second = recipe.byproduct.copy();
        main = recipe.output == null ? null : recipe.output.copy();
        side = recipe.secondary == null ? null : recipe.secondary.copy();
    }

    boolean prepare(Programs.Run r, FluidStack fluid, int kelvin) {
        if (r.operation.isEmpty()) return true;
        Blend b = new Blend(fluid);
        switch (r.operation) {
            case "exchange":
                water = 100;
                return true;
            case "sol_gel":
                // Na2SiO3 + CO2 -> hydrated silica and carbonate in the filtrate.
                b = new Blend(null);
                b.c[2] = 250;
                break;
            case "osmosis":
                // 750 mB permeate + 250 mB retentate. All dissolved salts remain on the side.
                if (!b.clearForOsmosis(kelvin) || !b.scale(4,1)) return false;
                side=b.stack(side.amount);
                return true;
            case "brine":
                b.c[0] = 4000;
                break;
            case "dilute":
                if (!b.scale(1,2)) return false;
                water = 500;
                break;
            case "evaporate":
                if (!b.scale(2,1)) return false;
                break;
            case "precipitate":
                if (b.precipitate() == 0) return false;
                break;
            case "filter":
                if (b.c[4] < 250) return false;
                b.c[4] -= 250;
                break;
            case "crystal0": case "crystal1": case "crystal2":
                int index = r.operation.charAt(7) - '0';
                if (b.c[index] < 250 + b.saturation(index, kelvin)) return false;
                b.c[index] -= 250;
                break;
            default:
                int i;
                switch (r.operation) {
                    case "salt": i = 0; break;
                    case "potash_salt": i = 1; break;
                    case "soda": i = 2; break;
                    case "calcium_salt": i = 3; break;
                    default: return false;
                }
                if (b.c[i] + 250 > b.saturation(i,kelvin)) return false;
                b.c[i] += 250;
        }
        main = b.stack(main.amount);
        return true;
    }
}
