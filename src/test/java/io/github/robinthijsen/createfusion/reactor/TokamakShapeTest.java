package io.github.robinthijsen.createfusion.reactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TokamakShapeTest {
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    @ParameterizedTest
    @CsvSource({"5, 0.8, 1, 8, 1401", "6, 1.5, 2, 8, 2151", "8, 2, 3, 12, 3525", "11, 3, 4, 16, 6183"})
    void isClosedSymmetricAndDoesNotChange(double major, double halfWidth, double halfHeight, int coils, int blocks) {
        TokamakShape shape = new TokamakShape(major, halfWidth, halfHeight, coils);
        // Changing a shape breaks the reactors already built
        assertEquals(blocks, shape.blockCount());
        assertEquals(Part.BELT, shape.at(0, 0, shape.controllerDistance).part());

        for (Cell cell : shape.cells) {
            Cell turned = shape.at(cell.z(), cell.y(), -cell.x());
            Cell mirrored = shape.at(-cell.x(), cell.y(), cell.z());
            assertTrue(turned != null && turned.part() == cell.part(), "Not the same from the side: " + cell);
            assertTrue(mirrored != null && mirrored.part() == cell.part(), "Not the same in a mirror: " + cell);

            boolean lining = cell.part() == Part.BLANKET || cell.part() == Part.DIVERTOR;
            if (cell.part() != Part.CHAMBER && !lining)
                continue;
            for (int[] side : SIDES) {
                Cell next = shape.at(cell.x() + side[0], cell.y() + side[1], cell.z() + side[2]);
                assertNotNull(next, "Hole next to " + cell);
                if (cell.part() == Part.CHAMBER)
                    assertTrue(next.part() == Part.CHAMBER || next.part() == Part.BLANKET || next.part() == Part.DIVERTOR,
                            "The plasma touches " + next);
            }
        }
    }
}
