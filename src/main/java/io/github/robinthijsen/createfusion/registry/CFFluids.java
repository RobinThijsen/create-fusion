package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import java.util.function.Supplier;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.FluidEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.fuel.StoredFluid;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;

public class CFFluids {
    public static final FluidEntry<StoredFluid> HEAVY_WATER = fluid("heavy_water", () -> CFItems.HEAVY_WATER_BUCKET.get());
    public static final FluidEntry<StoredFluid> DEUTERIUM = fluid("deuterium", () -> CFItems.DEUTERIUM_BUCKET.get());
    public static final FluidEntry<StoredFluid> TRITIUM = fluid("tritium", () -> CFItems.TRITIUM_BUCKET.get());

    /** Ash of the plasma. */
    public static final FluidEntry<StoredFluid> HELIUM = fluid("helium", () -> Items.AIR);
    /** Only just above absolute zero. */
    public static final FluidEntry<StoredFluid> LIQUID_HELIUM = fluid("liquid_helium", () -> Items.AIR);
    /** Under pressure, or it would be steam: it never leaves the pipes. */
    public static final FluidEntry<StoredFluid> HOT_WATER = fluid("hot_water", () -> Items.AIR);

    private static FluidEntry<StoredFluid> fluid(String name, Supplier<? extends Item> bucket) {
        ResourceLocation still = CreateFusion.id("block/" + name);
        ResourceLocation flowing = CreateFusion.id("block/" + name + "_flow");
        return REGISTRATE.virtualFluid(name, still, flowing, CreateRegistrate::defaultFluidType,
                        p -> new StoredFluid(p, true, bucket), p -> new StoredFluid(p, false, bucket))
                .register();
    }

    /** The entries themselves point to the flowing variant, which must not end up in tanks. */
    public static FluidStack stack(FluidEntry<StoredFluid> fluid, int amount) {
        return new FluidStack(fluid.<StoredFluid>getSource(), amount);
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
