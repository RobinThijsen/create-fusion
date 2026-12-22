package io.github.robinthijsen.createfusion.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;

/** Models that move on their own. Their front faces south, like Create's half shaft. */
public class CFPartialModels {
    /** The blades and the shaft. */
    public static final PartialModel TURBINE_ROTOR = PartialModel.of(CreateFusion.id("block/fusion_turbine/rotor"));

    /** Has to run before the models are loaded. */
    public static void register() {}
}
