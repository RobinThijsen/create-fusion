package io.github.robinthijsen.createfusion.client;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Hides the frames between blocks of the same kind. The sheets are made by tools/connected_textures.py. */
public class CFConnectedTextures {
    public static ConnectedTextureBehaviour cube(String name) {
        return new SimpleCTBehaviour(shift(name));
    }

    /** The divertor port is part of the casing. Machines are not: the frame shows around them. */
    public static ConnectedTextureBehaviour casing() {
        return new SimpleCTBehaviour(shift("tungsten_casing")) {
            @Override
            public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                                      BlockPos otherPos, Direction face) {
                return isCasing(state) && isCasing(other) && !isBeingBlocked(state, level, pos, otherPos, face);
            }
        };
    }

    private static boolean isCasing(BlockState state) {
        return CFBlocks.TUNGSTEN_CASING.has(state) || CFBlocks.DIVERTOR_PORT.has(state);
    }

    /** Blocks connect when there is no wall between them, so as to look like a single machine. */
    public static ConnectedTextureBehaviour turbine() {
        CTSpriteShiftEntry side = shift("turbine_side");
        CTSpriteShiftEntry top = shift("turbine_top");
        return new ConnectedTextureBehaviour.Base() {
            @Override
            public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
                return direction.getAxis().isHorizontal() ? side : top;
            }

            @Override
            public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                                      BlockPos otherPos, Direction face) {
                BlockPos way = otherPos.subtract(pos);
                return CFBlocks.FUSION_TURBINE.has(state) && CFBlocks.FUSION_TURBINE.has(other) && way.getY() == 0
                        && isOpen(state, way.getX(), 0) && isOpen(state, 0, way.getZ());
            }

            private boolean isOpen(BlockState state, int x, int z) {
                return x == 0 && z == 0 || !state.getValue(FusionTurbineBlock.WALLS.get(Direction.getNearest((float) x, 0, z)));
            }
        };
    }

    public static ConnectedTextureBehaviour coil(String name) {
        return new CoilBehaviour(name);
    }

    /** Only the sides: the top and the bottom have no frame. */
    public static ConnectedTextureBehaviour sides(String name) {
        CTSpriteShiftEntry shift = shift(name);
        return new ConnectedTextureBehaviour.Base() {
            @Override
            public CTSpriteShiftEntry getShift(BlockState state, Direction side, TextureAtlasSprite sprite) {
                return side.getAxis().isVertical() ? null : shift;
            }
        };
    }

    private static CTSpriteShiftEntry shift(String name) {
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, CreateFusion.id("block/" + name),
                CreateFusion.id("block/" + name + "_connected"));
    }

    /** Coils side by side make a thicker one, as long as they run the same way. */
    private static class CoilBehaviour extends ConnectedTextureBehaviour.Base {
        private final CTSpriteShiftEntry vertical;
        private final CTSpriteShiftEntry horizontal;
        private final CTSpriteShiftEntry end;

        CoilBehaviour(String name) {
            vertical = shift(name);
            horizontal = shift(name + "_horizontal");
            end = shift(name + "_end");
        }

        @Override
        public CTSpriteShiftEntry getShift(BlockState state, Direction side, TextureAtlasSprite sprite) {
            Direction.Axis axis = state.getValue(RotatedPillarBlock.AXIS);
            if (side.getAxis() == axis)
                return end;
            // Same as in the models: see CFBlocks
            boolean isVertical = axis == Direction.Axis.Y || axis == Direction.Axis.Z && side.getAxis().isVertical();
            return isVertical ? vertical : horizontal;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                                  BlockPos otherPos, Direction face) {
            return super.connectsTo(state, other, level, pos, otherPos, face)
                    && state.getValue(RotatedPillarBlock.AXIS) == other.getValue(RotatedPillarBlock.AXIS);
        }
    }
}
