package io.github.robinthijsen.createfusion.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;

/** Models that move on their own. */
public class CFPartialModels {
    /** Upright: the blades and the crown gear. */
    public static final PartialModel TURBINE_ROTOR = PartialModel.of(CreateFusion.id("block/fusion_turbine/rotor"));
    /** Along the south axis, with the gear that meets the crown. */
    public static final PartialModel TURBINE_SHAFT = PartialModel.of(CreateFusion.id("block/fusion_turbine/shaft"));

    /** Has to run before the models are loaded. */
    public static void register() {}
}
