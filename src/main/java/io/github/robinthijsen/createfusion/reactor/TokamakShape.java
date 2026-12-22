package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Where each block of a tokamak goes, relative to its center. Free of any Minecraft class so that it can be unit tested.
 *
 * <p>From the plasma outwards: an elliptic ring of empty space, the lining (breeding blanket, divertor at the
 * bottom), the vacuum vessel, then the magnets. Every shape is the same seen from its four sides, so that the
 * controller can be on any of them.
 */
public final class TokamakShape {
    public enum Part {
        CHAMBER, BLANKET, DIVERTOR, VESSEL,
        /** Vessel that machines can replace, because there is room in front of it. */
        BELT,
        TOROIDAL_COIL, POLOIDAL_COIL, SOLENOID
    }

    public enum Axis { X, Y, Z }

    /** @param axis the way pillars are meant to be turned. The reactor works anyway. */
    public record Cell(int x, int y, int z, Part part, Axis axis) {}

    private record Key(int x, int y, int z) {}

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    /** Highest layer where machines can go, above or below the middle. */
    private static final int BELT_HEIGHT = 1;

    /** Distance from the center to the middle of the plasma. */
    public final double majorRadius;
    /** Half width and half height of the plasma. */
    public final double halfWidth;
    public final double halfHeight;
    /** Distance from the center to the controller. */
    public final int controllerDistance;
    /** Farthest block from the center, horizontally and vertically. */
    public final int reach;
    public final int height;

    /** From the bottom to the top. */
    public final List<Cell> cells;
    /** Number of blocks in all the magnets. */
    public final int coils;
    private final List<Cell> coilCells;
    private final Map<Key, Cell> byPosition = new HashMap<>();
    private final Map<Part, Integer> counts = new EnumMap<>(Part.class);

    TokamakShape(double majorRadius, double halfWidth, double halfHeight, int toroidalCoils) {
        this.majorRadius = majorRadius;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;

        int range = (int) Math.ceil(majorRadius + halfWidth + 5);
        int rangeY = (int) Math.ceil(halfHeight + 5);
        Map<Key, Part> parts = new HashMap<>();

        fill(parts, range, rangeY, Part.CHAMBER, 0.2);
        // The neighbors as well: a layer without holes, even where the ellipse is steep
        grow(parts, Part.CHAMBER, Part.BLANKET);
        fill(parts, range, rangeY, Part.BLANKET, 1.2);
        for (Key key : List.copyOf(parts.keySet())) {
            if (parts.get(key) == Part.BLANKET && parts.get(new Key(key.x, key.y + 1, key.z)) == Part.CHAMBER)
                parts.put(key, Part.DIVERTOR);
        }
        grow(parts, Part.BLANKET, Part.VESSEL);
        grow(parts, Part.DIVERTOR, Part.VESSEL);
        fill(parts, range, rangeY, Part.VESSEL, 2.2);
        magnets(parts, range, rangeY, toroidalCoils);

        int distance = 0;
        while (parts.get(new Key(0, 0, distance + 1)) != null || distance < majorRadius)
            distance++;
        controllerDistance = distance;

        for (Key key : List.copyOf(parts.keySet())) {
            if (parts.get(key) == Part.VESSEL && Math.abs(key.y) <= BELT_HEIGHT
                    && Math.hypot(key.x, key.z) > majorRadius && hasRoomInFront(parts, key))
                parts.put(key, Part.BELT);
        }

        List<Cell> list = new ArrayList<>();
        int farthest = 0;
        int highest = 0;
        for (Map.Entry<Key, Part> entry : parts.entrySet()) {
            Key key = entry.getKey();
            Cell cell = new Cell(key.x, key.y, key.z, entry.getValue(), axis(key, entry.getValue()));
            list.add(cell);
            byPosition.put(key, cell);
            counts.merge(entry.getValue(), 1, Integer::sum);
            farthest = Math.max(farthest, Math.max(Math.abs(key.x), Math.abs(key.z)));
            highest = Math.max(highest, Math.abs(key.y));
        }
        list.sort((a, b) -> a.y != b.y ? a.y - b.y : a.x != b.x ? a.x - b.x : a.z - b.z);
        cells = Collections.unmodifiableList(list);
        coilCells = list.stream().filter(cell -> cell.part == Part.TOROIDAL_COIL || cell.part == Part.POLOIDAL_COIL
                || cell.part == Part.SOLENOID).toList();
        coils = coilCells.size();
        reach = farthest;
        height = highest;
    }

