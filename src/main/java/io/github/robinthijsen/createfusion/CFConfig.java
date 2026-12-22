package io.github.robinthijsen.createfusion;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config, stored with each world. */
public class CFConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue NOMINAL_POWER = BUILDER
            .comment("Stress capacity, in SU, of a reactor running at its nominal power. Shared between its turbines.")
            .defineInRange("nominalPower", 4_194_304, 0, 268_435_456);

    public static final ModConfigSpec.IntValue DISRUPTION_DAMAGE = BUILDER
            .comment("Number of casing blocks destroyed when the plasma collapses.")
            .defineInRange("disruptionDamage", 3, 0, 20);

    public static final ModConfigSpec.IntValue LINING_LIFETIME = BUILDER
            .comment("Seconds a lining plate, or a wall without lining, lasts at nominal power.")
            .defineInRange("liningLifetime", 300, 1, 86_400);

    public static final ModConfigSpec.IntValue COOLING_TIME = BUILDER
            .comment("Seconds an activated item has to spend in a cooling cask.")
            .defineInRange("coolingTime", 600, 1, 86_400);

    public static final ModConfigSpec.BooleanValue RADIATION = BUILDER
            .comment("Whether carrying activated items makes players sick.")
            .define("radiation", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
