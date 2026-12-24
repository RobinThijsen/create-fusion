package io.github.robinthijsen.createfusion.material;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingInventory;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;

import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Pulls copper sheets through a die to make wire. The faster it spins, the faster it works. Belts bring the sheets on one
 * side and take the wire on the other one, as on a mechanical saw. Anything else just goes over it.
 */
public class WireDrawerBlockEntity extends KineticBlockEntity {
    public static final int WIRES_PER_SHEET = 8;
    /** With the way out, 2 seconds per sheet at 64 RPM. */
    private static final float DRAWING = 86;
    private static final float PASSING = 10;
    private static final float LEAVING = 20;

    /** What comes in goes in the first slot, what leaves is in the other ones. */
    public final ProcessingInventory inventory = new ProcessingInventory(this::start) {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = getStackInSlot(slot);
            if (slot == 0 || stack.isEmpty() || amount <= 0)
                return ItemStack.EMPTY;
            ItemStack taken = stack.copyWithCount(Math.min(amount, stack.getCount()));
            if (!simulate) {
                setStackInSlot(slot, stack.copyWithCount(stack.getCount() - taken.getCount()));
                notifyUpdate();
            }
            return taken;
        }
    }.withSlotLimit(true);

    public WireDrawerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inventory.remainingTime = -1;
    }

    public static boolean canDraw(ItemStack stack) {
        return stack.is(CFTags.COPPER_SHEETS);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new DirectBeltInputBehaviour(this).allowingBeltFunnels());
    }

    /** Where the items go: the same way as on a belt that is driven by the same shaft. */
    public Direction getMovement() {
        boolean reversed = getSpeed() < 0;
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X
                ? reversed ? Direction.NORTH : Direction.SOUTH
                : reversed ? Direction.EAST : Direction.WEST;
    }

    /** Per tick. */
    private float getWorkSpeed() {
        return Mth.clamp(Math.abs(getSpeed()) / 24, 1, 128);
    }

    /** Where the items are, from 0 when they come in to 1 when they leave. The die is in the middle. */
    public float getItemPosition(float partialTicks) {
        if (inventory.recipeDuration == 0)
            return inventory.appliedRecipe ? 1 : 0;
        float remaining = inventory.remainingTime - (getSpeed() == 0 ? 0 : partialTicks * getWorkSpeed());
        float done = 1 - Mth.clamp(remaining / inventory.recipeDuration, 0, 1);
        return inventory.appliedRecipe ? 0.5F + done / 2 : done / 2;
    }

    private void start(ItemStack stack) {
        if (inventory.isEmpty() || level == null || level.isClientSide && !isVirtual())
            return;
        inventory.remainingTime = inventory.recipeDuration = canDraw(stack) ? DRAWING : PASSING;
        inventory.appliedRecipe = false;
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (getSpeed() == 0)
            return;
        if (inventory.remainingTime == -1) {
            if (!inventory.isEmpty() && !inventory.appliedRecipe)
                start(inventory.getStackInSlot(0));
            return;
        }
        inventory.remainingTime -= getWorkSpeed();
        if (level.isClientSide && inventory.remainingTime > 0 && !inventory.appliedRecipe && canDraw(inventory.getStackInSlot(0)))
            spawnParticles();
        boolean server = !level.isClientSide || isVirtual();
        if (inventory.remainingTime < 5 && !inventory.appliedRecipe) {
            if (server)
                draw();
            return;
        }
        if (inventory.remainingTime > 0)
            return;
        inventory.remainingTime = 0;
        if (server && !inventory.isEmpty())
            export();
    }

    private void draw() {
        ItemStack sheets = inventory.getStackInSlot(0);
        if (canDraw(sheets)) {
            List<ItemStack> wires = new ArrayList<>();
            ItemHelper.addToList(CFItems.COPPER_WIRE.asStack(sheets.getCount() * WIRES_PER_SHEET), wires);
            inventory.clear();
            for (int i = 0; i < wires.size() && i + 1 < inventory.getSlots(); i++)
                inventory.setStackInSlot(i + 1, wires.get(i));
            level.playSound(null, worldPosition, SoundEvents.COPPER_GRATE_STEP, SoundSource.BLOCKS, 0.4F, 1.5F);
        }
        inventory.appliedRecipe = true;
        inventory.remainingTime = inventory.recipeDuration = LEAVING;
        sendData();
    }

    /** To a funnel, a belt or anything that takes items the same way. On the ground if there is nothing. */
    private void export() {
        Direction side = getMovement();
        DirectBeltInputBehaviour own = getBehaviour(DirectBeltInputBehaviour.TYPE);
        DirectBeltInputBehaviour next = BlockEntityBehaviour.get(level, worldPosition.relative(side), DirectBeltInputBehaviour.TYPE);
        if (next != null && !next.canInsertFromSide(side))
            return;
        boolean changed = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty())
                continue;
            ItemStack rest = own.tryExportingToBeltFunnel(stack, side.getOpposite(), false);
            if (rest == null) {
                if (next != null) {
                    rest = next.handleInsertion(stack, side, false);
                } else {
                    drop(stack, side);
                    rest = ItemStack.EMPTY;
                }
            }
            if (!ItemStack.matches(rest, stack)) {
                inventory.setStackInSlot(slot, rest);
                changed = true;
            }
        }
        if (!changed)
            return;
        if (inventory.isEmpty())
            reset();
        notifyUpdate();
    }

    private void drop(ItemStack stack, Direction side) {
        Vec3 motion = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 pos = Vec3.atCenterOf(worldPosition).add(motion.scale(0.5)).add(0, 0.5, 0);
        ItemEntity entity = new ItemEntity(level, pos.x, pos.y, pos.z, stack);
        entity.setDeltaMovement(motion.scale(0.0625).add(0, 0.125, 0));
        level.addFreshEntity(entity);
    }

    private void reset() {
        inventory.clear();
        inventory.remainingTime = -1;
    }

    private void spawnParticles() {
        if (level.random.nextInt(3) != 0)
            return;
        Vec3 pos = Vec3.atCenterOf(worldPosition).add(0, 0.4, 0);
        Vec3 back = Vec3.atLowerCornerOf(getMovement().getOpposite().getNormal()).scale(0.08);
        level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, inventory.getStackInSlot(0)), pos.x + back.x, pos.y, pos.z + back.z,
                back.x, level.random.nextFloat() * 0.1, back.z);
    }

    void catchItem(ItemEntity entity) {
        if (getSpeed() == 0 || !entity.isAlive() || !inventory.isEmpty())
            return;
        ItemStack rest = inventory.insertItem(0, entity.getItem().copy(), false);
        if (rest.isEmpty())
            entity.discard();
        else
            entity.setItem(rest);
    }

    InteractionResult takeAll(Player player) {
        if (inventory.isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            for (int slot = 0; slot < inventory.getSlots(); slot++)
                ItemHandlerHelper.giveItemToPlayer(player, inventory.getStackInSlot(slot));
            reset();
            notifyUpdate();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, inventory);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Inventory", inventory.serializeNBT(registries));
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        } else if (tag.contains("Items")) {
            // Before 0.9.16: sheets, then wires
            ItemStackHandler old = new ItemStackHandler();
            old.deserializeNBT(registries, tag.getCompound("Items"));
            for (int slot = 0; slot < old.getSlots(); slot++)
                inventory.setStackInSlot(slot, old.getStackInSlot(slot));
        }
        super.read(tag, registries, clientPacket);
    }
}
