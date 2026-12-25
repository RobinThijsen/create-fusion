package io.github.robinthijsen.createfusion;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config, stored with each world. */
public class CFConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue NOMINAL_POWER = BUILDER
            .comment("Stress capacity, in SU, that the smallest reactor gives at its nominal power through four blocks of turbine. The others give 2, 4 and 8 times as much, with as many more.")
            .defineInRange("nominalPower", 4_194_304, 0, 268_435_456);

    public static final ModConfigSpec.IntValue DISRUPTION_DAMAGE = BUILDER
            .comment("Number of casing blocks destroyed when the plasma of the smallest reactor collapses. Bigger ones lose up to 4 times as many.")
            .defineInRange("disruptionDamage", 3, 0, 20);

    public static final ModConfigSpec.IntValue TILE_LIFETIME = BUILDER
            .comment("Seconds until alloy divertors need another tile, at nominal power in the smallest reactor. They take four tiles' worth of wear. It is also how long a wall lasts once they are worn out. Up to 4 times less in bigger reactors.")
            .defineInRange("tileLifetime", 300, 1, 86_400);

    public static final ModConfigSpec.IntValue COOLING_TIME = BUILDER
            .comment("Seconds an activated item has to spend in a cooling cask.")
            .defineInRange("coolingTime", 600, 1, 86_400);

    public static final ModConfigSpec.BooleanValue RADIATION = BUILDER
            .comment("Whether carrying activated items makes players sick.")
            .define("radiation", true);

    public static final ModConfigSpec.IntValue CONTROL_DESK_RANGE = BUILDER
            .comment("Blocks between a control desk and its reactor controller, at most. Both have to be loaded.")
            .defineInRange("controlDeskRange", 128, 1, 512);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
