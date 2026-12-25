package io.github.robinthijsen.createfusion.client;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.cold.CryostatBlock;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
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

    /** The divertor port is part of the casing, and so are the machines of the wall. */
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
        return CFBlocks.TUNGSTEN_CASING.has(state) || CFBlocks.DIVERTOR_PORT.has(state) || state.getBlock() instanceof FrontShaftBlock;
    }

    public static ConnectedTextureBehaviour coil(String name) {
        return new CoilBehaviour(name);
    }

    /** The bottom has no frame. */
    public static ConnectedTextureBehaviour cryostat() {
        CTSpriteShiftEntry frame = shift("cryostat");
        CTSpriteShiftEntry glass = shift("cryostat_glass");
        CTSpriteShiftEntry hatch = shift("cryostat_top");
        CTSpriteShiftEntry lid = shift("cryostat_lid");
        return new ConnectedTextureBehaviour.Base() {
            /** Walls can be seen from the inside, whatever is against them. */
            @Override
            public boolean buildContextForOccludedDirections() {
                return true;
            }

            @Override
            public @Nullable CTSpriteShiftEntry getShift(BlockState state, Direction side, @Nullable TextureAtlasSprite sprite) {
                return switch (side) {
                    case UP -> state.getValue(CryostatBlock.HATCH) ? hatch : lid;
                    case DOWN -> null;
                    default -> sprite != null && sprite == glass.getOriginal() ? glass : frame;
                };
            }
        };
    }

    /** Plates, that go as far as there are exchangers side by side. */
    public static ConnectedTextureBehaviour exchanger() {
        CTSpriteShiftEntry top = shift("exchanger_top");
        CTSpriteShiftEntry side = shift("exchanger_side");
        return new ConnectedTextureBehaviour.Base() {
            /** The other plate can be seen, even when there is a block below this one. */
            @Override
            public boolean buildContextForOccludedDirections() {
                return true;
            }

            @Override
            public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
                return sprite != null && sprite == top.getOriginal() ? top : side;
            }

            @Override
            public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                                      BlockPos otherPos, Direction face) {
                return pos.getY() == otherPos.getY() && super.connectsTo(state, other, level, pos, otherPos, face);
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