    /** @return null outside the reactor */
    public Cell at(int x, int y, int z) {
        return byPosition.get(new Key(x, y, z));
    }

    /** @param random picks a number below the given one */
    Cell randomCoil(IntUnaryOperator random) {
        return coilCells.get(random.applyAsInt(coils));
    }

    public int count(Part part) {
        return counts.getOrDefault(part, 0);
    }

    /** Everything but the empty space, controller included. */
    public int blockCount() {
        return cells.size() - count(Part.CHAMBER);
    }

    /** Whether the block is on the outside of the reactor, where a player can replace it. */
    public boolean isWithinReach(Cell cell) {
        for (int[] side : SIDES) {
            if (at(cell.x + side[0], cell.y + side[1], cell.z + side[2]) == null)
                return true;
        }
        return false;
    }

    /** Fills what is still free of the ellipse grown by {@code margin}. */
    private void fill(Map<Key, Part> parts, int range, int rangeY, Part part, double margin) {
        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                for (int y = -rangeY; y <= rangeY; y++) {
                    if (inRing(Math.hypot(x, z), y, margin))
                        parts.putIfAbsent(new Key(x, y, z), part);
                }
            }
        }
    }

    private boolean inRing(double distance, int y, double margin) {
        double across = (distance - majorRadius) / (halfWidth + margin);
        double up = y / (halfHeight + margin);
        return across * across + up * up <= 1;
    }

    private static void grow(Map<Key, Part> parts, Part from, Part into) {
        for (Key key : List.copyOf(parts.keySet())) {
            if (parts.get(key) != from)
                continue;
            for (int[] side : SIDES)
                parts.putIfAbsent(new Key(key.x + side[0], key.y + side[1], key.z + side[2]), into);
        }
    }

    private void magnets(Map<Key, Part> parts, int range, int rangeY, int toroidalCoils) {
        double solenoid = Math.max(1.5, majorRadius - halfWidth - 4);
        int solenoidHeight = (int) Math.ceil(halfHeight + 3);
        double outerRing = majorRadius + halfWidth + 3.4;
        int outerRingHeight = Math.max(BELT_HEIGHT + 1, (int) Math.floor(halfHeight));
        int upperRingHeight = (int) Math.floor(halfHeight + 4);
        double step = 2 * Math.PI / toroidalCoils;

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                double distance = Math.hypot(x, z);
                // One eighth of a turn is enough: the rest mirrors it. Half a step away from the axis of the controller.
                double angle = Math.atan2(Math.min(Math.abs(x), Math.abs(z)), Math.max(Math.abs(x), Math.abs(z)));
                double nearest = (Math.floor(angle / step) + 0.5) * step;
                boolean onCoil = Math.abs(distance * Math.sin(angle - nearest)) <= 0.75;
                for (int y = -rangeY; y <= rangeY; y++) {
                    Part part = null;
                    if (onCoil && inRing(distance, y, 3.3))
                        part = Part.TOROIDAL_COIL;
                    else if (distance <= solenoid && Math.abs(y) <= solenoidHeight)
                        part = Part.SOLENOID;
                    else if (Math.abs(distance - outerRing) <= 0.6 && Math.abs(y) == outerRingHeight
                            || Math.abs(distance - majorRadius) <= 0.6 && Math.abs(y) == upperRingHeight)
                        part = Part.POLOIDAL_COIL;
                    if (part != null)
                        parts.putIfAbsent(new Key(x, y, z), part);
                }
            }
        }
    }

    private static boolean hasRoomInFront(Map<Key, Part> parts, Key key) {
        for (int[] side : SIDES) {
            // Away from the center
            if (side[1] == 0 && side[0] * key.x + side[2] * key.z > 0
                    && !parts.containsKey(new Key(key.x + side[0], key.y, key.z + side[2])))
                return true;
        }
        return false;
    }

    private Axis axis(Key key, Part part) {
        boolean alongX = Math.abs(key.x) >= Math.abs(key.z);
        if (part == Part.POLOIDAL_COIL)
            return alongX ? Axis.Z : Axis.X;
        if (part != Part.TOROIDAL_COIL)
            return Axis.Y;
        double across = Math.abs(Math.hypot(key.x, key.z) - majorRadius) / (halfWidth + 3);
        double up = Math.abs(key.y) / (halfHeight + 3);
        return across >= up ? Axis.Y : alongX ? Axis.X : Axis.Z;
    }
}
