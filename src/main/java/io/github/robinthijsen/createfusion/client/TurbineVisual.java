package io.github.robinthijsen.createfusion.client;

import java.util.function.Consumer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;

import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.Direction;

/** The upright rotor, and the shaft that it drives through a bevel gear. */
public class TurbineVisual extends KineticBlockEntityVisual<FusionTurbineBlockEntity> {
    private final RotatingInstance rotor;
    private final RotatingInstance shaft;

    public TurbineVisual(VisualizationContext context, FusionTurbineBlockEntity turbine, float partialTick) {
        super(context, turbine, partialTick);
        rotor = create(CFPartialModels.TURBINE_ROTOR);
        shaft = create(CFPartialModels.TURBINE_SHAFT);
        shaft.rotateToFace(Direction.SOUTH, rotationAxis());
        update(partialTick);
    }

    private RotatingInstance create(PartialModel model) {
        RotatingInstance instance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(model))
                .createInstance();
        instance.setPosition(getVisualPosition());
        return instance;
    }

    @Override
    public void update(float partialTick) {
        rotor.setup(blockEntity, Direction.Axis.Y, blockEntity.getSpeed() * TurbineRenderer.ROTOR_SPEED).setChanged();
        shaft.setup(blockEntity, rotationAxis()).setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        relight(rotor, shaft);
    }

    @Override
    protected void _delete() {
        rotor.delete();
        shaft.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(rotor);
        consumer.accept(shaft);
    }
}
