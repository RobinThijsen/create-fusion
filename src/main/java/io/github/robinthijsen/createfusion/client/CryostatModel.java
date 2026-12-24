package io.github.robinthijsen.createfusion.client;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour.CTContext;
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

/**
 * Hollow: the walls also show from the inside, through the glass of the other ones. The glass is a bit behind the frame,
 * whose edges are added here since they depend on the cryostats around.
 */
public class CryostatModel extends CTModel {
    /** Sides that do not lead to another cryostat, one bit each. */
    private static final ModelProperty<Integer> WALLS = new ModelProperty<>();
    /** What each side is connected to, by the index of the side. Null for those that lead to another cryostat, or have no window. */
    private static final ModelProperty<CTContext[]> WINDOWS = new ModelProperty<>();
    private static final double THICKNESS = 1 / 16.0;
    /** Width of the frame, in pixels. */
    private static final int FRAME = 4;

    private final ConnectedTextureBehaviour behaviour;

    public CryostatModel(BakedModel original) {
        this(original, CFConnectedTextures.cryostat());
    }

    private CryostatModel(BakedModel original, ConnectedTextureBehaviour behaviour) {
        super(original, behaviour);
        this.behaviour = behaviour;
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter level, BlockPos pos, BlockState state,
                                                ModelData blockEntityData) {
        int walls = 0;
        CTContext[] windows = new CTContext[6];
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).is(state.getBlock()))
                continue;
            walls |= 1 << side.ordinal();
            if (side.getAxis().isHorizontal())
                windows[side.ordinal()] = behaviour.buildContext(level, pos, state, side, AllCTTypes.OMNIDIRECTIONAL.getContextRequirement());
        }
        return super.gatherModelData(builder, level, pos, state, blockEntityData).with(WALLS, walls).with(WINDOWS, windows);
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
            if ((walls & 1 << wall.ordinal()) == 0)
                continue;
            List<BakedQuad> outside = super.getQuads(state, wall, random, data, renderType);
            // The first one is the frame, then there is the glass
            for (int i = 0; i < outside.size(); i++)
                all.add(turnInside(outside.get(i), wall, i == 0 ? THICKNESS : 0));
            CTContext window = data.get(WINDOWS)[wall.ordinal()];
            if (window != null && !outside.isEmpty())
                addEdges(all, outside.getFirst(), wall, window);
        }
        return all;
    }

    /** From the frame to the glass, all around the window. */
    private static void addEdges(List<BakedQuad> quads, BakedQuad frame, Direction wall, CTContext window) {
        int far = 16 - FRAME;
        int left = window.left ? 0 : FRAME;
        int right = window.right ? 16 : far;
        int top = window.up ? 0 : FRAME;
        int bottom = window.down ? 16 : far;
        if (!window.up)
            quads.add(edge(frame, wall, left, FRAME, right, FRAME, 0, -1));
        if (!window.down)
            quads.add(edge(frame, wall, left, far, right, far, 0, 1));
        if (!window.left)
            quads.add(edge(frame, wall, FRAME, top, FRAME, bottom, -1, 0));
        if (!window.right)
            quads.add(edge(frame, wall, far, top, far, bottom, 1, 0));
        // The frame also turns around the cryostats that are missing in the corners
        addCorner(quads, frame, wall, window.left && window.up && !window.topLeft, true, true);
        addCorner(quads, frame, wall, window.right && window.up && !window.topRight, false, true);
        addCorner(quads, frame, wall, window.left && window.down && !window.bottomLeft, true, false);
        addCorner(quads, frame, wall, window.right && window.down && !window.bottomRight, false, false);
    }

    /** The same picture seen from behind, on the other side of the wall. */
    private static BakedQuad turnInside(BakedQuad quad, Direction wall, double depth) {
        int[] from = quad.getVertices();
        int[] to = new int[from.length];
        int stride = BakedQuadHelper.VERTEX_STRIDE;
        Vec3 inwards = Vec3.atLowerCornerOf(wall.getOpposite().getNormal());
        for (int vertex = 0; vertex < 4; vertex++) {
            System.arraycopy(from, (3 - vertex) * stride, to, vertex * stride, stride);
            BakedQuadHelper.setXYZ(to, vertex, BakedQuadHelper.getXYZ(to, vertex).add(inwards.scale(depth)));
            BakedQuadHelper.setNormalXYZ(to, vertex, inwards);
        }
        return new BakedQuad(to, quad.getTintIndex(), wall.getOpposite(), quad.getSprite(), quad.isShade(), false);
    }

    private static void addCorner(List<BakedQuad> quads, BakedQuad frame, Direction wall, boolean missing, boolean left, boolean top) {
        if (!missing)
            return;
        int u = left ? FRAME : 16 - FRAME;
        int v = top ? FRAME : 16 - FRAME;
        int cornerU = left ? 0 : 16;
        int cornerV = top ? 0 : 16;
        quads.add(edge(frame, wall, Math.min(u, cornerU), v, Math.max(u, cornerU), v, 0, top ? -1 : 1));
        quads.add(edge(frame, wall, u, Math.min(v, cornerV), u, Math.max(v, cornerV), left ? -1 : 1, 0));
    }

    /**
     * A line on the picture of the frame, in pixels, made as deep as the glass.
     *
     * @param du where the frame is from this line, to use its last pixels
     */
    private static BakedQuad edge(BakedQuad frame, Direction wall, int u0, int v0, int u1, int v1, int du, int dv) {
        int[] from = frame.getVertices();
        Vec3 corner = BakedQuadHelper.getXYZ(from, 0);
        Vec3 down = BakedQuadHelper.getXYZ(from, 1).subtract(corner).scale(1 / 16.0);
        Vec3 across = BakedQuadHelper.getXYZ(from, 3).subtract(corner).scale(1 / 16.0);
        Vec3 inwards = Vec3.atLowerCornerOf(wall.getOpposite().getNormal()).scale(THICKNESS);
        // Away from the frame
        Vec3 normal = across.scale(-du).add(down.scale(-dv)).normalize();
        Vec3 along = across.scale(u1 - u0).add(down.scale(v1 - v0));
        boolean reversed = along.cross(inwards).dot(normal) < 0;
        int[] to = from.clone();
        for (int vertex = 0; vertex < 4; vertex++) {
            // Start, end, then the same ones on the glass
            int step = reversed ? 3 - vertex : vertex;
            boolean end = step == 1 || step == 2;
            boolean deep = step > 1;
            int u = end ? u1 : u0;
            int v = end ? v1 : v0;
            Vec3 pos = corner.add(across.scale(u)).add(down.scale(v));
            BakedQuadHelper.setXYZ(to, vertex, deep ? pos.add(inwards) : pos);
            BakedQuadHelper.setNormalXYZ(to, vertex, normal);
            // Just inside of the last pixel
            float pictureU = u + du * (deep ? 0.05F : 0.95F);
            float pictureV = v + dv * (deep ? 0.05F : 0.95F);
            BakedQuadHelper.setU(to, vertex, mix(BakedQuadHelper.getU(from, 0), BakedQuadHelper.getU(from, 3), pictureU));
            BakedQuadHelper.setV(to, vertex, mix(BakedQuadHelper.getV(from, 0), BakedQuadHelper.getV(from, 1), pictureV));
        }
        return new BakedQuad(to, frame.getTintIndex(), Direction.getNearest(normal.x, normal.y, normal.z), frame.getSprite(),
                frame.isShade(), false);
    }

    private static float mix(float start, float end, float pixels) {
        return start + (end - start) * pixels / 16;
    }
}
