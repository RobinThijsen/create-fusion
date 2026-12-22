package io.github.robinthijsen.createfusion.client;

import java.util.function.Consumer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** What turns in an open turbine, drawn by the block under the shaft. */
public class TurbineVisual extends KineticBlockEntityVisual<FusionTurbineBlockEntity> {
    private @Nullable RotatingInstance rotor;
    /** Only when the shaft is not above the rotor. */
    private @Nullable RotatingInstance pinion;
    private int width;

    public TurbineVisual(VisualizationContext context, FusionTurbineBlockEntity turbine, float partialTick) {
        super(context, turbine, partialTick);
        update(partialTick);
    }

    private RotatingInstance create(PartialModel model, float offsetX, float offsetZ) {
        RotatingInstance instance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(model))
                .createInstance();
        BlockPos pos = getVisualPosition();
        instance.setPosition(pos.getX() + offsetX, pos.getY(), pos.getZ() + offsetZ);
        return instance;
    }

    @Override
    public void update(float partialTick) {
        FusionTurbineBlockEntity controller = blockEntity.getControllerBE();
        int wanted = blockEntity.isOutput() && controller != null ? controller.getWidth() : 0;
        if (wanted != width) {
            _delete();
            width = wanted;
            if (width != 0) {
                BlockPos corner = controller.getBlockPos().subtract(pos);
                float middle = (width - 1) / 2F;
                rotor = create(CFPartialModels.turbineRotor(width), corner.getX() + middle, corner.getZ() + middle);
                if (width == 2)
                    pinion = create(CFPartialModels.TURBINE_PINION, 0, 0);
            }
            updateLight(partialTick);
        }
        if (rotor != null)
            rotor.setup(blockEntity, Direction.Axis.Y, blockEntity.getSpeed() * TurbineRenderer.rotorSpeed(width)).setChanged();
        if (pinion != null)
            pinion.setup(blockEntity, Direction.Axis.Y).setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        if (rotor != null)
            relight(rotor);
        if (pinion != null)
            relight(pinion);
    }

    @Override
    protected void _delete() {
        if (rotor != null)
            rotor.delete();
        if (pinion != null)
            pinion.delete();
        rotor = pinion = null;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (rotor != null)
            consumer.accept(rotor);
        if (pinion != null)
            consumer.accept(pinion);
    }
}
