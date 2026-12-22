package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.client.CFConnectedTextures;
import io.github.robinthijsen.createfusion.cold.CryostatBlock;
import io.github.robinthijsen.createfusion.cold.HeliumLiquefierBlock;
import io.github.robinthijsen.createfusion.fuel.ElectrolyzerBlock;
import io.github.robinthijsen.createfusion.material.WireDrawerBlock;
import io.github.robinthijsen.createfusion.reactor.BlanketPortBlock;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlock;
import io.github.robinthijsen.createfusion.reactor.DivertorPortBlock;
import io.github.robinthijsen.createfusion.reactor.FuelInjectorBlock;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import io.github.robinthijsen.createfusion.steam.SteamBoilerBlock;
import io.github.robinthijsen.createfusion.steam.SteamCollectorBlock;
import io.github.robinthijsen.createfusion.reactor.KineticPortBlock;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlock;
import io.github.robinthijsen.createfusion.reactor.ReactorWallBlock;
import io.github.robinthijsen.createfusion.reactor.SuperconductingCoilBlock;
import io.github.robinthijsen.createfusion.waste.CoolingCaskBlock;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

public class CFBlocks {
    public static final BlockEntry<ReactorControllerBlock> REACTOR_CONTROLLER =
            modeledPart("reactor_controller", MapColor.COLOR_CYAN, ReactorControllerBlock::new, "item")
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), model(p, "reactor_controller")))
                    .register();

    public static final BlockEntry<ReactorWallBlock> REACTOR_WALL =
            reactorPart("reactor_wall", MapColor.METAL, ReactorWallBlock::new)
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> variant(
                            state.getValue(ReactorWallBlock.WINDOW) ? model(p, "reactor_wall", "window") : p.cubeAll(c.get()))))
                    .tag(CFTags.REACTOR_CASING)
                    .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.cube("reactor_wall")))
                    .register();

    public static final BlockEntry<KineticPortBlock> MAGNETIC_COIL =
            port("magnetic_coil", MapColor.COLOR_ORANGE, KineticPortBlock::new)
                    .lang("Coil Supply")
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 128))
                    .register();

    public static final BlockEntry<KineticPortBlock> PLASMA_HEATER =
            port("plasma_heater", MapColor.COLOR_RED, KineticPortBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 512))
                    .register();

    public static final BlockEntry<FuelInjectorBlock> FUEL_INJECTOR =
            port("fuel_injector", MapColor.COLOR_PURPLE, FuelInjectorBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 8))
                    .register();

    public static final BlockEntry<KineticPortBlock> VACUUM_PUMP =
            port("vacuum_pump", MapColor.COLOR_CYAN, KineticPortBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 64))
                    .register();
    public static final BlockEntry<SteamBoilerBlock> STEAM_BOILER =
            tank("steam_boiler", MapColor.WATER, SteamBoilerBlock::new).register();
    public static final BlockEntry<SteamCollectorBlock> STEAM_COLLECTOR =
            tank("steam_collector", MapColor.QUARTZ, SteamCollectorBlock::new).register();
    public static final BlockEntry<FusionTurbineBlock> FUSION_TURBINE =
            modeledPart("fusion_turbine", MapColor.COLOR_LIGHT_BLUE, FusionTurbineBlock::new, "item")
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> ConfiguredModel.builder()
                            .modelFile(model(p, "fusion_turbine"))
                            .rotationY(state.getValue(FusionTurbineBlock.HORIZONTAL_AXIS) == Direction.Axis.X ? 90 : 0)
                            .build()))
                    .register();

    /** Gives the breeding blanket its lithium, and takes the tritium out. */
    public static final BlockEntry<BlanketPortBlock> BLANKET_PORT =
            modeledPart("blanket_port", MapColor.COLOR_GREEN, BlanketPortBlock::new, "block")
                    .register();

    /** Changes the plates of the divertor. */
    public static final BlockEntry<DivertorPortBlock> DIVERTOR_PORT =
            modeledPart("divertor_port", MapColor.COLOR_GRAY, DivertorPortBlock::new, "block")
                    .register();

    public static final BlockEntry<BreedingBlanketBlock> BREEDING_BLANKET =
            reactorPart("breeding_blanket", MapColor.COLOR_GREEN, BreedingBlanketBlock::new)
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> variant(
                            state.getValue(BreedingBlanketBlock.OPEN) ? model(p, "breeding_blanket", "open") : p.cubeAll(c.get()))))
                    .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.cube("breeding_blanket")))
                    .register();

    public static final BlockEntry<Block> DIVERTOR =
            reactorPart("divertor", MapColor.COLOR_LIGHT_GRAY, Block::new)
                    .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.cube("divertor")))
                    .register();

    public static final BlockEntry<RotatedPillarBlock> TOROIDAL_COIL =
            magnet("toroidal_coil", MapColor.COLOR_ORANGE, RotatedPillarBlock::new);
    public static final BlockEntry<RotatedPillarBlock> POLOIDAL_COIL = 
            magnet("poloidal_coil", MapColor.COLOR_BLUE, RotatedPillarBlock::new);
    public static final BlockEntry<RotatedPillarBlock> SOLENOID = 
            magnet("solenoid", MapColor.COLOR_YELLOW, RotatedPillarBlock::new);
    public static final BlockEntry<SuperconductingCoilBlock> SUPERCONDUCTING_TOROIDAL_COIL =
            magnet("superconducting_toroidal_coil", MapColor.ICE, SuperconductingCoilBlock::new);
    public static final BlockEntry<SuperconductingCoilBlock> SUPERCONDUCTING_POLOIDAL_COIL =
            magnet("superconducting_poloidal_coil", MapColor.COLOR_PURPLE, SuperconductingCoilBlock::new);
    public static final BlockEntry<SuperconductingCoilBlock> SUPERCONDUCTING_SOLENOID =
            magnet("superconducting_solenoid", MapColor.COLOR_CYAN, SuperconductingCoilBlock::new);

    /** Liquid helium for the superconducting coils: made by the liquefier, kept by the cryostat below it. */
    public static final BlockEntry<HeliumLiquefierBlock> HELIUM_LIQUEFIER =
            modeledPart("helium_liquefier", MapColor.ICE, HeliumLiquefierBlock::new, "item")
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> ConfiguredModel.builder()
                            .modelFile(model(p, "helium_liquefier"))
                            .rotationY(state.getValue(HeliumLiquefierBlock.HORIZONTAL_AXIS) == Direction.Axis.X ? 90 : 0)
                            .build()))
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 128))
                    .register();
    public static final BlockEntry<CryostatBlock> CRYOSTAT =
            tank("cryostat", MapColor.METAL, CryostatBlock::new).register();

    /** What is left of a wall that took the neutrons itself. Not a casing any more: it has to be replaced. */
    public static final BlockEntry<Block> ACTIVATED_REACTOR_WALL =
            reactorPart("activated_reactor_wall", MapColor.COLOR_YELLOW, Block::new)
                    .properties(p -> p.lightLevel(state -> 5))
                    .register();

    public static final BlockEntry<CoolingCaskBlock> COOLING_CASK =
            modeledPart("cooling_cask", MapColor.COLOR_BLUE, CoolingCaskBlock::new, "block")
                    .register();

    public static final BlockEntry<ElectrolyzerBlock> ELECTROLYZER =
            port("electrolyzer", MapColor.COLOR_BLUE, ElectrolyzerBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 16))
                    .register();

    public static final BlockEntry<WireDrawerBlock> WIRE_DRAWER =
            port("wire_drawer", MapColor.COLOR_ORANGE, WireDrawerBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 4))
                    .register();

    /** In the Nether. Cannot be smelted in a furnace. */
    public static final BlockEntry<Block> TUNGSTEN_ORE = REGISTRATE.block("tungsten_ore", Block::new)
            .properties(p -> p.mapColor(MapColor.NETHER).strength(4.0F, 6.0F).sound(SoundType.NETHER_ORE)
                    .requiresCorrectToolForDrops())
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL)
            .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, CFItems.RAW_TUNGSTEN.get())))
            .simpleItem()
            .register();

    /** Heavy metal block, mined with an iron pickaxe, dropping itself. */
    private static <T extends Block> BlockBuilder<T, ?> reactorPart(String name, MapColor color,
                                                                  NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return heavyMetal(name, color, factory).simpleItem();
    }

    /** Without an item. A block that declares it twice does not show up in the creative tab. */
    private static <T extends Block> BlockBuilder<T, ?> heavyMetal(String name, MapColor color,
                                                                 NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return REGISTRATE.block(name, factory)
                .properties(p -> p.mapColor(color)
                        .strength(5.0F, 6.0F)
                        .sound(SoundType.NETHERITE_BLOCK)
                        .requiresCorrectToolForDrops())
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL);
    }

    /** Block whose sides connect to each other, with a grating on top and a plain bottom. */
    private static <T extends Block> BlockBuilder<T, ?> tank(String name, MapColor color,
                                                            NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return reactorPart(name, color, factory)
                .blockstate((c, p) -> p.simpleBlock(c.get(), p.models().cubeBottomTop(name, p.modLoc("block/" + name),
                        p.modLoc("block/reactor_port_side"), p.modLoc("block/" + name + "_top"))))
                .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.sides(name)));
    }

    /** Machine with a shaft coming out of its front, which faces up in the models. */
    private static <T extends DirectionalKineticBlock> BlockBuilder<T, ?> port(String name, MapColor color,
                                                                              NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return modeledPart(name, color, factory, "item")
                .blockstate((c, p) -> p.directionalBlock(c.get(), model(p, name)));
    }

    /** Part whose models are in models/block/(name): block.json, and the given one for the item. */
    private static <T extends Block> BlockBuilder<T, ?> modeledPart(String name, MapColor color,
                                                                   NonNullFunction<BlockBehaviour.Properties, T> factory,
                                                                   String itemModel) {
        return heavyMetal(name, color, factory)
                // Not a full cube: what is behind has to be drawn, and light has to get in
                .properties(BlockBehaviour.Properties::noOcclusion)
                .blockstate((c, p) -> p.simpleBlock(c.get(), model(p, name)))
                .item()
                .model((c, p) -> p.withExistingParent(name, CreateFusion.id("block/" + name + "/" + itemModel)))
                .build();
    }

    private static ModelFile model(RegistrateBlockstateProvider provider, String name) {
        return model(provider, name, "block");
    }

    private static ModelFile model(RegistrateBlockstateProvider provider, String name, String file) {
        return provider.models().getExistingFile(CreateFusion.id("block/" + name + "/" + file));
    }

    private static ConfiguredModel[] variant(ModelFile model) {
        return ConfiguredModel.builder().modelFile(model).build();
    }

    /** Piece of a magnet, turned the way its windings go. */
    private static <T extends RotatedPillarBlock> BlockEntry<T> magnet(String name, MapColor color,
                                                                       NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return reactorPart(name, color, factory)
                .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state ->
                        variant(magnetModel(p, name, state.getValue(RotatedPillarBlock.AXIS)))))
                .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.coil(name)))
                .register();
    }

    /** One model per axis rather than a rotated one: connected textures need faces that are not turned around. */
    private static ModelFile magnetModel(RegistrateBlockstateProvider provider, String name, Direction.Axis axis) {
        ResourceLocation side = provider.modLoc("block/" + name);
        ResourceLocation horizontal = side.withSuffix("_horizontal");
        ResourceLocation end = side.withSuffix("_end");
        String model = axis == Direction.Axis.Y ? name : name + "_" + axis.getName();
        return (switch (axis) {
            case X -> provider.models().cube(model, horizontal, horizontal, horizontal, horizontal, end, end);
            case Y -> provider.models().cube(model, end, end, side, side, side, side);
            case Z -> provider.models().cube(model, side, side, end, end, horizontal, horizontal);
        }).texture("particle", side);
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
