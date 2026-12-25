package io.github.robinthijsen.createfusion.registry;

import static com.simibubi.create.api.behaviour.display.DisplaySource.displaySource;
import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.control.ControlDeskBlock;
import io.github.robinthijsen.createfusion.control.ControlDeskItem;
import io.github.robinthijsen.createfusion.client.CryostatModel;
import io.github.robinthijsen.createfusion.client.HeatExchangerModel;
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
import io.github.robinthijsen.createfusion.steam.HeatExchangerBlock;
import io.github.robinthijsen.createfusion.steam.HeatExchangerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.KineticPortBlock;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlock;
import io.github.robinthijsen.createfusion.reactor.TungstenCasingBlock;
import io.github.robinthijsen.createfusion.reactor.SuperconductingCoilBlock;
import io.github.robinthijsen.createfusion.waste.CoolingCaskBlock;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;

public class CFBlocks {
    public static final BlockEntry<ReactorControllerBlock> REACTOR_CONTROLLER =
            modeledPart("reactor_controller", MapColor.COLOR_CYAN, ReactorControllerBlock::new, "item")
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), model(p, "reactor_controller")))
                    .transform(displaySource(CFDisplaySources.REACTOR_SUMMARY))
                    .transform(displaySource(CFDisplaySources.REACTOR_TEMPERATURE))
                    .transform(displaySource(CFDisplaySources.REACTOR_PRESSURE))
                    .transform(displaySource(CFDisplaySources.REACTOR_POWER))
                    .register();

    /** Shows and runs a reactor from another room. */
    public static final BlockEntry<ControlDeskBlock> CONTROL_DESK =
            heavyMetal("control_desk", MapColor.COLOR_CYAN, ControlDeskBlock::new)
                    .properties(BlockBehaviour.Properties::noOcclusion)
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), model(p, "control_desk")))
                    // Used on a controller, then placed
                    .item(ControlDeskItem::new)
                    .model((c, p) -> p.withExistingParent("control_desk", CreateFusion.id("block/control_desk/item")))
                    .build()
                    .transform(displaySource(CFDisplaySources.REACTOR_SUMMARY))
                    .transform(displaySource(CFDisplaySources.REACTOR_TEMPERATURE))
                    .transform(displaySource(CFDisplaySources.REACTOR_PRESSURE))
                    .transform(displaySource(CFDisplaySources.REACTOR_POWER))
                    .register();

    public static final BlockEntry<TungstenCasingBlock> TUNGSTEN_CASING =
            reactorPart("tungsten_casing", MapColor.METAL, TungstenCasingBlock::new)
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> variant(
                            state.getValue(TungstenCasingBlock.WINDOW) ? model(p, "tungsten_casing", "window") : p.cubeAll(c.get()))))
                    .tag(CFTags.REACTOR_CASING)
                    .onRegister(CreateRegistrate.connectedTextures(CFConnectedTextures::casing))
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

    /** Between the reactor and the boilers. */
    public static final BlockEntry<HeatExchangerBlock> HEAT_EXCHANGER =
            modeledPart("heat_exchanger", MapColor.COLOR_ORANGE, HeatExchangerBlock::new, "block")
                    .blockstate((c, p) -> p.simpleBlock(c.get(), p.models().getExistingFile(p.modLoc("block/heat_exchanger/plates"))))
                    .onRegister(CreateRegistrate.blockModel(() -> HeatExchangerModel::new))
                    .onRegister(b -> BoilerHeater.REGISTRY.register(b, HeatExchangerBlockEntity::getHeat))
                    .register();
    public static final BlockEntry<FusionTurbineBlock> FUSION_TURBINE =
            modeledPart("fusion_turbine", MapColor.METAL, FusionTurbineBlock::new, "item")
                    .blockstate(CFBlocks::turbine)
                    .register();

    /** Gives the breeding blanket its lithium, and takes the tritium out. */
    public static final BlockEntry<BlanketPortBlock> BLANKET_PORT =
            heavyMetal("blanket_port", MapColor.COLOR_GREEN, BlanketPortBlock::new)
                    .simpleItem()
                    .register();

    /** Repairs the divertors made of alloy, and lets the helium out. Its gauge shows how worn they are. */
    public static final BlockEntry<DivertorPortBlock> DIVERTOR_PORT =
            modeledPart("divertor_port", MapColor.METAL, DivertorPortBlock::new, "block")
                    .onRegister(CreateRegistrate.connectedTextures(CFConnectedTextures::casing))
                    .register();

    public static final BlockEntry<BreedingBlanketBlock> BREEDING_BLANKET =
            reactorPart("breeding_blanket", MapColor.COLOR_GREEN, BreedingBlanketBlock::new)
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> variant(
                            state.getValue(BreedingBlanketBlock.OPEN) ? model(p, "breeding_blanket", "open") : p.cubeAll(c.get()))))
                    .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.cube("breeding_blanket")))
                    .register();

    /** Made of pure tungsten: never wears out. */
    public static final BlockEntry<Block> DIVERTOR = divertor("divertor");
    public static final BlockEntry<Block> ALLOY_DIVERTOR = divertor("alloy_divertor");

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
                    .blockstate((c, p) -> acrossShaft(c.get(), p))
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 128))
                    .register();
    public static final BlockEntry<CryostatBlock> CRYOSTAT =
            heavyMetal("cryostat", MapColor.METAL, CryostatBlock::new)
                    // The other side can be seen through the glass
                    .properties(BlockBehaviour.Properties::noOcclusion)
                    .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state -> {
                        boolean hatch = state.getValue(CryostatBlock.HATCH);
                        return ConfiguredModel.builder().modelFile(p.models()
                                .withExistingParent(hatch ? "cryostat" : "cryostat_lid", CreateFusion.id("block/cryostat/shell"))
                                .texture("particle", p.modLoc("block/cryostat_item"))
                                .texture("side", p.modLoc("block/cryostat"))
                                .texture("glass", p.modLoc("block/cryostat_glass"))
                                .texture("bottom", p.modLoc("block/tungsten_casing"))
                                .texture("top", p.modLoc(hatch ? "block/cryostat_top" : "block/cryostat_lid"))).build();
                    }))
                    .onRegister(CreateRegistrate.blockModel(() -> CryostatModel::new))
                    .item()
                    .model((c, p) -> p.withExistingParent("cryostat", CreateFusion.id("block/cryostat/item"))
                            .texture("side", p.modLoc("block/cryostat_item"))
                            .texture("bottom", p.modLoc("block/tungsten_casing"))
                            .texture("top", p.modLoc("block/cryostat_top")))
                    .build()
                    .register();

    /** What is left of a wall that took the neutrons itself. Not a casing any more: it has to be replaced. */
    public static final BlockEntry<Block> ACTIVATED_TUNGSTEN_CASING =
            reactorPart("activated_tungsten_casing", MapColor.COLOR_YELLOW, Block::new)
                    .properties(p -> p.lightLevel(state -> 5))
                    .register();

    public static final BlockEntry<CoolingCaskBlock> COOLING_CASK =
            heavyMetal("cooling_cask", MapColor.COLOR_BLUE, CoolingCaskBlock::new)
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), p.models().cube("cooling_cask", cask(p, "bottom"), cask(p, "top"),
                            cask(p, "front"), cask(p, "back"), cask(p, "slots"), cask(p, "coil")).texture("particle", cask(p, "bottom"))))
                    .simpleItem()
                    .register();

    public static final BlockEntry<ElectrolyzerBlock> ELECTROLYZER =
            heavyMetal("electrolyzer", MapColor.COLOR_BLUE, ElectrolyzerBlock::new)
                    .properties(BlockBehaviour.Properties::noOcclusion)
                    .blockstate((c, p) -> acrossShaft(c.get(), p))
                    // One block above the basin that it is used on
                    .item(AssemblyOperatorBlockItem::new)
                    .model((c, p) -> p.withExistingParent("electrolyzer", CreateFusion.id("block/electrolyzer/item")))
                    .build()
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 16))
                    .register();

    public static final BlockEntry<WireDrawerBlock> WIRE_DRAWER =
            modeledPart("wire_drawer", MapColor.COLOR_ORANGE, WireDrawerBlock::new, "item")
                    .blockstate((c, p) -> acrossShaft(c.get(), p))
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 4))
                    .register();

    /** In the Nether. Takes a netherite pickaxe, and cannot be smelted in a furnace. */
    public static final BlockEntry<Block> TUNGSTEN_ORE = REGISTRATE.block("tungsten_ore", Block::new)
            .properties(p -> p.mapColor(MapColor.NETHER).strength(4.0F, 6.0F).sound(SoundType.NETHER_ORE)
                    .requiresCorrectToolForDrops())
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.NEEDS_NETHERITE_TOOL)
            .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, CFItems.RAW_TUNGSTEN.get())))
            .simpleItem()
            .register();

    /** Nine ingots, to store them or to build with. */
    public static final BlockEntry<Block> TUNGSTEN_BLOCK =
            reactorPart("tungsten_block", MapColor.COLOR_GRAY, Block::new)
                    .lang("Block of Tungsten")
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

    private static BlockEntry<Block> divertor(String name) {
        return reactorPart(name, MapColor.METAL, Block::new)
                .onRegister(CreateRegistrate.connectedTextures(() -> CFConnectedTextures.cube(name)))
                .register();
    }

    /** The propeller is not part of it. What is, is the edge of the hole in the roof of the tank below. */
    private static void turbine(DataGenContext<Block, FusionTurbineBlock> context, RegistrateBlockstateProvider provider) {
        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(context.get())
                .part().modelFile(model(provider, "fusion_turbine", "block")).addModel().end();
        FusionTurbineBlock.WALLS.forEach((side, wall) -> builder.part()
                .modelFile(model(provider, "fusion_turbine", "edge_" + side.getName())).addModel()
                .condition(wall, true).condition(FusionTurbineBlock.OPEN, true).end());
    }

    /** Machine with a shaft coming out of its front, which faces up in the models. */
    /** Machine of the wall: a casing, but for its front. One model per side rather than a rotated one, as for magnets. */
    private static <T extends DirectionalKineticBlock> BlockBuilder<T, ?> port(String name, MapColor color,
                                                                              NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return modeledPart(name, color, factory, "item")
                .blockstate((c, p) -> p.getVariantBuilder(c.get()).forAllStates(state ->
                        variant(model(p, name, state.getValue(DirectionalKineticBlock.FACING).getName()))))
                .onRegister(CreateRegistrate.connectedTextures(CFConnectedTextures::casing));
    }

    private static ResourceLocation cask(RegistrateBlockstateProvider provider, String side) {
        return provider.modLoc("block/cask_" + side);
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

    /** The shaft is along z in the model. */
    private static void acrossShaft(HorizontalAxisKineticBlock block, RegistrateBlockstateProvider provider) {
        provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model(provider, BuiltInRegistries.BLOCK.getKey(block).getPath()))
                .rotationY(state.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS) == Direction.Axis.X ? 90 : 0)
                .build());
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
