package io.github.robinthijsen.createfusion.registry;

import io.github.robinthijsen.createfusion.cold.HeliumLiquefierBlock;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;

/** What pipes, belts and funnels can access. */
public class CFCapabilities {
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.FUEL_INJECTOR.get(),
                (be, side) -> isShaft(be.getBlockState(), side) ? null : be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.ELECTROLYZER.get(),
                (be, side) -> isShaft(be.getBlockState(), side) ? null : be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.BLANKET_PORT.get(),
                (be, side) -> be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.DIVERTOR_PORT.get(),
                (be, side) -> be.helium);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.REACTOR_WALL.get(),
                (be, side) -> be.fluids);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.SUPERCONDUCTING_COIL.get(),
                (be, side) -> be.fluids);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.CRYOSTAT.get(),
                (be, side) -> be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.HELIUM_LIQUEFIER.get(),
                (be, side) -> side != null && side.getAxis() == be.getBlockState().getValue(HeliumLiquefierBlock.HORIZONTAL_AXIS)
                        ? null : be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.STEAM_BOILER.get(),
                (be, side) -> be.tanks);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CFBlockEntities.STEAM_COLLECTOR.get(),
                (be, side) -> be.tanks);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CFBlockEntities.BLANKET_PORT.get(),
                (be, side) -> be.lithium);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CFBlockEntities.DIVERTOR_PORT.get(),
                (be, side) -> be.items);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CFBlockEntities.WIRE_DRAWER.get(),
                (be, side) -> isShaft(be.getBlockState(), side) ? null : be.items);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CFBlockEntities.COOLING_CASK.get(),
                (be, side) -> be.items);

        // NeoForge only does it for plain BucketItems
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new FluidBucketWrapper(stack),
                CFItems.HEAVY_WATER_BUCKET, CFItems.DEUTERIUM_BUCKET, CFItems.TRITIUM_BUCKET);
    }

    private static boolean isShaft(BlockState state, Direction side) {
        return state.getValue(FrontShaftBlock.FACING) == side;
    }
}
