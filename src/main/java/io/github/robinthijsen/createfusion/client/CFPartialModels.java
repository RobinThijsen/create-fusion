package io.github.robinthijsen.createfusion.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;

/** Models that move on their own. */
public class CFPartialModels {
    /** Propellers of the turbines, one for each width. */
    private static final PartialModel[] TURBINE_ROTORS = {turbine("rotor_1"), turbine("rotor_2"), turbine("rotor_3")};
    /** What holds them on the boiler, and does not turn. */
    private static final PartialModel[] TURBINE_SUPPORTS = {turbine("support_1"), turbine("support_2"), turbine("support_3")};
    /** Shaft with a gear, for the turbines that have no block in the middle. */
    public static final PartialModel TURBINE_PINION = turbine("pinion");
    /** Pointing up, on the south side. */
    public static final PartialModel DIVERTOR_NEEDLE = PartialModel.of(CreateFusion.id("block/divertor_port/needle"));

    /** Along z, in the middle of the block. */
    public static final PartialModel WIRE_DRAWER_ROLLER = PartialModel.of(CreateFusion.id("block/wire_drawer/roller"));

    public static PartialModel turbineRotor(int width) {
        return TURBINE_ROTORS[Math.clamp(width, 1, TURBINE_ROTORS.length) - 1];
    }

    public static PartialModel turbineSupport(int width) {
        return TURBINE_SUPPORTS[Math.clamp(width, 1, TURBINE_SUPPORTS.length) - 1];
    }

    private static PartialModel turbine(String name) {
        return PartialModel.of(CreateFusion.id("block/fusion_turbine/" + name));
    }

    /** Has to run before the models are loaded. */
    public static void register() {}
}
