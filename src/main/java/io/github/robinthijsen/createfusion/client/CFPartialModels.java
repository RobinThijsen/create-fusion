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

    /** White, one unit wide and high, seen from the south. */
    public static final PartialModel DESK_BAR = PartialModel.of(CreateFusion.id("block/control_desk/bar"));

    /** Along z, in the middle of the block. */
    public static final PartialModel WIRE_DRAWER_ROLLER = PartialModel.of(CreateFusion.id("block/wire_drawer/roller"));

    /** Along z, in the middle of the block. */
    public static final PartialModel ELECTROLYZER_DRUM = electrolyzer("drum");
    /** Where they are when they are up. */
    public static final PartialModel COPPER_ELECTRODE = electrolyzer("electrode_copper");
    public static final PartialModel STEEL_ELECTRODE = electrolyzer("electrode_steel");
    /** One block long, in the middle of the block. */
    public static final PartialModel COPPER_WIRE = electrolyzer("wire_copper");
    public static final PartialModel STEEL_WIRE = electrolyzer("wire_steel");

    public static PartialModel turbineRotor(int width) {
        return TURBINE_ROTORS[Math.clamp(width, 1, TURBINE_ROTORS.length) - 1];
    }

    public static PartialModel turbineSupport(int width) {
        return TURBINE_SUPPORTS[Math.clamp(width, 1, TURBINE_SUPPORTS.length) - 1];
    }

    private static PartialModel electrolyzer(String name) {
        return PartialModel.of(CreateFusion.id("block/electrolyzer/" + name));
    }

    private static PartialModel turbine(String name) {
        return PartialModel.of(CreateFusion.id("block/fusion_turbine/" + name));
    }

    /** Has to run before the models are loaded. */
    public static void register() {}
}
