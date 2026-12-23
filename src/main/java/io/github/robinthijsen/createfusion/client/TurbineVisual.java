package io.github.robinthijsen.createfusion.client;

import java.util.function.Consumer;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.TickableVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** The propeller of the whole turbine and its support, drawn by its controller. */
public class TurbineVisual extends KineticBlockEntityVisual<FusionTurbineBlockEntity> implements SimpleTickableVisual {
    private @Nullable RotatingInstance rotor;
    private @Nullable RotatingInstance support;
    /** Only when the shaft is not above the middle. */
    private @Nullable RotatingInstance pinion;
    private int width;
    private @Nullable BlockPos shaft;
    private float speed;

    public TurbineVisual(VisualizationContext context, FusionTurbineBlockEntity turbine, float partialTick) {
        super(context, turbine, partialTick);
        refresh();
    }

    private RotatingInstance create(PartialModel model, float offsetX, float offsetZ) {
        RotatingInstance instance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(model))
                .createInstance();
        BlockPos pos = getVisualPosition();
        instance.setPosition(pos.getX() + offsetX, pos.getY(), pos.getZ() + offsetZ);
        return instance;
    }

    /** The shaft can be on another block, which does not tell when it changes. */
    @Override
    public void tick(TickableVisual.Context context) {
        refresh();
    }

    @Override
    public void update(float partialTick) {
        refresh();
    }

    private void refresh() {
        int newWidth = blockEntity.isController() ? blockEntity.getWidth() : 0;
        FusionTurbineBlockEntity output = newWidth == 2 ? blockEntity.output() : null;
        BlockPos newShaft = output == null ? null : output.getBlockPos().subtract(pos);
        float newSpeed = newWidth == 0 ? 0 : blockEntity.getShaftSpeed();
        boolean rebuilt = newWidth != width || newShaft != null && !newShaft.equals(shaft) || newShaft == null && shaft != null;
        if (!rebuilt && newSpeed == speed)
            return;
        width = newWidth;
        shaft = newShaft;
        speed = newSpeed;
        if (rebuilt) {
            _delete();
            if (width != 0) {
                float middle = (width - 1) / 2F;
                rotor = create(CFPartialModels.turbineRotor(width), middle, middle);
                support = create(CFPartialModels.turbineSupport(width), middle, middle);
                support.setup(blockEntity, Direction.Axis.Y, 0).setChanged();
            }
            if (shaft != null)
                pinion = create(CFPartialModels.TURBINE_PINION, shaft.getX(), shaft.getZ());
            updateLight(0);
        }
        if (rotor != null)
            rotor.setup(blockEntity, Direction.Axis.Y, speed * TurbineRenderer.rotorSpeed(width)).setChanged();
        if (pinion != null)
            pinion.setup(blockEntity, Direction.Axis.Y, speed).setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        if (rotor != null)
            relight(rotor);
        if (support != null)
            relight(support);
        if (pinion != null)
            relight(pinion);
    }

    @Override
    protected void _delete() {
        if (rotor != null)
            rotor.delete();
        if (support != null)
            support.delete();
        if (pinion != null)
            pinion.delete();
        rotor = support = pinion = null;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (rotor != null)
            consumer.accept(rotor);
        if (support != null)
            consumer.accept(support);
        if (pinion != null)
            consumer.accept(pinion);
    }
}
