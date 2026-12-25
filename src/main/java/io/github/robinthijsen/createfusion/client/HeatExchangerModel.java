package io.github.robinthijsen.createfusion.client;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.block.connected.CTModel;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Exchangers side by side look like a single one: tubes carry on along the walls, and posts are only at the corners. */
public class HeatExchangerModel extends CTModel {
    /** Exchangers around: a bit for each side, by its 2D index, then for the corner that comes after it clockwise. */
    private static final ModelProperty<Integer> AROUND = new ModelProperty<>();
    private static final int SIDES = 4;
    private static final PartialModel[] WALLS = new PartialModel[SIDES];
    /** What replaces the post at the corner that comes after a wall, then before it. */
    private static final PartialModel[] AFTER = new PartialModel[SIDES];
    private static final PartialModel[] BEFORE = new PartialModel[SIDES];
    private static final PartialModel[] POSTS = new PartialModel[SIDES];

    static {
        for (int i = 0; i < SIDES; i++) {
            Direction side = Direction.from2DDataValue(i);
            Direction next = side.getClockWise();
            boolean alongZ = side.getAxis() == Direction.Axis.Z;
            WALLS[i] = part("wall_" + side);
            AFTER[i] = part("wall_" + side + "_" + next);
            BEFORE[i] = part("wall_" + side + "_" + next.getOpposite());
            POSTS[i] = part("post_" + (alongZ ? side : next) + "_" + (alongZ ? next : side));
        }
    }

    public HeatExchangerModel(BakedModel original) {
        super(original, CFConnectedTextures.exchanger());
    }

    /** Models have to be known before they are all loaded. */
    public static void init() {}

    private static PartialModel part(String name) {
        return PartialModel.of(CreateFusion.id("block/heat_exchanger/" + name));
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                ModelData blockEntityData) {
        int around = 0;
        for (int i = 0; i < SIDES; i++) {
            Direction side = Direction.from2DDataValue(i);
            BlockPos beside = pos.relative(side);
            if (level.getBlockState(beside).is(state.getBlock()))
                around |= 1 << i;
            if (level.getBlockState(beside.relative(side.getClockWise())).is(state.getBlock()))
                around |= 1 << SIDES + i;
        }
        return super.gatherModelData(builder, level, pos, state, blockEntityData).with(AROUND, around);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data,
                                    @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, random, data, renderType);
        if (side != null)
            return quads;
        List<BakedQuad> all = new ArrayList<>(quads);
        int around = data.has(AROUND) ? data.get(AROUND) : 0;
        for (int i = 0; i < SIDES; i++) {
            int next = (i + 1) % SIDES;
            boolean beside = (around & 1 << i) != 0;
            boolean besideNext = (around & 1 << next) != 0;
            boolean corner = (around & 1 << SIDES + i) != 0;
            if (!beside)
                add(all, WALLS[i], state, random, renderType);
            // Between this side and the next one
            if (beside != besideNext)
                add(all, beside ? BEFORE[next] : AFTER[i], state, random, renderType);
            else if (!beside || !corner)
                add(all, POSTS[i], state, random, renderType);
        }
        return all;
    }

    private static void add(List<BakedQuad> quads, PartialModel part, @Nullable BlockState state, RandomSource random,
                            @Nullable RenderType renderType) {
        quads.addAll(part.get().getQuads(state, null, random, ModelData.EMPTY, renderType));
    }
}
