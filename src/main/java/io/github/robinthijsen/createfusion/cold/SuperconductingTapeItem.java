package io.github.robinthijsen.createfusion.cold;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import io.github.robinthijsen.createfusion.reactor.SuperconductingCoilBlock;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Makes coils superconducting where they are: the one clicked, then all those attached to it, whatever magnet they belong to. */
public class SuperconductingTapeItem extends Item {
    /** More than the coils of two giant reactors side by side. */
    private static final int MAX_COILS = 5000;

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

    public static boolean isCoil(BlockState state) {
        return state.getBlock() instanceof SuperconductingCoilBlock || upgrade(state) != null;
    }

    /** From the closest to the furthest. Round magnets are made of steps: coils are attached by their edges and corners too. */
    public static List<BlockPos> attached(BlockPos start, Predicate<BlockPos> isCoil) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty() && found.size() < MAX_COILS) {
            BlockPos pos = queue.remove();
            found.add(pos);
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!seen.contains(next) && isCoil.test(next)) {
                    seen.add(next.immutable());
                    queue.add(next.immutable());
                }
            }
        }
        return found;
    }

    /** One tape for each coil, from the hand, then from the rest of the inventory. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos start = context.getClickedPos();
        if (!isCoil(level.getBlockState(start)))
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        Player player = context.getPlayer();
        List<BlockPos> copper = attached(start, pos -> level.isLoaded(pos) && isCoil(level.getBlockState(pos))).stream()
                .filter(pos -> upgrade(level.getBlockState(pos)) != null && (player == null || level.mayInteract(player, pos))).toList();
        int used = 0;
        for (BlockPos pos : copper) {
            if (!takeTape(player, context.getItemInHand()))
                break;
            BlockState coil = level.getBlockState(pos);
            level.setBlockAndUpdate(pos, upgrade(coil).withPropertiesOf(coil));
            used++;
        }
        if (used > 0)
            level.playSound(null, start, level.getBlockState(start).getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 1.4F);
        if (player != null) {
            int missing = copper.size() - used;
            player.displayClientMessage((copper.isEmpty() ? CFLang.translate("tape.none")
                    : missing > 0 ? CFLang.translate("tape.missing", used, missing).style(ChatFormatting.GOLD)
                    : CFLang.translate("tape.done", used).style(ChatFormatting.AQUA)).component(), true);
        }
        return InteractionResult.CONSUME;
    }

    private boolean takeTape(@Nullable Player player, ItemStack held) {
        if (player != null && player.hasInfiniteMaterials())
            return true;
        if (!held.isEmpty()) {
            held.shrink(1);
            return true;
        }
        if (player == null)
            return false;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(this)) {
                inventory.removeItem(slot, 1);
                return true;
            }
        }
        return false;
    }
}
