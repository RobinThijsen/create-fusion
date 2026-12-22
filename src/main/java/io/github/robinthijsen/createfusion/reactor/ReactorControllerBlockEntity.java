package io.github.robinthijsen.createfusion.reactor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Checks the structure and runs the plasma. The other parts only do what it tells them. */
public class ReactorControllerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** Speed, in RPM, at which coils, heaters and injectors give their maximum. */
    static final float FULL_SPEED = 256;

    private static final double TICK = 1 / 20.0;
    private static final int SCAN_INTERVAL = 20;
    private static final int SYNC_INTERVAL = 10;

    public enum Status {
        INCOMPLETE(ChatFormatting.RED),
        UNLOADED(ChatFormatting.GRAY),
        IDLE(ChatFormatting.GRAY),
        HEATING(ChatFormatting.GOLD),
        BURNING(ChatFormatting.GREEN),
        UNSTABLE(ChatFormatting.RED),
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
    private Status status = Status.INCOMPLETE;
    private @Nullable Component problem;
    private int suppliedPower;
    /** Whether the plasma is wearing out the walls, for lack of lining. */
    private boolean exposed;
    /** Wear of the walls, 0 to 1. At 1, one of them is ruined. */
    private double erosion;
    private int pressureSignal;

    private @Nullable TokamakStructure.Scan structure;
    private int ticksToScan;
    private int ticksToSync;

    public ReactorControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            spawnPlasmaParticles();
            return;
        }

        Status previous = status;
        status = run();
        updateSignal();
        if (--ticksToSync <= 0 && status != Status.IDLE && status != Status.INCOMPLETE || status != previous) {
            ticksToSync = SYNC_INTERVAL;
            notifyUpdate();
        }
    }

    private Status run() {
        BlockPos center = center();
        // Freeze rather than lose the plasma because of a chunk border
        if (!TokamakStructure.isLoaded(level, center))
            return Status.UNLOADED;

        if (structure == null || --ticksToScan <= 0)
            scan(center);
        if (!structure.isComplete()) {
            plasma.reset();
            suppliedPower = 0;
            exposed = false;
            return Status.INCOMPLETE;
        }

        boolean shutdown = level.hasNeighborSignal(worldPosition);
        double coils = drive(structure.coils()) / TokamakStructure.REQUIRED_COILS;
        double heating = shutdown ? 0 : drive(structure.heaters());
        double injected = 0;
        if (!shutdown && plasma.density() < PlasmaModel.MAX_DENSITY) {
            for (BlockPos pos : structure.injectors()) {
                if (level.getBlockEntity(pos) instanceof FuelInjectorBlockEntity injector)
                    injected += injector.inject(TICK);
            }
        }

        boolean collapsed = plasma.step(TICK, heating, coils, injected, shutdown);
        setChanged();

        double power = plasma.output() * CFConfig.NOMINAL_POWER.get();
        suppliedPower = (int) power;
        for (BlockPos pos : structure.turbines()) {
            if (level.getBlockEntity(pos) instanceof FusionTurbineBlockEntity turbine)
                turbine.supply(power / structure.turbines().size());
        }

        for (BlockPos pos : structure.blankets()) {
            if (level.getBlockEntity(pos) instanceof BreedingBlanketBlockEntity blanket)
                blanket.irradiate(plasma.fusionPower(), TICK);
        }

        if (collapsed)
            disrupt(center);
        else
            wearOut();

        if (plasma.pressure() > 1)
            return Status.UNSTABLE;
        if (shutdown)
            return Status.SHUTDOWN;
        if (plasma.fusionPower() > 0.05)
            return Status.BURNING;
        return plasma.temperature() > 1 ? Status.HEATING : Status.IDLE;
    }

    private void scan(BlockPos center) {
        ticksToScan = SCAN_INTERVAL;
        structure = TokamakStructure.scan(level, center, worldPosition);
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
        double wear = plasma.fusionPower() * TICK / CFConfig.LINING_LIFETIME.get();
        // Too cold to matter: do not take a new plate for it
        if (plasma.fusionPower() < 0.01) {
            exposed = false;
            return;
        }
        for (BlockPos pos : structure.divertors()) {
            if (level.getBlockEntity(pos) instanceof DivertorBlockEntity divertor && divertor.absorb(wear)) {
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
                12, 2, 0.5, 2, 0);

        List<BlockPos> casing = new ArrayList<>(structure.casing());
        Util.shuffle(casing, level.random);
        casing.stream()
                .limit(CFConfig.DISRUPTION_DAMAGE.get())
                .forEach(pos -> level.destroyBlock(pos, false));
        ticksToScan = 0;
    }

    private void updateSignal() {
        int signal = status == Status.INCOMPLETE ? 0 : Mth.clamp((int) (plasma.pressure() * 15), 0, 15);
        if (signal != pressureSignal) {
            pressureSignal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private BlockPos center() {
        return TokamakStructure.center(worldPosition, getBlockState().getValue(ReactorControllerBlock.FACING));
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
        return status == Status.INCOMPLETE && problem != null ? problem : status.text().component();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate("reactor.title").forGoggles(tooltip);
        status.text().forGoggles(tooltip, 1);
        if (status == Status.INCOMPLETE) {
            if (problem != null)
                CFLang.builder().add(problem).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            return true;
        }

        double pressure = plasma.pressure();
        gauge(tooltip, "temperature", (int) plasma.temperature(), ChatFormatting.GRAY);
        gauge(tooltip, "density", percent(plasma.density()), ChatFormatting.GRAY);
        gauge(tooltip, "confinement", percent(plasma.confinement()), ChatFormatting.GRAY);
        gauge(tooltip, "pressure", percent(pressure),
                pressure > 1 ? ChatFormatting.RED : pressure > 0.85 ? ChatFormatting.GOLD : ChatFormatting.GRAY);
        if (plasma.instability() > 0)
            gauge(tooltip, "instability", percent(plasma.instability()), ChatFormatting.RED);
        if (exposed)
            gauge(tooltip, "exposed", percent(erosion), ChatFormatting.GOLD);
        gauge(tooltip, "power", String.format("%,d", suppliedPower), ChatFormatting.AQUA);
        return true;
    }

    private static void gauge(List<Component> tooltip, String key, Object value, ChatFormatting color) {
        CFLang.translate("reactor." + key, value).style(color).forGoggles(tooltip, 1);
    }

    private static int percent(double value) {
        return (int) Math.round(value * 100);
    }

    /** Placeholder for the real rendering of the plasma (0.5): glowing dust going round the chamber. */
    private void spawnPlasmaParticles() {
        float heat = (float) Mth.clamp(plasma.temperature() / PlasmaModel.PEAK_TEMPERATURE, 0, 1);
        if (heat < 0.05F || plasma.density() < 0.05)
            return;
        RandomSource random = level.random;
        BlockPos center = center();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(0.6F + 0.4F * heat, 0.3F + 0.4F * heat, 1), 1.5F);
        for (int i = 0; i < 1 + (int) (heat * 5); i++) {
            // Walk along the square ring: one side, then the next
            double along = random.nextDouble() * 4 - 2;
            double x = random.nextBoolean() ? 2 : -2;
            double z = along;
            if (random.nextBoolean()) {
                z = x;
                x = along;
            }
            level.addParticle(dust, center.getX() + 0.5 + x + random.nextGaussian() * 0.1,
                    center.getY() + 0.5 + random.nextGaussian() * 0.1,
                    center.getZ() + 0.5 + z + random.nextGaussian() * 0.1, 0, 0, 0);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putString("Status", status.name());
        tag.putInt("SuppliedPower", suppliedPower);
        tag.putBoolean("Exposed", exposed);
        tag.putDouble("Erosion", erosion);
        tag.putDouble("Temperature", plasma.temperature);
        tag.putDouble("Density", plasma.density);
        tag.putDouble("Confinement", plasma.confinement);
        tag.putDouble("Instability", plasma.instability);
        tag.putDouble("Output", plasma.output);
        if (clientPacket && problem != null)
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
        suppliedPower = tag.getInt("SuppliedPower");
        exposed = tag.getBoolean("Exposed");
        erosion = tag.getDouble("Erosion");
        plasma.temperature = tag.getDouble("Temperature");
        plasma.density = tag.getDouble("Density");
        plasma.confinement = tag.getDouble("Confinement");
        plasma.instability = tag.getDouble("Instability");
        plasma.output = tag.getDouble("Output");
        if (clientPacket)
            problem = tag.contains("Problem") ? Component.Serializer.fromJson(tag.getString("Problem"), registries) : null;
    }
}
