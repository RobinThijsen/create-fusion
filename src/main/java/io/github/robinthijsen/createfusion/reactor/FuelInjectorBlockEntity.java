package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Turns fuel capsules into plasma density, at a rate set by its speed. */
public class FuelInjectorBlockEntity extends KineticBlockEntity {
    /** Density held by one capsule. */
    private static final double CAPSULE_FUEL = 3;
    /** Density injected per second at full speed. */
    private static final double MAX_RATE = 0.1;

    final ItemStackHandler capsules = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return CFItems.FUEL_CAPSULE.isIn(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            notifyUpdate();
        }
    };

    /** What is left of the capsule being used, as density. */
    private double openedFuel;

    public FuelInjectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CFBlockEntities.FUEL_INJECTOR.get(),
                (injector, side) -> injector.capsules);
    }

    /** Uses fuel for {@code dt} seconds at the current speed and returns the density it makes. */
    double inject(double dt) {
        double wanted = MAX_RATE * Math.min(1, Math.abs(getSpeed()) / ReactorControllerBlockEntity.FULL_SPEED) * dt;
        if (wanted == 0)
            return 0;
        if (openedFuel < wanted && !capsules.extractItem(0, 1, false).isEmpty())
            openedFuel += CAPSULE_FUEL;
        double injected = Math.min(wanted, openedFuel);
        openedFuel -= injected;
        if (injected > 0)
            setChanged();
        return injected;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                capsules.getStackInSlot(0));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        CFLang.translate("injector.fuel", capsules.getStackInSlot(0).getCount())
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Capsules", capsules.serializeNBT(registries));
        tag.putDouble("OpenedFuel", openedFuel);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        capsules.deserializeNBT(registries, tag.getCompound("Capsules"));
        openedFuel = tag.getDouble("OpenedFuel");
        super.read(tag, registries, clientPacket);
    }
}
