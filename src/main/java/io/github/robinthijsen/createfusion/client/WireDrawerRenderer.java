package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;

import io.github.robinthijsen.createfusion.material.WireDrawerBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** What goes over the wire drawer, and the rollers that push it. */
public class WireDrawerRenderer extends ShaftRenderer<WireDrawerBlockEntity> {
    /** From the middle of the block to the axis of the rollers. */
    private static final float ROLLER_SIDE = 4.5F / 16;
    private static final float ROLLER_UP = 4.4F / 16;
    private static final float ITEM_HEIGHT = 13.6F / 16;

    public WireDrawerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(WireDrawerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        renderRollers(be, ms, buffer, light);
        renderItems(be, partialTicks, ms, buffer, light, overlay);
    }

    private static void renderRollers(WireDrawerBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
        Direction.Axis axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
        float angle = getAngleForBe(be, be.getBlockPos(), axis);
        for (int side = -1; side <= 1; side += 2) {
            ms.pushPose();
            // The model is along z
            ms.translate(0.5F, 0.5F, 0.5F);
            if (axis == Direction.Axis.X)
                ms.mulPose(Axis.YP.rotationDegrees(90));
            ms.translate(side * ROLLER_SIDE, ROLLER_UP, 0);
            ms.mulPose(Axis.ZP.rotation(angle));
            ms.translate(-0.5F, -0.5F, -0.5F);
            CachedBuffers.partial(CFPartialModels.WIRE_DRAWER_ROLLER, be.getBlockState()).light(light)
                    .renderInto(ms, buffer.getBuffer(RenderType.solid()));
            ms.popPose();
        }
    }

    private static void renderItems(WireDrawerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (be.inventory.isEmpty())
            return;
        Direction movement = be.getMovement();
        float offset = be.getItemPosition(partialTicks) - 0.5F;
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        for (int slot = 0; slot < be.inventory.getSlots(); slot++) {
            ItemStack stack = be.inventory.getStackInSlot(slot);
            if (stack.isEmpty())
                continue;
            boolean block = renderer.getModel(stack, be.getLevel(), null, 0).isGui3d();
            ms.pushPose();
            ms.translate(0.5F + offset * movement.getStepX(), ITEM_HEIGHT + (block ? 2 / 16F : 0) + slot / 512F, 0.5F + offset * movement.getStepZ());
            ms.mulPose(Axis.YP.rotationDegrees(-movement.toYRot()));
            ms.scale(0.5F, 0.5F, 0.5F);
            ms.mulPose(Axis.XP.rotationDegrees(90));
            renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, ms, buffer, be.getLevel(), 0);
            ms.popPose();
        }
    }
}
