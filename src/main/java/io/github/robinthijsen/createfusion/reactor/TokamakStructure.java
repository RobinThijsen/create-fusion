package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Compares what is built with a {@link TokamakShape}. */
public class TokamakStructure {
    /**
     * Result of a scan.
     *
     * @param problem what is wrong, or null if the reactor is complete
     * @param missing number of blocks left to place, for each part that lacks some
     * @param superconducting number of coils that are
     * @param alloyDivertors number of divertors that wear out
     * @param casing  vessel that a player can reach to replace it
     */
    public record Scan(@Nullable Component problem, Map<Part, Integer> missing, int superconducting, int alloyDivertors,
                       List<BlockPos> casing, List<BlockPos> coilSupplies, List<BlockPos> heaters,
                       List<BlockPos> injectors, List<BlockPos> vacuumPumps, List<BlockPos> blanketPorts, List<BlockPos> divertorPorts) {
        public boolean isComplete() {
            return problem == null;
        }
    }

    public static BlockPos center(BlockPos controller, Direction facing, TokamakShape shape) {
        return controller.relative(facing.getOpposite(), shape.controllerDistance);
    }

    public static boolean isLoaded(Level level, BlockPos center, TokamakShape shape) {
        return level.hasChunksAt(center.offset(-shape.reach, -shape.height, -shape.reach),
                center.offset(shape.reach, shape.height, shape.reach));
    }

    /** Checks the blocks around {@code center}. They must be loaded. */
    public static Scan scan(Level level, BlockPos center, BlockPos controller, TokamakSize size) {
        TokamakShape shape = size.shape;
        Map<Part, Integer> missing = new EnumMap<>(Part.class);
        List<BlockPos> casing = new ArrayList<>();
        List<BlockPos> coilSupplies = new ArrayList<>();
        List<BlockPos> heaters = new ArrayList<>();
        List<BlockPos> injectors = new ArrayList<>();
        List<BlockPos> vacuumPumps = new ArrayList<>();
        List<BlockPos> blanketPorts = new ArrayList<>();
        List<BlockPos> divertorPorts = new ArrayList<>();
        BlockPos obstacle = null;
        int superconducting = 0;
        int alloyDivertors = 0;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Cell cell : shape.cells) {
            pos.setWithOffset(center, cell.x(), cell.y(), cell.z());
            if (pos.equals(controller))
                continue;
            BlockState state = level.getBlockState(pos);
            if (!isRight(state, cell, shape)) {
                missing.merge(cell.part(), 1, Integer::sum);
                if (cell.part() == Part.CHAMBER && obstacle == null)
                    obstacle = pos.immutable();
                continue;
            }
            if (state.getBlock() instanceof SuperconductingCoilBlock)
                superconducting++;
            if (CFBlocks.ALLOY_DIVERTOR.has(state))
                alloyDivertors++;
            if (cell.part() != Part.VESSEL && cell.part() != Part.BELT)
                continue;
            if (state.is(CFTags.REACTOR_CASING)) {
                if (shape.isWithinReach(cell))
                    casing.add(pos.immutable());
            } else if (CFBlocks.MAGNETIC_COIL.has(state))
                coilSupplies.add(pos.immutable());
            else if (CFBlocks.PLASMA_HEATER.has(state))
                heaters.add(pos.immutable());
            else if (CFBlocks.FUEL_INJECTOR.has(state))
                injectors.add(pos.immutable());
            else if (CFBlocks.VACUUM_PUMP.has(state))
                vacuumPumps.add(pos.immutable());
            else if (CFBlocks.BLANKET_PORT.has(state))
                blanketPorts.add(pos.immutable());
            else
                divertorPorts.add(pos.immutable());
        }

