package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.client.PlasmaHum;
import io.github.robinthijsen.createfusion.client.ReactorPlan;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.registry.CFSounds;
import io.github.robinthijsen.createfusion.steam.SteamBoilerBlockEntity;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.createmod.catnip.lang.LangBuilder;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Checks the structure and runs the plasma. The other parts only do what it tells them. */
public class ReactorControllerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** Speed, in RPM, at which coils, heaters and injectors give their maximum. */
    static final float FULL_SPEED = 256;

    private static final double TICK = 1 / 20.0;
    private static final int SCAN_INTERVAL = 20;
    private static final int SYNC_INTERVAL = 10;
    private static final int ALARM_INTERVAL = 25;
    /** Seconds for the coil supplies to charge the solenoid, at full speed. */
    private static final double CHARGE_TIME = 20;
    /** Seconds for the vacuum pumps to empty the chamber, at full speed, and for air to get back in without them. */
    private static final double PUMPING_TIME = 20;
    private static final double VACUUM_LEAK_TIME = 120;
    /** mB of water heated per tick at the nominal power of the smallest reactor. */
    public static final int HOT_WATER_RATE = 32;
    /** Seconds without water, at nominal power, before the reactor stops by itself. */
    private static final double OVERHEATING_TIME = 30;
    private static final double COOLDOWN_TIME = 20;
    private static final double OVERHEATING_ALARM = 0.1;
    /** mB of helium for a chamber full of ash. A machine at nominal power gives about 2 mB per second. */
    private static final int HELIUM = 500;

    public enum Status {
        INCOMPLETE(ChatFormatting.RED),
        PUMPING(ChatFormatting.AQUA),
        CHARGING(ChatFormatting.AQUA),
        UNLOADED(ChatFormatting.GRAY),
        IDLE(ChatFormatting.GRAY),
        HEATING(ChatFormatting.GOLD),
        BURNING(ChatFormatting.GREEN),
        UNSTABLE(ChatFormatting.RED),
        OVERHEATING(ChatFormatting.RED),
        TRIPPED(ChatFormatting.RED),
        SHUTDOWN(ChatFormatting.YELLOW);

        private final ChatFormatting color;

        Status(ChatFormatting color) {
            this.color = color;
        }

        private LangBuilder text() {
            return CFLang.translate("reactor.status." + name().toLowerCase(Locale.ROOT)).style(color);
        }
    }

    private final PlasmaModel plasma = new PlasmaModel();
    private ScrollOptionBehaviour<TokamakSize> size;
    /** Whether to show players what is left to build. */
    private boolean planShown;
    /** Charge of the solenoid, 0 to 1. The plasma only forms once it is full, and uses it up. */
    private double charge;
    private boolean lit;
    private Status status = Status.INCOMPLETE;
    private @Nullable Component problem;
    private Map<Part, Integer> missing = Map.of();
    /** Air taken out of the chamber, 0 to 1. The plasma needs all of it gone. */
    private double vacuum;
    /** Heat that the water did not take away, 0 to 1. At 1, the reactor stops. */
    private double overheat;
    /** Stopped by overheating, until someone starts it again. */
    private boolean tripped;
    /** Shared by all the walls. */
    final ReactorFluids fluids = new ReactorFluids(this);
    /** mB of water heated per second. */
    private int hotWater;
    private double hotWaterLeft;
    private double heliumLeft;
    /** Whether the plasma is wearing out the walls, for lack of lining. */
    private boolean exposed;
    /** Wear of the walls, 0 to 1. At 1, one of them is ruined. */
    private double erosion;
    private int pressureSignal;

    private @Nullable TokamakStructure.Scan structure;
    private int ticksToScan;
    private int ticksToSync;
    private int ticksToAlarm;

    // Client only, 0 to 1
    public final LerpedFloat heat = LerpedFloat.linear().chase(0, 0.1, Chaser.EXP);
    public final LerpedFloat fill = LerpedFloat.linear().chase(0, 0.1, Chaser.EXP);
    /** How close the plasma is to collapsing. */
    public final LerpedFloat strain = LerpedFloat.linear().chase(0, 0.1, Chaser.EXP);
    private int ticksToHum;

    public ReactorControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        size = new ScrollOptionBehaviour<>(TokamakSize.class, CFLang.translate("size.title").component(), this,
                new CenteredSideValueBoxTransform((state, side) -> side == state.getValue(ReactorControllerBlock.FACING))) {
            /** Wrenches are for the plan. */
            @Override
            public boolean bypassesInput(ItemStack mainhandItem) {
                return mainhandItem.is(Tags.Items.TOOLS_WRENCH);
            }
        };
        size.withCallback(i -> structure = null);
        behaviours.add(size);
    }

    public TokamakSize getSize() {
        return size.get();
    }

    void togglePlan() {
        planShown = !planShown;
        notifyUpdate();
    }

    public boolean isPlanShown() {
        return planShown;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            animate();
            return;
        }

        Status previous = status;
        status = run();
        updateSignal();
        playSounds(previous);
        if (--ticksToSync <= 0 && status != Status.IDLE && status != Status.INCOMPLETE || status != previous) {
            ticksToSync = SYNC_INTERVAL;
            notifyUpdate();
        }
    }

    private Status run() {
        BlockPos center = center();
        // Freeze rather than lose the plasma because of a chunk border
        if (!TokamakStructure.isLoaded(level, center, getSize().shape))
            return Status.UNLOADED;

        if (structure == null || --ticksToScan <= 0)
            scan(center);
        if (!structure.isComplete()) {
            plasma.reset();
            exposed = false;
            charge = 0;
            vacuum = 0;
            overheat = 0;
            tripped = false;
            hotWater = 0;
            lit = false;
            return Status.INCOMPLETE;
        }

        boolean signal = level.hasNeighborSignal(worldPosition);
        if (signal)
            restart();
        boolean shutdown = signal || tripped;
        TokamakSize size = getSize();
        double coils = Math.min(1, drive(structure.coilSupplies()) / size.coilSupplies);
        double pumping = Math.min(1, drive(structure.vacuumPumps()) / size.machines);
        boolean ready = chargeSolenoid(shutdown ? 0 : coils) & makeVacuum(pumping);
        double heating = shutdown || !ready ? 0 : drive(structure.heaters()) / size.machines;
        double injected = 0;
        if (!shutdown && ready && plasma.density() < PlasmaModel.MAX_DENSITY) {
            for (BlockPos pos : structure.injectors()) {
                if (level.getBlockEntity(pos) instanceof FuelInjectorBlockEntity injector)
                    injected += injector.inject(TICK) / size.machines;
            }
        }

        boolean collapsed = plasma.step(TICK, heating, coils, injected, pumping, shutdown);
        setChanged();

        cool();
        collectHelium();

        for (BlockPos pos : structure.blanketPorts()) {
            if (level.getBlockEntity(pos) instanceof BlanketPortBlockEntity blanket)
                blanket.irradiate(plasma.fusionPower(), TICK);
        }

        if (collapsed)
            disrupt(center);
        else
            wearOut();

        if (plasma.pressure() > 1)
            return Status.UNSTABLE;
        if (tripped)
            return Status.TRIPPED;
        if (overheat > OVERHEATING_ALARM)
            return Status.OVERHEATING;
        if (shutdown)
            return Status.SHUTDOWN;
        if (plasma.fusionPower() > 0.05)
            return Status.BURNING;
        if (plasma.temperature() > 1)
            return Status.HEATING;
        if (vacuum < 1 && pumping > 0)
            return Status.PUMPING;
        return charge < 1 && coils > 0 ? Status.CHARGING : Status.IDLE;
    }

    /**
     * The solenoid starts the current in the plasma. It has to be charged again once the plasma is out.
     *
     * @return whether the plasma can form, or is there
     */
    private boolean chargeSolenoid(double coils) {
        if (plasma.temperature() > 1) {
            lit = true;
            return true;
        }
        if (lit) {
            lit = false;
            charge = 0;
        }
        charge = Math.min(1, charge + coils * TICK / CHARGE_TIME);
        return charge >= 1;
    }

    /** @return whether the chamber is empty enough for a plasma */
    private boolean makeVacuum(double pumping) {
        if (plasma.temperature() > 1)
            return true;
        vacuum = Mth.clamp(vacuum + TICK * (pumping > 0 ? pumping / PUMPING_TIME : -1 / VACUUM_LEAK_TIME), 0, 1);
        return vacuum >= 1;
    }

    /** Gives the heat to the water in the walls. Without enough of it, the reactor ends up stopping. */
    private void cool() {
        double wanted = plasma.output() * getSize().power * HOT_WATER_RATE + hotWaterLeft;
        int amount = (int) wanted;
        hotWaterLeft = wanted - amount;
        int left = amount - fluids.heat(amount);
        hotWater = (amount - left) * 20;

        double uncooled = amount == 0 || tripped ? 0 : (double) left / amount;
        overheat = Mth.clamp(overheat + TICK * (uncooled > 0.02 ? uncooled * plasma.output() / OVERHEATING_TIME
                : -1 / COOLDOWN_TIME), 0, 1);
        if (overheat >= 1)
            tripped = true;
        if (overheat > OVERHEATING_ALARM)
            burn();
    }

    /** Flames and smoke on the walls. They hold until the reactor stops. */
    private void burn() {
        for (int i = 0; i < 2 * getSize().machines && !structure.casing().isEmpty(); i++) {
            BlockPos pos = Util.getRandom(structure.casing(), level.random);
            ((ServerLevel) level).sendParticles(tripped || i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 0.01);
        }
    }

    /** Whether this block is one of the walls of this reactor, and the reactor is complete. */
    boolean hasWall(BlockPos pos) {
        if (structure == null || !structure.isComplete())
            return false;
        BlockPos center = center();
        TokamakShape.Cell cell = getSize().shape.at(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ());
        return cell != null && (cell.part() == Part.VESSEL || cell.part() == Part.BELT);
    }

    /** Shares fuel between the injectors, starting with the emptiest one. */
    int fillInjectors(FluidStack fuel, FluidAction action) {
        List<IFluidHandler> injectors = new ArrayList<>();
        for (BlockPos pos : structure.injectors()) {
            if (level.getBlockEntity(pos) instanceof FuelInjectorBlockEntity injector)
                injectors.add(injector.tanks);
        }
        injectors.sort(Comparator.comparingInt(tanks -> -tanks.fill(fuel.copyWithAmount(Integer.MAX_VALUE), FluidAction.SIMULATE)));
        int left = fuel.getAmount();
        for (IFluidHandler tanks : injectors) {
            if (left > 0)
                left -= tanks.fill(fuel.copyWithAmount(left), action);
        }
        return fuel.getAmount() - left;
    }

    /** The blanket ports share their lithium and their tritium: one can be loaded, and another one emptied. */
    private void levelBlanketPorts() {
        List<BlanketPortBlockEntity> ports = new ArrayList<>();
        for (BlockPos pos : structure.blanketPorts()) {
            if (level.getBlockEntity(pos) instanceof BlanketPortBlockEntity port)
                ports.add(port);
        }
        BlanketPortBlockEntity.level(ports);
    }

    /** The pumps push the helium through the divertor ports. What does not fit is let out in the air. */
    private void collectHelium() {
        heliumLeft += plasma.extractedAsh() * HELIUM * getSize().machines;
        int amount = (int) heliumLeft;
        heliumLeft -= amount;
        for (BlockPos pos : structure.divertorPorts()) {
            if (amount > 0 && level.getBlockEntity(pos) instanceof DivertorPortBlockEntity divertor)
                amount -= divertor.collect(amount);
        }
    }

    /** Lets a reactor that stopped by itself start again. It has to cool down first. */
    void restart() {
        if (tripped && overheat == 0 && plasma.temperature() < 1)
            tripped = false;
    }

    private void scan(BlockPos center) {
        ticksToScan = SCAN_INTERVAL;
        structure = TokamakStructure.scan(level, center, worldPosition, getSize());
        missing = structure.missing();
        if (structure.isComplete()) {
            levelBlanketPorts();
            for (TokamakShape.Cell cell : getSize().shape.cells) {
                if ((cell.part() == Part.VESSEL || cell.part() == Part.BELT) && level.getBlockEntity(
                        center.offset(cell.x(), cell.y(), cell.z())) instanceof ReactorWallBlockEntity wall)
                    wall.setController(worldPosition);
            }
        }
        if (!Objects.equals(problem, structure.problem())) {
            problem = structure.problem();
            notifyUpdate();
        }
    }

    /** Sum of the speeds of these parts, 1 being one part at full speed. */
    private double drive(List<BlockPos> parts) {
        double sum = 0;
        for (BlockPos pos : parts) {
            if (level.getBlockEntity(pos) instanceof KineticBlockEntity part)
                sum += Math.min(1, Math.abs(part.getSpeed()) / FULL_SPEED);
        }
        return sum;
    }

    /** The neutrons wear out the lining of a divertor or, failing that, the walls. */
    private void wearOut() {
        double wear = plasma.fusionPower() * getSize().machines * TICK / CFConfig.LINING_LIFETIME.get();
        // Too cold to matter: do not take a new plate for it
        if (plasma.fusionPower() < 0.01) {
            exposed = false;
            return;
        }
        for (BlockPos pos : structure.divertorPorts()) {
            if (level.getBlockEntity(pos) instanceof DivertorPortBlockEntity divertor && divertor.absorb(wear)) {
                exposed = false;
                return;
            }
        }

        exposed = true;
        erosion += wear;
        if (erosion < 1 || structure.casing().isEmpty())
            return;
        erosion = 0;
        ticksToScan = 0;
        BlockPos pos = Util.getRandom(structure.casing(), level.random);
        if (CFBlocks.REACTOR_WALL.has(level.getBlockState(pos))) {
            level.setBlockAndUpdate(pos, CFBlocks.ACTIVATED_REACTOR_WALL.getDefaultState());
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2, 0.6F);
        } else {
            level.destroyBlock(pos, false);
        }
    }

    /** The plasma hits the walls: loud, and some of them have to be replaced. */
    private void disrupt(BlockPos center) {
        ServerLevel server = (ServerLevel) level;
        server.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4, 0.6F);
        server.sendParticles(ParticleTypes.EXPLOSION, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                12 * getSize().machines, getSize().shape.majorRadius / 2, 0.5, getSize().shape.majorRadius / 2, 0);

        List<BlockPos> casing = new ArrayList<>(structure.casing());
        Util.shuffle(casing, level.random);
        casing.stream()
                .limit((long) CFConfig.DISRUPTION_DAMAGE.get() * getSize().machines)
                .forEach(pos -> level.destroyBlock(pos, false));
        ticksToScan = 0;
    }

    private void playSounds(Status previous) {
        if (previous == Status.HEATING && status == Status.BURNING)
            level.playSound(null, center(), CFSounds.IGNITION.get(), SoundSource.BLOCKS, 2, 1);
        if (status != Status.UNSTABLE && status != Status.OVERHEATING) {
            ticksToAlarm = 0;
        } else if (--ticksToAlarm <= 0) {
            ticksToAlarm = ALARM_INTERVAL;
            level.playSound(null, worldPosition, CFSounds.ALARM.get(), SoundSource.BLOCKS, 2, 1);
        }
    }

    private void updateSignal() {
        int signal = status == Status.INCOMPLETE ? 0 : Mth.clamp((int) (plasma.pressure() * 15), 0, 15);
        if (signal != pressureSignal) {
            pressureSignal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public BlockPos center() {
        return TokamakStructure.center(worldPosition, getBlockState().getValue(ReactorControllerBlock.FACING),
                getSize().shape);
    }

    public Status getStatus() {
        return status;
    }

    public PlasmaModel getPlasma() {
        return plasma;
    }

    /** 0 to 15, 15 meaning that the plasma is at its limit. */
    public int getPressureSignal() {
        return pressureSignal;
    }

    /** One-line summary for players without goggles. */
    Component describe() {
        if (status == Status.TRIPPED)
            return CFLang.translate(tripped ? "reactor.cooling_down" : "reactor.restarted").component();
        return status == Status.INCOMPLETE && problem != null ? problem : status.text().component();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        TokamakShape shape = getSize().shape;
        CFLang.translate("reactor.title").forGoggles(tooltip);
        CFLang.translate(getSize().getTranslationKey().substring(CreateFusion.ID.length() + 1))
                .text(" - " + (2 * shape.reach + 1) + " x " + (2 * shape.height + 1))
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        status.text().forGoggles(tooltip, 1);
        if (status == Status.INCOMPLETE) {
            if (problem != null)
                CFLang.builder().add(problem).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            missing.forEach((part, count) -> CFLang
                    .translate("part." + part.name().toLowerCase(Locale.ROOT), count, shape.count(part))
                    .style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2));
            if (!missing.isEmpty()) {
                CFLang.translate("structure.bottom", shape.height).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
                CFLang.translate(planShown ? "structure.hide_plan" : "structure.show_plan")
                        .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            }
            return true;
        }

        double pressure = plasma.pressure();
        if (status == Status.TRIPPED)
            CFLang.translate("reactor.restart").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        if (!lit) {
            gauge(tooltip, "vacuum", percent(vacuum), ChatFormatting.AQUA);
            gauge(tooltip, "charge", percent(charge), ChatFormatting.AQUA);
        }
        gauge(tooltip, "temperature", (int) plasma.temperature(), ChatFormatting.GRAY);
        gauge(tooltip, "density", percent(plasma.density()), ChatFormatting.GRAY);
        gauge(tooltip, "ash", percent(plasma.ash()), plasma.ash() > 0.12 ? ChatFormatting.GOLD : ChatFormatting.GRAY);
        gauge(tooltip, "confinement", percent(plasma.confinement()), ChatFormatting.GRAY);
        gauge(tooltip, "pressure", percent(pressure),
                pressure > 1 ? ChatFormatting.RED : pressure > 0.85 ? ChatFormatting.GOLD : ChatFormatting.GRAY);
        if (plasma.instability() > 0)
            gauge(tooltip, "instability", percent(plasma.instability()), ChatFormatting.RED);
        if (exposed)
            gauge(tooltip, "exposed", percent(erosion), ChatFormatting.GOLD);
        gauge(tooltip, "water", String.format("%,d", fluids.water), fluids.water == 0 ? ChatFormatting.RED : ChatFormatting.GRAY);
        if (overheat > 0)
            gauge(tooltip, fluids.hotWater >= fluids.capacity() ? "clogged" : "overheat", percent(overheat), ChatFormatting.RED);
        double turbines = plasma.output() * getSize().power * HOT_WATER_RATE / SteamBoilerBlockEntity.NOMINAL_RATE;
        gauge(tooltip, "hot_water", String.format("%,d", hotWater), ChatFormatting.AQUA);
        gauge(tooltip, "turbines", String.format("%.1f", turbines), ChatFormatting.AQUA);
        return true;
    }

    private static void gauge(List<Component> tooltip, String key, Object value, ChatFormatting color) {
        CFLang.translate("reactor." + key, value).style(color).forGoggles(tooltip, 1);
    }

    private static int percent(double value) {
        return (int) Math.round(value * 100);
    }

    /** Smooths out what the server sends twice a second, for the renderer and the sound. */
    private void animate() {
        double pressure = plasma.pressure();
        heat.updateChaseTarget((float) Mth.clamp(plasma.temperature() / PlasmaModel.PEAK_TEMPERATURE, 0, 1));
        fill.updateChaseTarget((float) Mth.clamp(plasma.density(), 0, 1));
        strain.updateChaseTarget(plasma.instability() > 0 ? 1 : (float) Mth.clamp((pressure - 0.85) / 0.3, 0, 0.5));
        heat.tickChaser();
        fill.tickChaser();
        strain.tickChaser();
        if (hasVisiblePlasma() && --ticksToHum <= 0) {
            ticksToHum = 20;
            CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> PlasmaHum.ensurePlaying(this));
        }
        if (planShown)
            CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> ReactorPlan.tick(this));
    }

    public boolean hasVisiblePlasma() {
        return heat.getValue() > 0.02F;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putString("Status", status.name());
        tag.putDouble("Vacuum", vacuum);
        tag.putDouble("Overheat", overheat);
        tag.putBoolean("Tripped", tripped);
        tag.putInt("HotWater", hotWater);
        tag.putInt("WaterInWalls", fluids.water);
        tag.putInt("HotWaterInWalls", fluids.hotWater);
        tag.putDouble("Ash", plasma.ash);
        tag.putBoolean("PlanShown", planShown);
        tag.putDouble("Charge", charge);
        tag.putBoolean("Lit", lit);
        tag.putBoolean("Exposed", exposed);
        tag.putDouble("Erosion", erosion);
        tag.putDouble("Temperature", plasma.temperature);
        tag.putDouble("Density", plasma.density);
        tag.putDouble("Confinement", plasma.confinement);
        tag.putDouble("Instability", plasma.instability);
        tag.putDouble("Output", plasma.output);
        if (!clientPacket)
            return;
        int[] counts = new int[Part.values().length];
        missing.forEach((part, count) -> counts[part.ordinal()] = count);
        tag.putIntArray("Missing", counts);
        if (problem != null)
            tag.putString("Problem", Component.Serializer.toJson(problem, registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        status = Status.INCOMPLETE;
        for (Status candidate : Status.values()) {
            if (candidate.name().equals(tag.getString("Status")))
                status = candidate;
        }
        vacuum = tag.getDouble("Vacuum");
        overheat = tag.getDouble("Overheat");
        tripped = tag.getBoolean("Tripped");
        hotWater = tag.getInt("HotWater");
        fluids.water = tag.getInt("WaterInWalls");
        fluids.hotWater = tag.getInt("HotWaterInWalls");
        plasma.ash = tag.getDouble("Ash");
        planShown = tag.getBoolean("PlanShown");
        charge = tag.getDouble("Charge");
        lit = tag.getBoolean("Lit");
        exposed = tag.getBoolean("Exposed");
        erosion = tag.getDouble("Erosion");
        plasma.temperature = tag.getDouble("Temperature");
        plasma.density = tag.getDouble("Density");
        plasma.confinement = tag.getDouble("Confinement");
        plasma.instability = tag.getDouble("Instability");
        plasma.output = tag.getDouble("Output");
        if (!clientPacket)
            return;
        missing = new EnumMap<>(Part.class);
        int[] counts = tag.getIntArray("Missing");
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0)
                missing.put(Part.values()[i], counts[i]);
        }
        problem = tag.contains("Problem") ? Component.Serializer.fromJson(tag.getString("Problem"), registries) : null;
    }
}
