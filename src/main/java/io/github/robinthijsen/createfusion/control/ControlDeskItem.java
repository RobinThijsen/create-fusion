package io.github.robinthijsen.createfusion.control;

import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

/** Used on a controller first, then placed, like display links. */
public class ControlDeskItem extends ClickToLinkBlockItem {
    public ControlDeskItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean isValidTarget(LevelAccessor level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ReactorControllerBlockEntity;
    }

    @Override
    public int getMaxDistanceFromSelection() {
        return CFConfig.CONTROL_DESK_RANGE.get();
    }

    /** Create puts its own name in front of it. */
    @Override
    public String getMessageTranslationKey() {
        return CreateFusion.ID + ".control_desk";
    }
}
