package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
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
import net.neoforged.neoforge.client.model.generators.ModelFile;

public class CFBlocks {
    public static final BlockEntry<ReactorControllerBlock> REACTOR_CONTROLLER =
            modeledPart("reactor_controller", MapColor.COLOR_CYAN, ReactorControllerBlock::new, "item")
                    .blockstate((c, p) -> p.horizontalBlock(c.get(), model(p, "reactor_controller")))
                    .register();

    public static final BlockEntry<Block> REACTOR_WALL =
            reactorPart("reactor_wall", MapColor.METAL, Block::new)
                    .tag(CFTags.REACTOR_CASING)
                    .register();

    public static final BlockEntry<KineticPortBlock> MAGNETIC_COIL =
            port("magnetic_coil", MapColor.COLOR_ORANGE, KineticPortBlock::new)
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
            port("fusion_turbine", MapColor.COLOR_LIGHT_BLUE, FusionTurbineBlock::new)
                    .register();

    public static final BlockEntry<BreedingBlanketBlock> BREEDING_BLANKET =
            modeledPart("breeding_blanket", MapColor.COLOR_GREEN, BreedingBlanketBlock::new, "block")
                    .register();

    public static final BlockEntry<DivertorBlock> DIVERTOR =
            modeledPart("divertor", MapColor.COLOR_GRAY, DivertorBlock::new, "block")
                    .register();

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
        return reactorPart(name, color, factory)
                // Not a full cube: what is behind has to be drawn, and light has to get in
                .properties(BlockBehaviour.Properties::noOcclusion)
                .blockstate((c, p) -> p.simpleBlock(c.get(), model(p, name)))
                .item()
                .model((c, p) -> p.withExistingParent(name, CreateFusion.id("block/" + name + "/" + itemModel)))
                .build();
    }

    private static ModelFile model(RegistrateBlockstateProvider provider, String name) {
        return provider.models().getExistingFile(CreateFusion.id("block/" + name + "/block"));
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
