package io.github.robinthijsen.createfusion.client;

import java.util.Comparator;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakStructure;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.ghostblock.GhostBlockParams;
import net.createmod.catnip.ghostblock.GhostBlockRenderer;
import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
            GhostBlocks.getInstance().showGhost(pos, new Ghost(pos, TokamakStructure.ideal(cell)),
                    GhostBlockParams.of(TokamakStructure.ideal(cell)), INTERVAL + 1);
        } else {
            Outliner.getInstance().showAABB(pos, new AABB(pos), INTERVAL + 1)
                    .colored(WRONG_COLOR)
                    .lineWidth(1 / 16F);
        }
    }

    /** The transparent ghosts of Catnip only show up while the player is placing something. */
    private static class Ghost extends GhostBlockRenderer {
        private static final float SCALE = 0.85F;

        private final BlockPos pos;
        private final BlockState state;

        Ghost(BlockPos pos, BlockState state) {
            this.pos = pos;
            this.state = state;
        }

        @Override
        public void render(PoseStack poseStack, SuperRenderTypeBuffer buffer, Vec3 camera, GhostBlockParams params) {
            float alpha = 0.55F + 0.15F * Mth.sin(AnimationTickHolder.getRenderTime() * 0.15F);
            poseStack.pushPose();
            poseStack.translate(pos.getX() + 0.5 - camera.x, pos.getY() + 0.5 - camera.y, pos.getZ() + 0.5 - camera.z);
            poseStack.scale(SCALE, SCALE, SCALE);
            poseStack.translate(-0.5, -0.5, -0.5);
            CachedBuffers.block(state)
                    .light(LightTexture.FULL_BRIGHT)
                    .color(255, 255, 255, (int) (alpha * 255))
                    .renderInto(poseStack, buffer.getEarlyBuffer(RenderType.translucent()));
            poseStack.popPose();
        }
    }
}
