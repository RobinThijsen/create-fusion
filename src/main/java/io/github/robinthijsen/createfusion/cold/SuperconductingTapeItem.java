package io.github.robinthijsen.createfusion.cold;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Makes the coils of a magnet superconducting where they are: the one clicked, then those that touch it. */
public class SuperconductingTapeItem extends Item {
    public SuperconductingTapeItem(Properties properties) {
        super(properties);
    }

    private static @Nullable Block upgrade(BlockState coil) {
        if (CFBlocks.TOROIDAL_COIL.has(coil))
            return CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.get();
        if (CFBlocks.POLOIDAL_COIL.has(coil))
            return CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL.get();
        return CFBlocks.SOLENOID.has(coil) ? CFBlocks.SUPERCONDUCTING_SOLENOID.get() : null;
    }

    /** One tape for each coil, as many as there are in the stack. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos start = context.getClickedPos();
        Block copper = level.getBlockState(start).getBlock();
        Block upgraded = upgrade(level.getBlockState(start));
        if (upgraded == null)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        Player player = context.getPlayer();
        int left = context.getItemInHand().getCount();
        int used = 0;
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
        while (used < left && !queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (player != null && !level.mayInteract(player, pos))
                continue;
            level.setBlockAndUpdate(pos, upgraded.withPropertiesOf(level.getBlockState(pos)));
            used++;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (level.isLoaded(next) && level.getBlockState(next).is(copper) && seen.add(next))
                    queue.add(next);
            }
        }
        if (player == null || !player.hasInfiniteMaterials())
            context.getItemInHand().shrink(used);
        level.playSound(null, start, upgraded.defaultBlockState().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 1.4F);
        return InteractionResult.CONSUME;
    }
}
