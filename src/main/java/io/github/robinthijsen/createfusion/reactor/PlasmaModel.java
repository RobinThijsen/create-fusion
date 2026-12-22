package io.github.robinthijsen.createfusion.reactor;

/**
 * Simulation of the plasma, free of any Minecraft class so that it can be unit tested.
 *
 * <p>Four quantities have to be balanced:
 * <ul>
 * <li>temperature: raised by the heaters, then by the fusion itself, lost faster when confinement is poor;</li>
 * <li>density: raised by the injectors, lost by leakage;</li>
 * <li>confinement: follows the magnetic coils with some inertia;</li>
 * <li>ash: the helium left by the fusion, which smothers it unless it is pumped out.</li>
 * </ul>
 * A hot, dense plasma exerts pressure. Past what the confinement can hold, instability builds up until the
 * plasma collapses in a disruption. Without enough fuel or confinement it just cools down.
 */
public class PlasmaModel {
    /** Temperature at which fusion is most efficient, in millions of degrees. */
    public static final double PEAK_TEMPERATURE = 150;
    public static final double MAX_DENSITY = 2;
    /** Drive of superconducting coils at full speed, compared to copper ones. */
    public static final double SUPERCONDUCTING_FIELD = 1.8;

    private static final double HEATER_RATE = 4;
    private static final double SELF_HEATING_RATE = 13;
    /** Seconds the plasma holds its heat for at full confinement. */
    private static final double CONFINEMENT_TIME = 15;
    /** Pressure held at full confinement. */
    private static final double PRESSURE_LIMIT = 1.8;
    private static final double LEAK_RATE = 0.04;
    private static final double VENT_RATE = 0.5;
    private static final double BURN_RATE = 0.01;
    private static final double ASH_RATE = 0.004;
    /** Share of the ash removed per second by the vacuum pumps at full speed. */
    private static final double PUMPING_RATE = 0.16;
    private static final double ASH_LEAK_RATE = 0.002;
    /** Seconds for the coils to go from nothing to full confinement, or back. */
    private static final double COIL_INERTIA = 8;
    /** Seconds for the power output to follow the plasma. */
    private static final double OUTPUT_INERTIA = 5;
    /** Below this temperature the plasma is too cold to damage anything. */
    private static final double DISRUPTION_TEMPERATURE = 30;

    double temperature;
    double density;
    double confinement;
    double instability;
    double ash;
    private double extractedAsh;
    double output;

    /**
     * @param dt       seconds
     * @param heating  running heaters, 1 being one heater at full speed
     * @param coils    drive of the magnetic coils, 0 to 1, or to {@link #SUPERCONDUCTING_FIELD}
     * @param injected density added during this step
     * @param pumping  drive of the vacuum pumps, 0 to 1
     * @param shutdown vent the fuel to put the plasma out safely
     * @return true if the plasma collapsed during this step. It is out afterwards.
     */
    public boolean step(double dt, double heating, double coils, double injected, double pumping, boolean shutdown) {
        double maxChange = dt / COIL_INERTIA;
        confinement += clamp(clamp(coils, 0, SUPERCONDUCTING_FIELD) - confinement, -maxChange, maxChange);

        double power = fusionPower();
        double leak = shutdown ? VENT_RATE : LEAK_RATE;
        density = clamp(density + injected - (density * leak + power * BURN_RATE) * dt, 0, MAX_DENSITY);

        extractedAsh = ash * PUMPING_RATE * clamp(pumping, 0, 1) * dt;
        ash = clamp(ash + power * ASH_RATE * dt - extractedAsh - ash * (shutdown ? VENT_RATE : ASH_LEAK_RATE) * dt, 0, 1);

        double heat = heating * HEATER_RATE / Math.max(density, 1);
        if (density > 0)
            heat += SELF_HEATING_RATE * power / Math.max(density, 0.05);
        // A stronger field than copper can make holds more pressure, not more heat
        double loss = temperature / (CONFINEMENT_TIME * Math.clamp(confinement, 0.1, 1));
        temperature = Math.max(0, temperature + (heat - loss) * dt);

        // Nothing left to be hot
        if (shutdown && density < 0.01)
            extinguish();

        output += (fusionPower() - output) * Math.min(1, dt / OUTPUT_INERTIA);
        if (output < 1e-4)
            output = 0;

        double pressure = pressure();
        if (pressure > 1 && temperature > DISRUPTION_TEMPERATURE)
            instability += Math.min(pressure - 1, 0.5) * dt;
        else
            instability = Math.max(0, instability - 0.1 * dt);

        if (instability < 1)
            return false;
        extinguish();
        return true;
    }

    /** Loses the plasma at once. The coils and the heat already extracted fade on their own. */
    public void extinguish() {
        temperature = 0;
        density = 0;
        instability = 0;
        ash = 0;
    }

    /** Back to a cold, unpowered reactor. */
    public void reset() {
        extinguish();
        confinement = 0;
        output = 0;
    }

    /** Fusion power, 1 being the nominal power of the reactor. */
    public double fusionPower() {
        double x = temperature / PEAK_TEMPERATURE;
        return density * density * (1 - ash) * (1 - ash) * Math.pow(x, 4) * Math.exp(4 * (1 - x));
    }

    /** Pressure relative to what the confinement can hold: the plasma is unstable above 1. */
    public double pressure() {
        return density * temperature / PEAK_TEMPERATURE / (PRESSURE_LIMIT * Math.max(confinement, 0.05));
    }

    public double temperature() {
        return temperature;
    }

    public double density() {
        return density;
    }

    public double confinement() {
        return confinement;
    }

    /** Helium in the way of the fusion, 0 to 1. */
    public double ash() {
        return ash;
    }

    /** Helium taken out by the pumps during the last step, in the same unit. */
    public double extractedAsh() {
        return extractedAsh;
    }

    /** Progress towards a disruption, 0 to 1. */
    public double instability() {
        return instability;
    }

    /** Heat given to the cooling water, 1 being the nominal power of the reactor. */
    public double output() {
        return output;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
