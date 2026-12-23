package io.github.robinthijsen.createfusion.cold;

import java.util.Comparator;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.tank.CollectingTankBlockEntity;
import io.github.robinthijsen.createfusion.tank.SharedTank;
import io.github.robinthijsen.createfusion.tank.SharedTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Insulated tank that keeps helium liquid, under the liquefiers that fill it. */
public class CryostatBlockEntity extends CollectingTankBlockEntity {
    public CryostatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, "cryostat");
    }

    @Override
    protected FluidStack outputFluid(int amount) {
        return CFFluids.stack(CFFluids.LIQUID_HELIUM, amount);
    }

    @Override
    protected void tickShared(SharedTank tank) {
        super.tickShared(tank);
        if (level.getGameTime() % 5 == 0)
            placeHatch(tank);
    }

    /** As close to the middle as possible, where nothing is on top. */
    private void placeHatch(SharedTank tank) {
        double x = tank.members.stream().mapToInt(member -> member.getBlockPos().getX()).average().orElse(0);
        double z = tank.members.stream().mapToInt(member -> member.getBlockPos().getZ()).average().orElse(0);
        BlockPos hatch = tank.members.stream().map(SharedTankBlockEntity::getBlockPos)
                .filter(pos -> level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty())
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

    @Override
    protected boolean hasMachine() {
        return level.getBlockEntity(worldPosition.above()) instanceof HeliumLiquefierBlockEntity;
    }
}
