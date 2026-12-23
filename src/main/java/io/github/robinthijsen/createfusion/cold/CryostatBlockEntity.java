package io.github.robinthijsen.createfusion.cold;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.tank.CollectingTankBlockEntity;
import io.github.robinthijsen.createfusion.tank.SharedTank;
import io.github.robinthijsen.createfusion.tank.SharedTankBlockEntity;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Insulated tank that keeps helium liquid, under the liquefiers that fill it. */
public class CryostatBlockEntity extends CollectingTankBlockEntity {
    private static final int STEPS = 64;

    private float fill;
    /** Whether the level can move from what is shown, rather than start there. */
    private boolean known;
    private final LerpedFloat shownFill = LerpedFloat.linear();

    public CryostatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, "cryostat");
    }

    @Override
    protected FluidStack outputFluid(int amount) {
        return CFFluids.stack(CFFluids.LIQUID_HELIUM, amount);
    }

    /** On top of each other too: they have a single window. */
    @Override
    protected Iterable<Direction> sharedSides() {
        return List.of(Direction.values());
    }

    @Override
    protected void tickShared(SharedTank tank) {
        super.tickShared(tank);
        if (level.getGameTime() % 5 == 0) {
            placeHatch(tank);
            showLevel(tank);
        }
    }

    /** On the highest blocks, as close to the middle as possible, where nothing is on top. */
    private void placeHatch(SharedTank tank) {
        List<BlockPos> free = tank.members.stream().map(SharedTankBlockEntity::getBlockPos)
                .filter(pos -> level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()).toList();
        int top = free.stream().mapToInt(BlockPos::getY).max().orElse(0);
        List<BlockPos> layer = tank.members.stream().map(SharedTankBlockEntity::getBlockPos).filter(pos -> pos.getY() == top).toList();
        double x = layer.stream().mapToInt(BlockPos::getX).average().orElse(0);
        double z = layer.stream().mapToInt(BlockPos::getZ).average().orElse(0);
        BlockPos hatch = free.stream().filter(pos -> pos.getY() == top)
                .min(Comparator.<BlockPos>comparingDouble(pos -> Math.pow(pos.getX() - x, 2) + Math.pow(pos.getZ() - z, 2))
                        .thenComparing(Comparator.naturalOrder()))
                .orElse(null);
        for (SharedTankBlockEntity member : tank.members) {
            BlockPos pos = member.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CryostatBlock && state.getValue(CryostatBlock.HATCH) != pos.equals(hatch))
                level.setBlock(pos, state.cycle(CryostatBlock.HATCH), Block.UPDATE_CLIENTS);
        }
    }

    /** The helium is at the bottom, whichever blocks it is stored in. */
    private static void showLevel(SharedTank tank) {
        TreeMap<Integer, List<CryostatBlockEntity>> layers = new TreeMap<>();
        for (SharedTankBlockEntity member : tank.members)
            layers.computeIfAbsent(member.getBlockPos().getY(), y -> new ArrayList<>()).add((CryostatBlockEntity) member);
        int left = tank.output();
        for (List<CryostatBlockEntity> layer : layers.values()) {
            int capacity = layer.size() * CAPACITY;
            int amount = Math.min(left, capacity);
            left -= amount;
            // Steps, not to send it all the time
            float fill = amount == 0 ? 0 : Math.max(1, STEPS * amount / capacity) / (float) STEPS;
            for (CryostatBlockEntity member : layer) {
                if (member.fill != fill) {
                    member.fill = fill;
                    member.sendData();
                }
            }
        }
    }

    /** How full this block looks, from 0 to 1. Only on the client. */
    public float getFill(float partialTicks) {
        return shownFill.getValue(partialTicks);
    }

    public float getFill() {
        return fill;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            known = true;
            shownFill.tickChaser();
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket)
            tag.putFloat("Fill", fill);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket)
            return;
        fill = tag.getFloat("Fill");
        if (!known)
            shownFill.startWithValue(fill);
        known = true;
        shownFill.chase(fill, 0.1, LerpedFloat.Chaser.EXP);
    }

    @Override
    protected boolean hasMachine() {
        return level.getBlockEntity(worldPosition.above()) instanceof HeliumLiquefierBlockEntity;
    }
}
