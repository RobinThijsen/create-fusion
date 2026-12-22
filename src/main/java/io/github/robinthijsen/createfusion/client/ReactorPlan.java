package io.github.robinthijsen.createfusion.client;

import java.util.Comparator;
import java.util.List;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakStructure;
import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Shows what is left to build, one layer at a time: ghosts of missing blocks, red frames around wrong ones. */
public class ReactorPlan {
    private static final int INTERVAL = 10;
    /** Nearest blocks only: ghosts are not cheap to draw. */
    private static final int MAX_BLOCKS = 200;
    private static final double RANGE = 64;
    private static final int WRONG_COLOR = 0xFF5D6C;

    public static void tick(ReactorControllerBlockEntity reactor) {
        Minecraft minecraft = Minecraft.getInstance();
        // Not in Ponder scenes
        if (minecraft.player == null || reactor.getLevel() != minecraft.level
                || (minecraft.level.getGameTime() + reactor.getBlockPos().hashCode()) % INTERVAL != 0)
            return;
        BlockPos center = reactor.center();
        TokamakShape shape = reactor.getSize().shape;
        BlockPos player = minecraft.player.blockPosition();
        if (!center.closerThan(player, RANGE))
            return;

        List<Cell> cells = TokamakStructure.nextLayer(minecraft.level, center, reactor.getBlockPos(), shape);
        cells.stream()
                .sorted(Comparator.comparingDouble(cell -> position(center, cell).distSqr(player)))
                .limit(MAX_BLOCKS)
                .forEach(cell -> show(minecraft, position(center, cell), cell));
    }

    private static BlockPos position(BlockPos center, Cell cell) {
        return center.offset(cell.x(), cell.y(), cell.z());
    }

    private static void show(Minecraft minecraft, BlockPos pos, Cell cell) {
        BlockState built = minecraft.level.getBlockState(pos);
        if (built.canBeReplaced()) {
            // Lasts until the next update
            GhostBlocks.getInstance().showGhostState(pos, TokamakStructure.ideal(cell), INTERVAL + 1)
                    .at(pos)
                    .alpha(() -> 0.55F + 0.15F * Mth.sin(minecraft.level.getGameTime() * 0.15F));
        } else {
            Outliner.getInstance().showAABB(pos, new AABB(pos), INTERVAL + 1)
                    .colored(WRONG_COLOR)
                    .lineWidth(1 / 16F);
        }
    }
}
