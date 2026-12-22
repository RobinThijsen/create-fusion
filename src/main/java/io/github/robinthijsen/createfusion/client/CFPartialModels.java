package io.github.robinthijsen.createfusion.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;

/** Models that move on their own. */
public class CFPartialModels {
    /** Rotors of the turbines, one for each width. */
    private static final PartialModel[] TURBINE_ROTORS = {turbine("rotor_1"), turbine("rotor_2"), turbine("rotor_3")};
    /** Shaft with a gear, for the turbines that have no block in the middle. */
    public static final PartialModel TURBINE_PINION = turbine("pinion");
    /** Pointing up, on the south side. */
    public static final PartialModel DIVERTOR_NEEDLE = PartialModel.of(CreateFusion.id("block/divertor_port/needle"));

    public static PartialModel turbineRotor(int width) {
        return TURBINE_ROTORS[Math.clamp(width, 1, TURBINE_ROTORS.length) - 1];
    }

    private static PartialModel turbine(String name) {
        return PartialModel.of(CreateFusion.id("block/fusion_turbine/" + name));
    }

    /** Has to run before the models are loaded. */
    public static void register() {}
}
