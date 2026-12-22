package io.github.robinthijsen.createfusion.fuel;

import java.util.function.Supplier;

import com.simibubi.create.content.fluids.VirtualFluid;

import net.minecraft.world.item.Item;

/** Fluid that only exists in tanks and pipes but, unlike Create's virtual fluids, can have a bucket. */
public class StoredFluid extends VirtualFluid {
    private final Supplier<? extends Item> bucket;

    public StoredFluid(Properties properties, boolean source, Supplier<? extends Item> bucket) {
        super(properties, source);
        this.bucket = bucket;
    }

    @Override
    public Item getBucket() {
        return bucket.get();
    }
}
