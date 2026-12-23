package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.cold.CryostatBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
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
import net.minecraft.world.level.block.state.BlockState;

/** The liquid helium behind the glass. The frame of the window hides its edges. */
public class CryostatRenderer extends SafeBlockEntityRenderer<CryostatBlockEntity> {
    /** Between the glass and the back of the model, which is one pixel behind. */
    private static final float DEPTH = 1 / 32F;
    /** Of the frame above and below the window. */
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
        BlockState state = cryostat.getBlockState();
        float bottom = level.getBlockState(pos.below()).is(state.getBlock()) ? 0 : FRAME;
        boolean goesOn = level.getBlockState(pos.above()).is(state.getBlock());
        float surface = Mth.lerp(fill, bottom, goesOn ? 1 : 1 - FRAME);

        TextureAtlasSprite helium = sprite("cryostat_helium");
        TextureAtlasSprite waves = sprite("cryostat_surface");
        VertexConsumer vertices = buffer.getBuffer(RenderType.cutout());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos front = pos.relative(side);
            if (!Block.shouldRenderFace(state, level, pos, side, front))
                continue;
            // The block itself is opaque: the light is in front of it
            int sideLight = LevelRenderer.getLightColor(level, front);
            float shade = level.getShade(side, true);
            ms.pushPose();
            ms.translate(0.5F, 0, 0.5F);
            ms.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
            ms.translate(-0.5F, 0, 0.5F - DEPTH);
            quad(ms, vertices, helium, bottom, surface, 0, 1 - bottom, 1 - surface, shade, sideLight);
            // Up to the next block, there is no surface
            if (!goesOn || fill < 0.999F)
                quad(ms, vertices, waves, surface - WAVES / 3, surface + WAVES * 2 / 3, 0.002F, WAVES, 0, shade, sideLight);
            ms.popPose();
        }
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(CreateFusion.id("block/" + name));
    }

    private static void quad(PoseStack ms, VertexConsumer vertices, TextureAtlasSprite sprite, float y0, float y1, float z,
                             float v0, float v1, float shade, int light) {
        for (int corner = 0; corner < 4; corner++) {
            float x = corner == 1 || corner == 2 ? 1 : 0;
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
