package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.fuel.ElectrolyzerBlock;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlock;
import io.github.robinthijsen.createfusion.reactor.DivertorBlock;
import io.github.robinthijsen.createfusion.reactor.FuelInjectorBlock;
import io.github.robinthijsen.createfusion.reactor.FusionTurbineBlock;
import io.github.robinthijsen.createfusion.reactor.KineticPortBlock;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlock;
import io.github.robinthijsen.createfusion.waste.CoolingCaskBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class CFBlocks {
    public static final BlockEntry<ReactorControllerBlock> REACTOR_CONTROLLER =
            reactorPart("reactor_controller", MapColor.COLOR_CYAN, ReactorControllerBlock::new)
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), p.models().orientable(c.getName(),
                            CreateFusion.id("block/reactor_port_side"),
                            CreateFusion.id("block/reactor_controller"),
                            CreateFusion.id("block/reactor_port_side"))))
                    .register();

    public static final BlockEntry<Block> REACTOR_WALL =
            reactorPart("reactor_wall", MapColor.METAL, Block::new)
                    .tag(CFTags.REACTOR_CASING)
                    .register();

    public static final BlockEntry<KineticPortBlock> MAGNETIC_COIL =
            modeledPort("magnetic_coil", MapColor.COLOR_ORANGE, KineticPortBlock::new)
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

    public static final BlockEntry<FusionTurbineBlock> FUSION_TURBINE =
            modeledPort("fusion_turbine", MapColor.COLOR_LIGHT_BLUE, FusionTurbineBlock::new)
                    .register();

    public static final BlockEntry<BreedingBlanketBlock> BREEDING_BLANKET =
            reactorPart("breeding_blanket", MapColor.COLOR_GREEN, BreedingBlanketBlock::new)
                    .register();

    public static final BlockEntry<DivertorBlock> DIVERTOR =
            reactorPart("divertor", MapColor.COLOR_GRAY, DivertorBlock::new)
                    .register();

    /** What is left of a wall that took the neutrons itself. Not a casing any more: it has to be replaced. */
    public static final BlockEntry<Block> ACTIVATED_REACTOR_WALL =
            reactorPart("activated_reactor_wall", MapColor.COLOR_YELLOW, Block::new)
                    .properties(p -> p.lightLevel(state -> 5))
                    .register();

    public static final BlockEntry<CoolingCaskBlock> COOLING_CASK =
            reactorPart("cooling_cask", MapColor.COLOR_BLUE, CoolingCaskBlock::new)
                    .register();

    public static final BlockEntry<ElectrolyzerBlock> ELECTROLYZER =
            port("electrolyzer", MapColor.COLOR_BLUE, ElectrolyzerBlock::new)
                    .onRegister(b -> BlockStressValues.IMPACTS.register(b, () -> 16))
                    .register();

    /** Heavy metal block, mined with an iron pickaxe, dropping itself. */
    private static <T extends Block> BlockBuilder<T, ?> reactorPart(String name, MapColor color,
                                                                  NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return REGISTRATE.block(name, factory)
                .properties(p -> p.mapColor(color)
                        .strength(5.0F, 6.0F)
                        .sound(SoundType.NETHERITE_BLOCK)
                        .requiresCorrectToolForDrops())
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
                .simpleItem();
    }

    /** Machine with a shaft coming out of a recess in its front. */
    private static <T extends DirectionalKineticBlock> BlockBuilder<T, ?> port(String name, MapColor color,
                                                                              NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return reactorPart(name, color, factory)
                // The recess lets light in, otherwise the shaft renders black
                .properties(BlockBehaviour.Properties::noOcclusion)
                .blockstate((c, p) -> p.directionalBlock(c.get(), p.models()
                        .withExistingParent(c.getName(), CreateFusion.id("block/reactor_port"))
                        .texture("front", CreateFusion.id("block/" + c.getName()))));
    }

    /** Same, with its own models: models/block/(name)/block.json, front facing up, and item.json. */
    private static <T extends DirectionalKineticBlock> BlockBuilder<T, ?> modeledPort(String name, MapColor color,
                                                                                     NonNullFunction<BlockBehaviour.Properties, T> factory) {
        return port(name, color, factory)
                .blockstate((c, p) -> p.directionalBlock(c.get(), p.models()
                        .getExistingFile(CreateFusion.id("block/" + name + "/block"))))
                .item()
                .model((c, p) -> p.withExistingParent(name, CreateFusion.id("block/" + name + "/item")))
                .build();
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