        Component problem = null;
        int left = missing.values().stream().mapToInt(Integer::intValue).sum() - missing.getOrDefault(Part.CHAMBER, 0);
        if (obstacle != null && left == 0)
            problem = CFLang.translate("structure.chamber", obstacle.toShortString()).component();
        else if (left > 0)
            problem = CFLang.translate("structure.missing", left).component();
        else if (coilSupplies.size() < size.coilSupplies)
            problem = CFLang.translate("structure.coils", coilSupplies.size(), size.coilSupplies).component();
        else if (heaters.size() < size.machines)
            problem = CFLang.translate("structure.heaters", heaters.size(), size.machines).component();
        else if (injectors.size() < size.machines)
            problem = CFLang.translate("structure.injectors", injectors.size(), size.machines).component();
        else if (vacuumPumps.size() < size.machines)
            problem = CFLang.translate("structure.pumps", vacuumPumps.size(), size.machines).component();
        else if (alloyDivertors > 0 && divertorPorts.isEmpty())
            problem = CFLang.translate("structure.divertor").component();
        return new Scan(problem, missing, superconducting, alloyDivertors, casing, coilSupplies, heaters, injectors, vacuumPumps,
                blanketPorts, divertorPorts);
    }

    /** Whether this block can be where the reactor has this cell. */
    public static boolean isRight(BlockState state, Cell cell, TokamakShape shape) {
        return switch (cell.part()) {
            case CHAMBER -> state.isAir();
            case BLANKET -> CFBlocks.BREEDING_BLANKET.has(state);
            case DIVERTOR -> CFBlocks.DIVERTOR.has(state) || CFBlocks.ALLOY_DIVERTOR.has(state);
            case VESSEL -> state.is(CFTags.REACTOR_CASING);
            case BELT -> state.is(CFTags.REACTOR_CASING) || CFBlocks.BLANKET_PORT.has(state)
                    || CFBlocks.DIVERTOR_PORT.has(state) || isReactorMachine(state) && hasRoomInFront(state, cell, shape);
            case TOROIDAL_COIL -> CFBlocks.TOROIDAL_COIL.has(state) || CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.has(state);
            case POLOIDAL_COIL -> CFBlocks.POLOIDAL_COIL.has(state) || CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL.has(state);
            case SOLENOID -> CFBlocks.SOLENOID.has(state) || CFBlocks.SUPERCONDUCTING_SOLENOID.has(state);
        };
    }

    private static boolean isReactorMachine(BlockState state) {
        return CFBlocks.MAGNETIC_COIL.has(state) || CFBlocks.PLASMA_HEATER.has(state)
                || CFBlocks.FUEL_INJECTOR.has(state) || CFBlocks.VACUUM_PUMP.has(state);
    }

    /** The shaft has to come out of the reactor. */
    private static boolean hasRoomInFront(BlockState state, Cell cell, TokamakShape shape) {
        Direction front = state.getValue(FrontShaftBlock.FACING);
        return shape.at(cell.x() + front.getStepX(), cell.y() + front.getStepY(), cell.z() + front.getStepZ()) == null;
    }

    /** What to build there. Machines replace the walls of the belt afterwards. */
    public static BlockState ideal(Cell cell) {
        return switch (cell.part()) {
            case CHAMBER -> Blocks.AIR.defaultBlockState();
            case BLANKET -> CFBlocks.BREEDING_BLANKET.getDefaultState();
            case DIVERTOR -> CFBlocks.DIVERTOR.getDefaultState();
            case VESSEL, BELT -> CFBlocks.TUNGSTEN_CASING.getDefaultState();
            case TOROIDAL_COIL -> pillar(CFBlocks.TOROIDAL_COIL.getDefaultState(), cell);
            case POLOIDAL_COIL -> pillar(CFBlocks.POLOIDAL_COIL.getDefaultState(), cell);
            case SOLENOID -> pillar(CFBlocks.SOLENOID.getDefaultState(), cell);
        };
    }

    private static BlockState pillar(BlockState state, Cell cell) {
        return state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.valueOf(cell.axis().name()));
    }

    /**
     * Cells to build next: those of the lowest layer that is not finished. Empty if everything is in place.
     * The controller is left out.
     */
    public static List<Cell> nextLayer(BlockGetter level, BlockPos center, BlockPos controller, TokamakShape shape) {
        List<Cell> cells = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Cell cell : shape.cells) {
            if (!cells.isEmpty() && cells.getFirst().y() != cell.y())
                break;
            pos.setWithOffset(center, cell.x(), cell.y(), cell.z());
            if (!pos.equals(controller) && !isRight(level.getBlockState(pos), cell, shape))
                cells.add(cell);
        }
        return cells;
    }
}
