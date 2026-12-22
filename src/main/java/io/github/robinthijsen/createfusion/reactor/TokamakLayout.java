package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.tterrag.registrate.util.entry.BlockEntry;

import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A complete reactor, machines and windows included. Positions are relative to its center. */
public class TokamakLayout {
    private static final int BLANKET_PORTS_PER_MACHINE = 3;

    public final Map<BlockPos, BlockState> blocks = new HashMap<>();
    public final BlockPos controller;
    private final Map<Block, List<BlockPos>> machines = new HashMap<>();

    public TokamakLayout(TokamakSize size, Direction front) {
        TokamakShape shape = size.shape;
        for (Cell cell : shape.cells)
            blocks.put(pos(cell), TokamakStructure.ideal(cell));

        // A band of windows above the machines
        for (Cell cell : shape.cells) {
            if (cell.part() == Part.BELT && cell.y() == 1)
                blocks.put(pos(cell), CFBlocks.REACTOR_WALL.getDefaultState().setValue(ReactorWallBlock.WINDOW, true));
        }
        blocks.replaceAll((pos, state) -> CFBlocks.BREEDING_BLANKET.has(state)
                ? state.setValue(BreedingBlanketBlock.OPEN, isBehindWindow(pos)) : state);

        controller = BlockPos.ZERO.relative(front, shape.controllerDistance);
        blocks.put(controller, CFBlocks.REACTOR_CONTROLLER.getDefaultState().setValue(ReactorControllerBlock.FACING, front));

        List<BlockEntry<?>> needed = new ArrayList<>();
        for (int i = 0; i < Math.max(1, size.power / 2); i++)
            needed.add(CFBlocks.COOLING_PORT);
        for (int i = 0; i < size.machines; i++)
            needed.add(CFBlocks.PLASMA_HEATER);
        // Coil supplies all around, blanket ports in between
        int blanketPorts = BLANKET_PORTS_PER_MACHINE * size.machines;
        for (int i = 0; i < Math.max(size.coilSupplies, blanketPorts); i++) {
            if (i < size.coilSupplies)
                needed.add(CFBlocks.MAGNETIC_COIL);
            if (i < blanketPorts)
                needed.add(CFBlocks.BLANKET_PORT);
        }
        // Back next to the controller, on its other side
        needed.add(CFBlocks.DIVERTOR_PORT);
        for (int i = 0; i < size.machines; i++)
            needed.add(CFBlocks.VACUUM_PUMP);
        for (int i = 0; i < size.machines; i++)
            needed.add(CFBlocks.FUEL_INJECTOR);

        List<BlockState> spots = new ArrayList<>();
        List<BlockPos> positions = new ArrayList<>();
        Set<BlockPos> fronts = new HashSet<>();
        shape.cells.stream()
                .filter(cell -> cell.part() == Part.BELT && cell.y() == 0 && pos(cell).distManhattan(controller) > 1)
                .sorted(Comparator.comparingDouble(cell -> angleFrom(front, cell)))
                .forEach(cell -> {
                    Direction outward = outward(shape, cell);
                    if (outward == null || !fronts.add(pos(cell).relative(outward)))
                        return;
                    positions.add(pos(cell));
                    spots.add(CFBlocks.MAGNETIC_COIL.getDefaultState().setValue(FrontShaftBlock.FACING, outward));
                });
        for (int i = 0; i < needed.size(); i++) {
            int spot = i * positions.size() / needed.size();
            BlockState state = needed.get(i).get().defaultBlockState();
            if (state.hasProperty(FrontShaftBlock.FACING))
                state = state.setValue(FrontShaftBlock.FACING, spots.get(spot).getValue(FrontShaftBlock.FACING));
            blocks.put(positions.get(spot), state);
            machines.computeIfAbsent(state.getBlock(), block -> new ArrayList<>()).add(positions.get(spot));
        }
    }

    /** Where these machines are, starting next to the controller. */
    public List<BlockPos> find(BlockEntry<?> machine) {
        return machines.getOrDefault(machine.get(), List.of());
    }

    private boolean isBehindWindow(BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState neighbor = blocks.get(pos.relative(side));
            if (neighbor != null && CFBlocks.REACTOR_WALL.has(neighbor) && neighbor.getValue(ReactorWallBlock.WINDOW))
                return true;
        }
        return false;
    }

    /** Side with room for a shaft and what drives it. */
    private static Direction outward(TokamakShape shape, Cell cell) {
        Direction main = Direction.getNearest((float) cell.x(), 0, cell.z());
        for (Direction side : new Direction[] {main, main.getClockWise(), main.getCounterClockWise()}) {
            boolean away = side.getStepX() * cell.x() + side.getStepZ() * cell.z() > 0;
            if (away && isFree(shape, cell, side, 1) && isFree(shape, cell, side, 2))
                return side;
        }
        return null;
    }

    private static boolean isFree(TokamakShape shape, Cell cell, Direction side, int distance) {
        return shape.at(cell.x() + distance * side.getStepX(), cell.y(), cell.z() + distance * side.getStepZ()) == null;
    }

    private static double angleFrom(Direction front, Cell cell) {
        double angle = Math.atan2(cell.z(), cell.x()) - Math.atan2(front.getStepZ(), front.getStepX());
        return (angle + 4 * Math.PI) % (2 * Math.PI);
    }

    private static BlockPos pos(Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
    }
}
