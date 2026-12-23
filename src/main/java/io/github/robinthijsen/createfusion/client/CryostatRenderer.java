package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.cold.CryostatBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The liquid helium behind the glass. All the cryostats that touch each other hold a single volume of it. */
public class CryostatRenderer extends SafeBlockEntityRenderer<CryostatBlockEntity> {
    /** The walls are one pixel thick. */
    private static final float WALL = 1 / 16F + 1 / 128F;
    /** Of the window, above and below it. */
    private static final float FRAME = 4 / 16F;
    private static final float WAVES = 3 / 16F;

    public CryostatRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(CryostatBlockEntity cryostat, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        float fill = cryostat.getFill(partialTicks);
        if (fill < 0.001F)
            return;
        Level level = cryostat.getLevel();
        BlockPos pos = cryostat.getBlockPos();
        Block block = cryostat.getBlockState().getBlock();
        float bottom = level.getBlockState(pos.below()).is(block) ? 0 : WALL;
        float surface = surface(level, pos, block, fill);
        // Up to the next block, there is no surface
        boolean open = surface < 0.999F;

        TextureAtlasSprite helium = sprite("cryostat_helium");
        TextureAtlasSprite waves = sprite("cryostat_surface");
        VertexConsumer vertices = buffer.getBuffer(RenderType.cutout());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos front = pos.relative(side);
            boolean connected = level.getBlockState(front).is(block);
            // Next to a block whose window is lower, only what is above its surface shows
            float from = connected ? surface(level, front, block, fill) : bottom;
            if (from >= surface)
                continue;
            float shade = level.getShade(side, true);
            float left = level.getBlockState(pos.relative(side.getClockWise())).is(block) ? 0 : WALL;
            float right = level.getBlockState(pos.relative(side.getCounterClockWise())).is(block) ? 1 : 1 - WALL;
            ms.pushPose();
            ms.translate(0.5F, 0, 0.5F);
            ms.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
            ms.translate(-0.5F, 0, 0.5F - (connected ? 0 : WALL));
            quad(ms, vertices, helium, left, right, from, surface, 0, 1 - from, 1 - surface, shade, light);
            if (open && !connected)
                quad(ms, vertices, waves, left, right, surface - WAVES / 3, surface + WAVES * 2 / 3, 0.002F, WAVES, 0, shade, light);
            ms.popPose();
        }
        if (open)
            top(ms, vertices, helium, surface, level, pos, block, light);
    }

    /** Height of the helium in a block, inside its window. */
    private static float surface(Level level, BlockPos pos, Block block, float fill) {
        float bottom = level.getBlockState(pos.below()).is(block) ? 0 : FRAME;
        return Mth.lerp(fill, bottom, level.getBlockState(pos.above()).is(block) ? 1 : 1 - FRAME);
    }

    private static void top(PoseStack ms, VertexConsumer vertices, TextureAtlasSprite sprite, float y, Level level, BlockPos pos,
                            Block block, int light) {
        float x0 = level.getBlockState(pos.west()).is(block) ? 0 : WALL;
        float x1 = level.getBlockState(pos.east()).is(block) ? 1 : 1 - WALL;
        float z0 = level.getBlockState(pos.north()).is(block) ? 0 : WALL;
        float z1 = level.getBlockState(pos.south()).is(block) ? 1 : 1 - WALL;
        float[][] corners = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
        for (float[] corner : corners)
            vertices.addVertex(ms.last(), corner[0], y, corner[1])
                    .setColor(-1)
                    .setUv(sprite.getU(corner[0]), sprite.getV(corner[1]))
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(ms.last(), 0, 1, 0);
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(CreateFusion.id("block/" + name));
    }

    private static void quad(PoseStack ms, VertexConsumer vertices, TextureAtlasSprite sprite, float x0, float x1, float y0, float y1,
                             float z, float v0, float v1, float shade, int light) {
        for (int corner = 0; corner < 4; corner++) {
            float x = corner == 1 || corner == 2 ? x1 : x0;
            boolean top = corner > 1;
            vertices.addVertex(ms.last(), x, top ? y1 : y0, z)
                    .setColor(shade, shade, shade, 1)
                    .setUv(sprite.getU(x), sprite.getV(top ? v1 : v0))
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(ms.last(), 0, 0, 1);
        }
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
