package io.github.robinthijsen.createfusion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankRenderer;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The water of a boiler, seen through the roof that a turbine opens. */
@Mixin(value = FluidTankRenderer.class, remap = false)
public class FluidTankRendererMixin {
    @Inject(method = "renderAsBoiler", at = @At("TAIL"))
    private void createfusion$renderWater(FluidTankBlockEntity tank, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                                          int light, int overlay, CallbackInfo info) {
        float level = 0;
        for (FusionTurbineBlockEntity turbine : FusionTurbineBlockEntity.turbinesOn(tank).keySet())
            level = Math.max(level, turbine.getWaterLevel(partialTicks));
        if (level == 0)
            return;
        float wall = 1 / 16F + 1 / 128F;
        float bottom = 1 / 4F;
        float surface = Mth.lerp(level, bottom + 0.05F, tank.getHeight() - FusionTurbineBlockEntity.WATER_DEPTH);
        int lightAbove = LevelRenderer.getLightColor(tank.getLevel(), tank.getBlockPos().above(tank.getHeight()));
        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(new FluidStack(Fluids.WATER, 1000), wall, bottom, wall, tank.getWidth() - wall, surface,
                tank.getWidth() - wall, buffer, ms, lightAbove, false, true);
        if (FusionTurbineBlockEntity.isBoiling(tank))
            createfusion$renderBubbles(tank.getWidth(), surface + 0.01F, ms, buffer.getBuffer(RenderType.cutout()), lightAbove);
    }

    @Unique
    private static void createfusion$renderBubbles(int width, float y, PoseStack ms, VertexConsumer buffer, int light) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(CreateFusion.id("block/boiling_water"));
        // Inside the walls of the tank, which are one pixel wide
        float wall = 1 / 16F;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                float x0 = x == 0 ? wall : 0, x1 = x == width - 1 ? 1 - wall : 1;
                float z0 = z == 0 ? wall : 0, z1 = z == width - 1 ? 1 - wall : 1;
                // Turned around, for the blocks not to look the same
                boolean mirrored = (x + z) % 2 == 1;
                float[][] corners = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
                for (float[] corner : corners)
                    buffer.addVertex(ms.last(), x + corner[0], y, z + corner[1])
                            .setColor(-1)
                            .setUv(sprite.getU(mirrored ? 1 - corner[1] : corner[0]), sprite.getV(mirrored ? corner[0] : corner[1]))
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(light)
                            .setNormal(ms.last(), 0, 1, 0);
            }
        }
    }
}
