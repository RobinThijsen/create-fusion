package io.github.robinthijsen.createfusion.reactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlasmaModelTest {
    private static final double DT = 0.05;
    /** Density per second injected at 128 RPM. */
    private static final double NORMAL_FEED = 0.05;

    private double pumping = 1;
    private final PlasmaModel plasma = new PlasmaModel();

    /** @return whether the plasma collapsed */
    private boolean run(double seconds, double heating, double coils, double feed, boolean shutdown) {
        for (double t = 0; t < seconds; t += DT) {
            if (plasma.step(DT, heating, coils, feed * DT, pumping, shutdown))
                return true;
        }
        return false;
    }

    private void ignite() {
        assertFalse(run(90, 1, 1, NORMAL_FEED, false));
        assertTrue(plasma.fusionPower() > 0.8, "power " + plasma.fusionPower());
    }

    @Test
    void burnsWithoutHeaterOnceIgnited() {
        ignite();
        assertFalse(run(3600, 0, 1, NORMAL_FEED, false));
        assertEquals(1, plasma.output(), 0.2);
        assertTrue(plasma.pressure() < 1);
    }

    @Test
    void doesNotIgniteWithoutHeater() {
        run(600, 0, 1, NORMAL_FEED, false);
        assertEquals(0, plasma.output());
    }

    @Test
    void doesNotIgniteWithoutFuel() {
        assertFalse(run(600, 4, 1, 0, false));
        assertEquals(0, plasma.output());
    }

    @Test
    void needsStrongCoils() {
        run(600, 1, 0.5, NORMAL_FEED, false);
        assertTrue(plasma.output() < 0.2, "output " + plasma.output());
    }

    @Test
    void dilutedPlasmaDiesOutQuietly() {
        ignite();
        assertFalse(run(600, 0, 1, NORMAL_FEED / 4, false));
        assertEquals(0, plasma.output());
    }

    @Test
    void tooMuchFuelCollapses() {
        ignite();
        assertTrue(run(120, 0, 1, NORMAL_FEED * 2, false));
        assertEquals(0, plasma.temperature());
    }

    @Test
    void losingTheCoilsCollapses() {
        ignite();
        assertTrue(run(20, 0, 0, NORMAL_FEED, false));
    }

    @Test
    void shortCoilOutageIsForgiven() {
        ignite();
        assertFalse(run(1, 0, 0, NORMAL_FEED, false));
        assertFalse(run(120, 0, 1, NORMAL_FEED, false));
        assertTrue(plasma.output() > 0.8);
    }

    @Test
    void shutdownIsSafe() {
        ignite();
        assertFalse(run(15, 0, 1, 0, true));
        assertEquals(0, plasma.temperature());
        assertFalse(run(45, 0, 1, 0, true));
        assertEquals(0, plasma.output());
    }

    @Test
    void ashSmothersThePlasmaWithoutPumps() {
        ignite();
        pumping = 0;
        assertFalse(run(30, 0, 1, NORMAL_FEED, false));
        assertTrue(plasma.fusionPower() > 0.6, "too fast: " + plasma.fusionPower());
        assertFalse(run(270, 0, 1, NORMAL_FEED, false));
        assertEquals(0, plasma.output(), 0.01);
    }

    @Test
    void slowPumpsAreNotMuchWorse() {
        ignite();
        pumping = 0.25;
        assertFalse(run(600, 0, 1, NORMAL_FEED, false));
        assertTrue(plasma.fusionPower() > 0.8);
    }

    @Test
    void coldMagnetsHoldTwiceThePower() {
        assertFalse(run(90, 1, PlasmaModel.SUPERCONDUCTING_FIELD, NORMAL_FEED * 2, false));
        assertFalse(run(3600, 0, PlasmaModel.SUPERCONDUCTING_FIELD, NORMAL_FEED * 2, false));
        assertTrue(plasma.output() > 2, "output " + plasma.output());
        assertTrue(plasma.pressure() < 0.95, "pressure " + plasma.pressure());
    }
}
