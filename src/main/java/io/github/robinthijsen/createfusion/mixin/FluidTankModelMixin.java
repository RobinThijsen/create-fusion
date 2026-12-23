package io.github.robinthijsen.createfusion.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.fluids.tank.FluidTankModel;

import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A tank has no roof under a turbine. The model of the turbine has the edges of the hole. */
@Mixin(value = FluidTankModel.class, remap = false)
public class FluidTankModelMixin {
    @Unique
    private static final ModelProperty<Boolean> createfusion$OPEN = new ModelProperty<>();

    @ModifyReturnValue(method = "gatherModelData", at = @At("RETURN"))
    private ModelData.Builder createfusion$findTurbine(ModelData.Builder data, ModelData.Builder builder,
                                                       BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData blockEntityData) {
        BlockState above = level.getBlockState(pos.above());
        return data.with(createfusion$OPEN, CFBlocks.FUSION_TURBINE.has(above) && above.getValue(FusionTurbineBlock.OPEN));
    }

    @ModifyReturnValue(method = "getQuads", at = @At("RETURN"))
    private List<BakedQuad> createfusion$openRoof(List<BakedQuad> quads, BlockState state, Direction side, RandomSource random,
                                                  ModelData data, RenderType renderType) {
        if (side == null && Boolean.TRUE.equals(data.get(createfusion$OPEN)))
            quads.removeIf(quad -> quad.getDirection().getAxis().isVertical() && Float.intBitsToFloat(quad.getVertices()[1]) > 0.7F);
        return quads;
    }
}
