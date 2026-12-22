package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vacuum vessel, cooled by the water that pumps push through it. A wrench opens or closes a window in it, like on Create's fluid tanks. */
public class TungstenCasingBlock extends Block implements IBE<TungstenCasingBlockEntity>, IWrenchable {
    public static final BooleanProperty WINDOW = BooleanProperty.create("window");

    public TungstenCasingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WINDOW, false));
    }

    /** Whether the plasma can be seen through this part of the vessel. */
    public static boolean isWindow(BlockState state) {
        return state.is(CFTags.REACTOR_CASING) && state.getOptionalValue(WINDOW).orElse(true);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(WINDOW));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!context.getLevel().isClientSide) {
            context.getLevel().setBlockAndUpdate(context.getClickedPos(), state.cycle(WINDOW));
            IWrenchable.playRotateSound(context.getLevel(), context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** A window hides nothing of what is behind it, and lets the light through. */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(WINDOW) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(WINDOW);
    }

    @Override
    public Class<TungstenCasingBlockEntity> getBlockEntityClass() {
        return TungstenCasingBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TungstenCasingBlockEntity> getBlockEntityType() {
        return CFBlockEntities.TUNGSTEN_CASING.get();
    }
}
