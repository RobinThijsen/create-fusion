package io.github.robinthijsen.createfusion.reactor;

import java.util.Locale;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

import io.github.robinthijsen.createfusion.CreateFusion;

/** The tokamaks that can be built. Bigger ones need more of everything, but give more power for it. */
public enum TokamakSize implements INamedIconOptions {
    SMALL(new TokamakShape(5, 0.8, 1, 8), 4, 1, 1),
    COMPACT(new TokamakShape(6, 1.5, 2, 8), 6, 2, 2),
    STANDARD(new TokamakShape(8, 2, 3, 12), 8, 3, 4),
    GIANT(new TokamakShape(11, 3, 4, 16), 12, 4, 8);

    public final TokamakShape shape;
    /** Coil supplies needed to hold the plasma at full confinement. */
    public final int coilSupplies;
    /** Heaters, injectors and vacuum pumps that do here what a single one does in the smallest reactor. */
    public final int machines;
    /** Nominal power, compared to the smallest reactor. */
    public final int power;

    TokamakSize(TokamakShape shape, int coilSupplies, int machines, int power) {
        this.shape = shape;
        this.coilSupplies = coilSupplies;
        this.machines = machines;
        this.power = power;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public AllIcons getIcon() {
        return switch (this) {
            case SMALL -> AllIcons.I_PRIORITY_VERY_LOW;
            case COMPACT -> AllIcons.I_PRIORITY_LOW;
            case STANDARD -> AllIcons.I_PRIORITY_HIGH;
            case GIANT -> AllIcons.I_PRIORITY_VERY_HIGH;
        };
    }

    @Override
    public String getTranslationKey() {
        return CreateFusion.ID + ".size." + id();
    }
}
