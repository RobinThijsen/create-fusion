package io.github.robinthijsen.createfusion.cold;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Goes under helium liquefiers. The ones that touch each other work as one. */
public class CryostatBlock extends Block implements IBE<CryostatBlockEntity>, IWrenchable {
    /** On top. There is only one for all the cryostats that work as one, away from the liquefiers. */
    public static final BooleanProperty HATCH = BooleanProperty.create("hatch");

    public CryostatBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HATCH, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(HATCH));
    }

    /** Only the outer walls, not those between two cryostats. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState other, Direction side) {
        return other.is(this) || super.skipRendering(state, other, side);
    }

    /** Until {@link CryostatBlockEntity} picks the right one. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean alone = Direction.Plane.HORIZONTAL.stream()
                .noneMatch(side -> context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        return defaultBlockState().setValue(HATCH, alone);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<CryostatBlockEntity> getBlockEntityClass() {
        return CryostatBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CryostatBlockEntity> getBlockEntityType() {
        return CFBlockEntities.CRYOSTAT.get();
    }
}
