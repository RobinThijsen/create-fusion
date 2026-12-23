package io.github.robinthijsen.createfusion.steam;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Propeller on a fluid tank heated by heat exchangers: it turns the tank into a boiler, and opens its roof. Up to 3x3 of them make a single
 * large one. A shaft on top takes the rotation.
 */
public class FusionTurbineBlock extends KineticBlock implements IBE<FusionTurbineBlockEntity> {
    /** Whether there is a tank below, without its roof. */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    /** Whether the shaft comes out of this block. */
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output");
    /** Levels of a boiler that a block can use: it counts as this many steam engines. */
    public static final int LEVELS = 2;

    /** Outer sides of the turbine, and of the hole in the roof below. */
    public static final Map<Direction, BooleanProperty> WALLS = Util.make(new EnumMap<>(Direction.class), walls ->
            Direction.Plane.HORIZONTAL.forEach(side -> walls.put(side, PipeBlock.PROPERTY_BY_DIRECTION.get(side))));

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public FusionTurbineBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(OPEN, false).setValue(OUTPUT, false);
        for (BooleanProperty wall : WALLS.values())
            state = state.setValue(wall, true);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(OPEN, OUTPUT));
        for (Direction side : Direction.Plane.HORIZONTAL)
            builder.add(PipeBlock.PROPERTY_BY_DIRECTION.get(side));
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP && state.getValue(OUTPUT);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState) && oldState.getValue(OUTPUT) == newState.getValue(OUTPUT);
    }

    /** Blocks of turbine right on top of this tank. */
    public static int countOn(FluidTankBlockEntity tank) {
        int count = 0;
        for (int x = 0; x < tank.getWidth(); x++) {
            for (int z = 0; z < tank.getWidth(); z++) {
                if (CFBlocks.FUSION_TURBINE.has(tank.getLevel().getBlockState(tank.getBlockPos().offset(x, tank.getHeight(), z))))
                    count++;
            }
        }
        return count;
    }

    /** Whether there is a tank below, which loses its roof. */
    static boolean isOverTank(Level level, BlockPos pos) {
        return AllBlocks.FLUID_TANK.has(level.getBlockState(pos.below()));
    }

    /** Whether there is something above for the rotor to drive. */
    static boolean hasShaftAbove(Level level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.getBlock() instanceof IRotate rotating && !(above.getBlock() instanceof FusionTurbineBlock)
                && rotating.hasShaftTowards(level, pos.above(), above, Direction.DOWN);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (state.is(oldState.getBlock()))
            return;
        FluidTankBlock.updateBoilerState(state, level, pos.below());
        if (!moved)
            withBlockEntityDo(level, pos, FusionTurbineBlockEntity::updateConnectivity);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (state.is(newState.getBlock()) || !(level.getBlockEntity(pos) instanceof FusionTurbineBlockEntity turbine)) {
            super.onRemove(state, level, pos, newState, moved);
            return;
        }
        super.onRemove(state, level, pos, newState, moved);
        level.removeBlockEntity(pos);
        ConnectivityHandler.splitMulti(turbine);
        FluidTankBlock.updateBoilerState(state, level, pos.below());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean moved) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, moved);
        if (!level.isClientSide && neighborPos.getY() != pos.getY())
            withBlockEntityDo(level, pos, FusionTurbineBlockEntity::onNeighborChanged);
    }

    /** It only stands one way. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** What is behind has to be drawn, and light has to get in. */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public Class<FusionTurbineBlockEntity> getBlockEntityClass() {
        return FusionTurbineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FusionTurbineBlockEntity> getBlockEntityType() {
        return CFBlockEntities.FUSION_TURBINE.get();
    }
}
