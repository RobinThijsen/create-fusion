package io.github.robinthijsen.createfusion.steam;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.fuel.FluidInteraction;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Tank that the hot water of the reactor boils in. The ones side by side work as one, and turbines go on top. */
public class SteamBoilerBlock extends Block implements IBE<SteamBoilerBlockEntity>, IWrenchable {
    public SteamBoilerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, boiler -> FluidInteraction.use(boiler, stack, level, player, hand));
    }

    /** The steam that no turbine takes. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()
                || !(level.getBlockEntity(pos) instanceof SteamBoilerBlockEntity boiler) || !boiler.isVenting())
            return;
        for (int i = 0; i < 3; i++)
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextDouble(), pos.getY() + 1.05,
                    pos.getZ() + random.nextDouble(), 0, 0.12, 0);
        if (random.nextInt(8) == 0)
            level.playLocalSound(pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.15F, 1.2F, false);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<SteamBoilerBlockEntity> getBlockEntityClass() {
        return SteamBoilerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SteamBoilerBlockEntity> getBlockEntityType() {
        return CFBlockEntities.STEAM_BOILER.get();
    }
}
