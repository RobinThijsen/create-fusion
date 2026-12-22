package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shape of the tokamak, seen from above (C: controller, in the middle of any side):
 * <pre>
 *   floor and roof      middle layer
 *                       . o o o o o .
 *     # # # # #         o           o      #  casing
 *     # # # # #         o   # # #   o      o  casing or reactor part
 *     # # # # #         o   # # #   o         plasma chamber, empty
 *     # # # # #         o   # # #   o      .  anything
 *     # # # # #         o           o
 *                       . o o C o o .
 * </pre>
 * Breeding blankets and divertors can replace any casing. The top and bottom of the middle ring stay free, for pipes and belts.
 */
public class TokamakStructure {
    public static final int RADIUS = 3;
    public static final int REQUIRED_COILS = 4;

    /**
     * Result of a scan.
     *
     * @param problem what is wrong, or null if the reactor is complete
     */
    public record Scan(@Nullable Component problem, List<BlockPos> casing, List<BlockPos> coils,
                       List<BlockPos> heaters, List<BlockPos> injectors, List<BlockPos> turbines,
                       List<BlockPos> blankets, List<BlockPos> divertors) {
        public boolean isComplete() {
            return problem == null;
        }

        private static Scan incomplete(Component problem) {
            return new Scan(problem, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                    List.of());
        }
    }

    public static BlockPos center(BlockPos controller, Direction facing) {
        return controller.relative(facing.getOpposite(), RADIUS);
    }

    public static boolean isLoaded(Level level, BlockPos center) {
        return level.hasChunksAt(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 1, RADIUS));
    }

    public static boolean isChamber(int x, int z) {
        return Math.max(Math.abs(x), Math.abs(z)) == RADIUS - 1;
    }

    /** Checks the blocks around {@code center}. They must be loaded. */
    public static Scan scan(Level level, BlockPos center, BlockPos controller) {
        List<BlockPos> casing = new ArrayList<>();
        List<BlockPos> coils = new ArrayList<>();
        List<BlockPos> heaters = new ArrayList<>();
        List<BlockPos> injectors = new ArrayList<>();
        List<BlockPos> turbines = new ArrayList<>();
        List<BlockPos> blankets = new ArrayList<>();
        List<BlockPos> divertors = new ArrayList<>();

        for (int y = -1; y <= 1; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    boolean edgeX = Math.abs(x) == RADIUS;
                    boolean edgeZ = Math.abs(z) == RADIUS;
                    if (pos.equals(controller) || edgeX && edgeZ || y != 0 && (edgeX || edgeZ))
                        continue;

                    BlockState state = level.getBlockState(pos);
                    if (y == 0 && isChamber(x, z)) {
                        if (!state.isAir())
                            return Scan.incomplete(problem("chamber", pos));
                        continue;
                    }
                    if (state.is(CFTags.REACTOR_CASING)) {
                        casing.add(pos);
                        continue;
                    }
                    if (CFBlocks.BREEDING_BLANKET.has(state)) {
                        blankets.add(pos);
                        continue;
                    }
                    if (CFBlocks.DIVERTOR.has(state)) {
                        divertors.add(pos);
                        continue;
                    }
                    if (!edgeX && !edgeZ)
                        return Scan.incomplete(problem("casing", pos));

                    Direction outward = edgeX
                            ? x > 0 ? Direction.EAST : Direction.WEST
                            : z > 0 ? Direction.SOUTH : Direction.NORTH;
                    List<BlockPos> parts;
                    if (CFBlocks.MAGNETIC_COIL.has(state))
                        parts = coils;
                    else if (CFBlocks.PLASMA_HEATER.has(state))
                        parts = heaters;
                    else if (CFBlocks.FUEL_INJECTOR.has(state))
                        parts = injectors;
                    else if (CFBlocks.FUSION_TURBINE.has(state))
                        parts = turbines;
                    else
                        return Scan.incomplete(problem("port", pos));
                    if (state.getValue(FrontShaftBlock.FACING) != outward)
                        return Scan.incomplete(problem("port", pos));
                    parts.add(pos);
                }
            }
        }

        Component problem = null;
        if (coils.size() < REQUIRED_COILS)
            problem = CFLang.translate("structure.coils", coils.size()).component();
        else if (heaters.isEmpty())
            problem = CFLang.translate("structure.heater").component();
        else if (injectors.isEmpty())
            problem = CFLang.translate("structure.injector").component();
        else if (turbines.isEmpty())
            problem = CFLang.translate("structure.turbine").component();
        return new Scan(problem, casing, coils, heaters, injectors, turbines, blankets, divertors);
    }

    private static Component problem(String key, BlockPos pos) {
        return CFLang.translate("structure." + key, pos.toShortString()).component();
    }
}
