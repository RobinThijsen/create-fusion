package io.github.robinthijsen.createfusion.client;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.model.BakedQuadHelper;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Hollow: the walls also show from the inside, through the glass of the other ones. */
public class CryostatModel extends CTModel {
    /** Sides that do not lead to another cryostat, one bit each. */
    private static final ModelProperty<Integer> WALLS = new ModelProperty<>();
    private static final double THICKNESS = 1 / 16.0;

    public CryostatModel(BakedModel original) {
        super(original, CFConnectedTextures.cryostat());
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                ModelData blockEntityData) {
        int walls = 0;
        for (Direction side : Direction.values()) {
            if (!level.getBlockState(pos.relative(side)).is(state.getBlock()))
                walls |= 1 << side.ordinal();
        }
        return super.gatherModelData(builder, level, pos, state, blockEntityData).with(WALLS, walls);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data,
                                    @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, random, data, renderType);
        Integer walls = data.get(WALLS);
        if (side != null || walls == null)
            return quads;
        List<BakedQuad> all = new ArrayList<>(quads);
        for (Direction wall : Direction.values()) {
            if ((walls & 1 << wall.ordinal()) != 0)
                super.getQuads(state, wall, random, data, renderType).forEach(quad -> all.add(turnInside(quad, wall)));
        }
        return all;
    }

    /** The same picture seen from behind, on the other side of the wall. */
    private static BakedQuad turnInside(BakedQuad quad, Direction wall) {
        int[] from = quad.getVertices();
        int[] to = new int[from.length];
        int stride = BakedQuadHelper.VERTEX_STRIDE;
        Vec3 inwards = Vec3.atLowerCornerOf(wall.getOpposite().getNormal());
        for (int vertex = 0; vertex < 4; vertex++) {
            System.arraycopy(from, (3 - vertex) * stride, to, vertex * stride, stride);
            BakedQuadHelper.setXYZ(to, vertex, BakedQuadHelper.getXYZ(to, vertex).add(inwards.scale(THICKNESS)));
            BakedQuadHelper.setNormalXYZ(to, vertex, inwards);
        }
        return new BakedQuad(to, quad.getTintIndex(), wall.getOpposite(), quad.getSprite(), quad.isShade(), false);
    }
}
