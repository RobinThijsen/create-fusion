package io.github.robinthijsen.createfusion.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Set;

import io.github.robinthijsen.createfusion.fuel.ElectrolyzerBlockEntity;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.cold.CryostatBlock;
import io.github.robinthijsen.createfusion.cold.CryostatBlockEntity;
import io.github.robinthijsen.createfusion.cold.SuperconductingTapeItem;
import io.github.robinthijsen.createfusion.registry.CFCreativeTabs;
import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.control.ControlDeskBlockEntity;
import io.github.robinthijsen.createfusion.fuel.SealedBucketItem;
import io.github.robinthijsen.createfusion.reactor.BlanketPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.DivertorPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity.Status;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlock;
import io.github.robinthijsen.createfusion.reactor.TungstenCasingBlock;
import io.github.robinthijsen.createfusion.reactor.TokamakLayout;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import io.github.robinthijsen.createfusion.reactor.TokamakSize;
import io.github.robinthijsen.createfusion.reactor.TokamakStructure;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import io.github.robinthijsen.createfusion.waste.Radiation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(CreateFusion.ID)
@PrefixGameTestTemplate(false)
public class CFGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    /** Finds its way in the "tokamak_small" template. */
    private static class Reactor {
        final BlockPos center;
        final BlockPos controller;
        /** Any of them would do. */
        final BlockPos wall;
        final BlockPos vacuumPump;
        final BlockPos heater;
        final BlockPos injector;
        final BlockPos divertorPort;
        final List<BlockPos> coilSupplies;
        final List<BlockPos> blanketPorts;

        Reactor(GameTestHelper helper) {
            TokamakLayout layout = new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH);
            controller = findController(helper);
            center = controller.subtract(layout.controller);
            wall = center.offset(6, 3, 0);
            vacuumPump = center.offset(layout.find(CFBlocks.VACUUM_PUMP).getFirst());
            heater = center.offset(layout.find(CFBlocks.PLASMA_HEATER).getFirst());
            injector = center.offset(layout.find(CFBlocks.FUEL_INJECTOR).getFirst());
            divertorPort = center.offset(layout.find(CFBlocks.DIVERTOR_PORT).getFirst());
            coilSupplies = layout.find(CFBlocks.MAGNETIC_COIL).stream().map(center::offset).toList();
            blanketPorts = layout.find(CFBlocks.BLANKET_PORT).stream().map(center::offset).toList();
        }
    }

    private static BlockPos findController(GameTestHelper helper) {
        BlockPos[] found = {null};
        helper.forEveryBlockInStructure(pos -> {
            if (CFBlocks.REACTOR_CONTROLLER.has(helper.getBlockState(pos)))
                found[0] = pos.immutable();
        });
        return found[0];
    }

    @GameTest(template = "empty")
    public static void reactorPartsDropThemselves(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<BlockEntry<?>> parts = List.of(CFBlocks.REACTOR_CONTROLLER, CFBlocks.TUNGSTEN_CASING, CFBlocks.MAGNETIC_COIL,
                CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.FUSION_TURBINE,
                CFBlocks.BREEDING_BLANKET, CFBlocks.ELECTROLYZER, CFBlocks.DIVERTOR, CFBlocks.ACTIVATED_TUNGSTEN_CASING,
                CFBlocks.COOLING_CASK, CFBlocks.BLANKET_PORT, CFBlocks.DIVERTOR_PORT, CFBlocks.TOROIDAL_COIL,
                CFBlocks.POLOIDAL_COIL, CFBlocks.SOLENOID, CFBlocks.ALLOY_DIVERTOR, CFBlocks.VACUUM_PUMP,
                CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL, CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL, CFBlocks.SUPERCONDUCTING_SOLENOID,
                CFBlocks.HELIUM_LIQUEFIER, CFBlocks.CRYOSTAT,
                CFBlocks.HEAT_EXCHANGER);
        for (BlockEntry<?> part : parts) {
            helper.setBlock(CENTER, part.get());
            BlockState state = helper.getBlockState(CENTER);

            helper.assertTrue(pickaxe.isCorrectToolForDrops(state), part.getId() + " needs an iron pickaxe");
            helper.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state),
                    part.getId() + " should not be minable with stone");

            List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(CENTER), null, null, pickaxe);
            helper.assertTrue(drops.size() == 1 && part.isIn(drops.getFirst()), part.getId() + " should drop itself");
        }
        helper.succeed();
    }

    @GameTest(template = "tokamak_small", timeoutTicks = 200)
    public static void structureIsChecked(GameTestHelper helper) {
        BlockPos center = new Reactor(helper).center;
        BlockPos plasma = center.offset(5, 0, 0);
        BlockPos wall = center.offset(6, 3, 0);
        BlockState original = helper.getBlockState(wall);
        helper.assertTrue(CFBlocks.TUNGSTEN_CASING.has(original), "Expected a wall, not " + original);
        helper.startSequence()
                .thenExecuteAfter(5, () -> assertStatus(helper, Status.IDLE))
                .thenExecute(() -> helper.setBlock(wall, Blocks.DIRT))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.INCOMPLETE))
                .thenExecute(() -> helper.setBlock(wall, Blocks.GLASS))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.IDLE))
                .thenExecute(() -> helper.setBlock(plasma, Blocks.DIRT))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.INCOMPLETE))
                .thenExecute(() -> helper.setBlock(plasma, Blocks.AIR))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.IDLE))
                .thenSucceed();
    }

    @GameTest(template = "tokamak_compact")
    public static void compactReactorIsComplete(GameTestHelper helper) {
        helper.startSequence().thenExecuteAfter(5, () -> assertStatus(helper, Status.IDLE)).thenSucceed();
    }

    @GameTest(template = "tokamak_standard")
    public static void standardReactorIsComplete(GameTestHelper helper) {
        helper.startSequence().thenExecuteAfter(5, () -> assertStatus(helper, Status.IDLE)).thenSucceed();
    }

    @GameTest(template = "tokamak_giant")
    public static void giantReactorIsComplete(GameTestHelper helper) {
        helper.startSequence().thenExecuteAfter(5, () -> assertStatus(helper, Status.IDLE)).thenSucceed();
    }

    /** From nothing, placing what the plan shows and nothing else. */
    @GameTest(template = "tokamak_small", timeoutTicks = 200)
    public static void planLeadsToACompleteReactor(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        TokamakShape shape = TokamakSize.SMALL.shape;
        BlockPos center = helper.absolutePos(reactor.center);
        BlockPos controller = helper.absolutePos(reactor.controller);
        for (TokamakShape.Cell cell : shape.cells) {
            BlockPos pos = reactor.center.offset(cell.x(), cell.y(), cell.z());
            if (!pos.equals(reactor.controller))
                helper.setBlock(pos, Blocks.AIR);
        }
        int layers = 0;
        List<TokamakShape.Cell> layer;
        while (!(layer = TokamakStructure.nextLayer(helper.getLevel(), center, controller, shape)).isEmpty()) {
            helper.assertTrue(++layers <= 11, "The plan goes round in circles");
            for (TokamakShape.Cell cell : layer)
                helper.setBlock(reactor.center.offset(cell.x(), cell.y(), cell.z()), TokamakStructure.ideal(cell));
        }
        helper.assertTrue(layers == 11, "Built in " + layers + " layers");
        TokamakStructure.Scan scan = TokamakStructure.scan(helper.getLevel(), center, controller, TokamakSize.SMALL);
        helper.assertTrue(scan.missing().isEmpty() && !scan.isComplete(), "Only the machines should be missing");
        helper.succeed();
    }

    /** A whole right click: the controller also has something to say to an empty hand. */
    @GameTest(template = "empty")
    public static void wrenchShowsThePlan(GameTestHelper helper) {
        helper.setBlock(CENTER, CFBlocks.REACTOR_CONTROLLER.get());
        ReactorControllerBlockEntity controller = helper.getBlockEntity(CENTER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        for (boolean shown : new boolean[] {true, false}) {
            helper.useBlock(CENTER, player);
            helper.assertTrue(controller.isPlanShown() == shown, "The wrench should switch the plan");
        }
        helper.succeed();
    }

    /** The wrench opens the vessel, and the blanket behind it. */
    @GameTest(template = "empty")
    public static void wrenchOpensWindows(GameTestHelper helper) {
        BlockPos blanket = CENTER.east();
        helper.setBlock(CENTER, CFBlocks.TUNGSTEN_CASING.get());
        helper.setBlock(blanket, CFBlocks.BREEDING_BLANKET.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        for (boolean open : new boolean[] {true, false}) {
            BlockPos pos = helper.absolutePos(CENTER);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false)));
            helper.assertBlockProperty(CENTER, TungstenCasingBlock.WINDOW, open);
            helper.assertBlockProperty(blanket, BreedingBlanketBlock.OPEN, open);
        }
        helper.succeed();
    }

    /** From cold to nominal power, then on its own without the heater. */
    @GameTest(template = "tokamak_small", timeoutTicks = 4000)
    public static void reactorIgnitesAndSustainsItself(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        power(helper, reactor, 256, 256, 128);
        int[] tritium = {0};
        for (BlockPos blanket : reactor.blanketPorts) {
            IItemHandler inventory = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(blanket), Direction.DOWN);
            helper.assertTrue(inventory != null
                    && inventory.insertItem(0, CFItems.LITHIUM_DUST.asStack(64), false).isEmpty()
                    && !inventory.insertItem(0, new ItemStack(Items.DIRT), true).isEmpty(),
                    "Blanket should take lithium, and nothing else");
        }
        int[] hotWater = {0};
        cool(helper, reactor, hotWater);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> helper.setBlock(reactor.heater.relative(
                        helper.getBlockState(reactor.heater).getValue(BlockStateProperties.FACING)), Blocks.AIR))
                .thenIdle(200)
                .thenExecute(() -> {
                    tritium[0] = totalTritium(helper, reactor);
                    hotWater[0] = 0;
                })
                .thenIdle(1000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    helper.assertTrue(totalTritium(helper, reactor) >= tritium[0],
                            "Three ports should make up for the tritium burned: " + tritium[0] + " mB, then "
                                    + totalTritium(helper, reactor));
                    helper.assertTrue(helper.<BlanketPortBlockEntity>getBlockEntity(reactor.blanketPorts.getFirst())
                            .lithium.getStackInSlot(0).getCount() < 64, "Lithium should be used");

                    // Four turbines at 8 mB per tick
                    helper.assertTrue(hotWater[0] > 1000 * 27 && hotWater[0] < 1000 * 35,
                            "Heated " + hotWater[0] + " mB of water in 1000 ticks");
                    helper.assertTrue(amount(fluids(helper, reactor.divertorPort, Direction.UP), CFFluids.HELIUM.getSource()) > 50,
                            "Helium should leave through the divertor port");
                    ReactorControllerBlockEntity controller = helper.getBlockEntity(reactor.controller);
                    helper.assertTrue(controller.getPressureSignal() > 5, "Comparator should read the pressure");
                    var registries = helper.getLevel().registryAccess();
                    BlockEntity reloaded = BlockEntity.loadStatic(controller.getBlockPos(), controller.getBlockState(),
                            controller.saveWithFullMetadata(registries), registries);
                    helper.assertTrue(reloaded instanceof ReactorControllerBlockEntity copy
                            && copy.getPlasma().temperature() == controller.getPlasma().temperature(),
                            "The plasma should survive a reload");
                })
                .thenSucceed();
    }

    @GameTest(template = "tokamak_small", timeoutTicks = 4000)
    public static void tooMuchFuelBreaksTheWalls(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 256);
        cool(helper, reactor, new int[1]);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(countCasing(helper) < before, "No disruption"))
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(countCasing(helper) == before - 3, "3 blocks should be destroyed");
                    assertStatus(helper, Status.INCOMPLETE);
                })
                .thenSucceed();
    }

    @GameTest(template = "tokamak_small", timeoutTicks = 4000)
    public static void redstoneShutsDownSafely(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 128);
        int[] hotWater = {0};
        cool(helper, reactor, hotWater);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> helper.setBlock(reactor.controller.south(), Blocks.REDSTONE_BLOCK))
                // The heat already extracted keeps coming out for a while
                .thenIdle(1000)
                .thenExecute(() -> hotWater[0] = 0)
                .thenIdle(100)
                .thenExecute(() -> {
                    assertStatus(helper, Status.SHUTDOWN);
                    helper.assertTrue(hotWater[0] == 0, "No more heat should come out");
                    helper.assertTrue(countCasing(helper) == before, "Nothing should break");
                })
                .thenSucceed();
    }

    /** The alarm, then a stop without any damage. Someone has to allow the next start, which takes a full charge. */
    @GameTest(template = "tokamak_small", timeoutTicks = 6000)
    public static void withoutWaterTheReactorStops(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 128);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.OVERHEATING))
                .thenWaitUntil(() -> assertStatus(helper, Status.TRIPPED))
                .thenExecute(() -> helper.useBlock(reactor.controller, player))
                .thenExecuteAfter(2, () -> assertStatus(helper, Status.TRIPPED))
                .thenIdle(600)
                .thenExecute(() -> {
                    assertStatus(helper, Status.TRIPPED);
                    helper.assertTrue(countCasing(helper) == before, "Nothing should break");
                    helper.useBlock(reactor.controller, player);
                })
                .thenExecuteAfter(2, () -> assertStatus(helper, Status.CHARGING))
                .thenSucceed();
    }

    /** As the pump stops, the ash builds up and the plasma goes out by itself. */
    @GameTest(template = "tokamak_small", timeoutTicks = 8000)
    public static void heliumSmothersThePlasma(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 128);
        cool(helper, reactor, new int[1]);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> {
                    for (BlockPos machine : List.of(reactor.vacuumPump, reactor.heater))
                        helper.setBlock(machine.relative(helper.getBlockState(machine).getValue(BlockStateProperties.FACING)), Blocks.AIR);
                })
                .thenIdle(1000)
                .thenExecute(() -> assertStatus(helper, Status.BURNING))
                .thenWaitUntil(() -> {
                    refuel(helper, reactor);
                    ReactorControllerBlockEntity controller = helper.getBlockEntity(reactor.controller);
                    helper.assertTrue(controller.getPlasma().temperature() < 5, "Still at " + controller.getPlasma().temperature());
                })
                .thenExecute(() -> helper.assertTrue(countCasing(helper) == before, "Nothing should break"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void steamDrivesTheTurbine(GameTestHelper helper) {
        // As much as the exchangers can take
        steam(helper, 2, 60, 80, 40, 4 * 10 * 131_072);
    }

    /** Half of the water, half of the power, however hot it is. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void boilersNeedWater(GameTestHelper helper) {
        steam(helper, 2, 60, 40, 20, 4 * 5 * 131_072);
    }

    /** With less hot water, there is less power. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void lessHeatGivesLessPower(GameTestHelper helper) {
        steam(helper, 3, 36, 180, 36, 36 * 131_072);
    }

    /** Exchangers, a boiler as large as they need, turbines and a shaft in the middle. */
    private static BlockPos tower(GameTestHelper helper, int width) {
        BlockPos shaft = new BlockPos(width / 2, 11, width / 2);
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                helper.setBlock(new BlockPos(x, 1, z), CFBlocks.HEAT_EXCHANGER.get());
                for (int y = 2; y <= 9; y++)
                    helper.setBlock(new BlockPos(x, y, z), AllBlocks.FLUID_TANK.get());
                helper.setBlock(new BlockPos(x, 10, z), CFBlocks.FUSION_TURBINE.get());
            }
        }
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        return shaft;
    }

    /** The turbine gets its power, and all the water comes back. */
    private static void steam(GameTestHelper helper, int width, int hotWater, int boilerWater, int used, int expected) {
        BlockPos shaft = tower(helper, width);
        BlockPos tank = new BlockPos(0, 2, 0);
        int[] water = {0};
        boolean[] boiling = {false};
        helper.onEachTick(() -> {
            if (boiling[0])
                fluids(helper, tank, Direction.WEST).fill(new FluidStack(Fluids.WATER, boilerWater), FluidAction.EXECUTE);
            fluids(helper, new BlockPos(0, 1, 0), Direction.WEST)
                    .fill(CFFluids.stack(CFFluids.HOT_WATER, hotWater), FluidAction.EXECUTE);
            water[0] += fluids(helper, new BlockPos(1, 1, 1), Direction.EAST).drain(1000, FluidAction.EXECUTE).getAmount();
        });
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(water[0] == 0, "A boiler without water should not cool anything");
                    BoilerData boiler = helper.<FluidTankBlockEntity>getBlockEntity(tank).boiler;
                    helper.assertTrue(boiler.attachedEngines == 2 * width * width, "The tank should be a boiler");
                    helper.assertBlockProperty(tank, FluidTankBlock.SHAPE, FluidTankBlock.Shape.PLAIN);
                    boiling[0] = true;
                })
                .thenIdle(200)
                .thenExecute(() -> {
                    int power = helper.<FusionTurbineBlockEntity>getBlockEntity(new BlockPos(0, 10, 0)).getPower();
                    helper.assertTrue(Math.abs(power - expected) <= expected / 25, "The turbine gives " + power + ", not " + expected);
                    float capacity = helper.<KineticBlockEntity>getBlockEntity(shaft).getOrCreateNetwork().calculateCapacity();
                    helper.assertTrue(Math.abs(capacity - expected) <= expected / 12, "Shaft has " + capacity + " SU");
                    assertSpeed(helper, shaft, 64);
                    // Plus, if they can, what came in before there was water in the tank
                    helper.assertTrue(water[0] >= 194 * used && water[0] <= 222 * used, "Cooled " + water[0] + " mB");
                    int heat = helper.<FluidTankBlockEntity>getBlockEntity(tank).boiler.activeHeat;
                    helper.assertTrue(heat == Math.min(2 * width * width, Math.round(hotWater / 4F)), "Heat is at " + heat);
                    for (int x = 0; x < width; x++) {
                        for (int z = 0; z < width; z++)
                            helper.setBlock(new BlockPos(x, 9, z), Blocks.AIR);
                    }
                })
                .thenIdle(80)
                .thenExecute(() -> helper.assertTrue(
                        helper.<FusionTurbineBlockEntity>getBlockEntity(new BlockPos(0, 10, 0)).getPower() == 0,
                        "A turbine without boiler should stop"))
                .thenExecute(() -> helper.assertFalse(
                        helper.<FluidTankBlockEntity>getBlockEntity(tank).boiler.isActive(), "The boiler should be a tank again"))
                .thenSucceed();
    }

    /** The shaft goes in the middle, only the tanks below open, and a block that is taken away leaves smaller turbines. */
    @GameTest(template = "empty")
    public static void turbinesBecomeOne(GameTestHelper helper) {
        BlockPos corner = new BlockPos(0, 2, 0);
        BlockPos middle = new BlockPos(1, 2, 1);
        helper.setBlock(corner.below(), AllBlocks.FLUID_TANK.get());
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++)
                helper.setBlock(new BlockPos(x, 2, z), CFBlocks.FUSION_TURBINE.get());
        }
        BlockState shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    assertWidth(helper, new BlockPos(2, 2, 2), 3);
                    helper.assertBlockProperty(middle, FusionTurbineBlock.WALLS.get(Direction.NORTH), false);
                    helper.assertBlockProperty(middle.north(), FusionTurbineBlock.WALLS.get(Direction.NORTH), true);
                    helper.assertBlockProperty(middle, FusionTurbineBlock.OPEN, false);
                    helper.assertBlockProperty(corner, FusionTurbineBlock.OPEN, true);
                    // The hole in the roof has an edge there, even if the turbine goes on
                    helper.assertBlockProperty(corner, FusionTurbineBlock.WALLS.get(Direction.EAST), true);
                    helper.setBlock(corner.above(), shaft);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockProperty(corner, FusionTurbineBlock.OUTPUT, false);
                    helper.setBlock(corner.below(), Blocks.AIR);
                    helper.setBlock(middle.above(), shaft);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockProperty(middle, FusionTurbineBlock.OUTPUT, true);
                    helper.assertBlockProperty(corner, FusionTurbineBlock.OPEN, false);
                    helper.assertBlockProperty(corner, FusionTurbineBlock.OUTPUT, false);
                    helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
                })
                .thenExecuteAfter(3, () -> {
                    assertWidth(helper, corner, 2);
                    assertWidth(helper, new BlockPos(2, 2, 0), 1);
                })
                .thenSucceed();
    }

    private static void assertWidth(GameTestHelper helper, BlockPos pos, int expected) {
        int width = helper.<FusionTurbineBlockEntity>getBlockEntity(pos).getControllerBE().getWidth();
        helper.assertTrue(width == expected, "The turbine is " + width + " wide, not " + expected);
    }

    /** The steam engines of Create run on the heat of the reactor as well, without any blaze burner. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void exchangersHeatSteamEngines(GameTestHelper helper) {
        BlockPos tank = new BlockPos(1, 2, 1);
        BlockPos engine = tank.above().east();
        BlockPos shaft = engine.east(2);
        helper.setBlock(tank.below(), CFBlocks.HEAT_EXCHANGER.get());
        for (int y = 0; y < 4; y++)
            helper.setBlock(tank.above(y), AllBlocks.FLUID_TANK.get());
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        helper.setBlock(engine, AllBlocks.STEAM_ENGINE.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        helper.onEachTick(() -> {
            fluids(helper, tank, Direction.WEST).fill(new FluidStack(Fluids.WATER, 20), FluidAction.EXECUTE);
            IFluidHandler exchanger = fluids(helper, tank.below(), Direction.WEST);
            exchanger.fill(CFFluids.stack(CFFluids.HOT_WATER, 10), FluidAction.EXECUTE);
            exchanger.drain(1000, FluidAction.EXECUTE);
        });
        helper.succeedWhen(() -> assertSpeed(helper, shaft, 64));
    }

    /**
     * Another source on the same shaft starts the reactor, whichever way it turns. Once there is steam, it can go
     * without any interruption.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void turbinesTakeOverFromAnotherSource(GameTestHelper helper) {
        BlockPos shaft = tower(helper, 1);
        BlockPos clutch = shaft.above();
        helper.setBlock(clutch, AllBlocks.CLUTCH.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        motor(helper, clutch.above(), Direction.DOWN, 64);
        boolean[] steam = {false};
        float[] speed = {0};
        helper.onEachTick(() -> {
            IFluidHandler exchanger = fluids(helper, new BlockPos(0, 1, 0), Direction.WEST);
            if (steam[0])
                exchanger.fill(CFFluids.stack(CFFluids.HOT_WATER, 10), FluidAction.EXECUTE);
            exchanger.drain(1000, FluidAction.EXECUTE);
            fluids(helper, new BlockPos(0, 2, 0), Direction.WEST).fill(new FluidStack(Fluids.WATER, 20), FluidAction.EXECUTE);
            if (speed[0] != 0)
                assertSpeed(helper, shaft, speed[0]);
        });
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    speed[0] = helper.<KineticBlockEntity>getBlockEntity(shaft).getSpeed();
                    helper.assertTrue(speed[0] == -64, "The motor should turn against the turbine, not at " + speed[0]);
                    steam[0] = true;
                })
                .thenIdle(100)
                .thenExecute(() -> helper.setBlock(clutch.east(), Blocks.REDSTONE_BLOCK))
                .thenIdle(100)
                .thenExecute(() -> helper.assertTrue(helper.<KineticBlockEntity>getBlockEntity(shaft).getOrCreateNetwork()
                        .calculateCapacity() > 1_000_000, "Only the turbine should be left"))
                .thenSucceed();
    }

    private static void assertSpeed(GameTestHelper helper, BlockPos pos, float expected) {
        float speed = helper.<KineticBlockEntity>getBlockEntity(pos).getSpeed();
        helper.assertTrue(speed == expected, "Speed is " + speed + ", not " + expected);
    }

    private static List<ControlDeskBlockEntity> desks(GameTestHelper helper) {
        List<ControlDeskBlockEntity> desks = new ArrayList<>();
        helper.forEveryBlockInStructure(pos -> {
            if (CFBlocks.CONTROL_DESK.has(helper.getBlockState(pos)))
                desks.add(helper.getBlockEntity(pos.immutable()));
        });
        // From left to right, for someone who looks at the reactor
        desks.sort(Comparator.comparingInt(desk -> desk.getBlockPos().getX()));
        return desks;
    }

    /** The one of the helper turns positions around. */
    private static BlockPos relative(GameTestHelper helper, BlockPos absolute) {
        return absolute.subtract(helper.absolutePos(BlockPos.ZERO));
    }

    /** The emergency stop is on the right of the second desk of each station. */
    private static void pullLever(GameTestHelper helper, ControlDeskBlockEntity desk) {
        helper.pullLever(relative(helper, desk.getBlockPos().offset(1, 0, 1)));
    }

    /** Desks and boards tell what the reactor does, and the emergency stop holds until it is released or its desk is gone. */
    @GameTest(template = "control_room", timeoutTicks = 8000)
    public static void controlRoomRunsTheReactor(GameTestHelper helper) {
        List<ControlDeskBlockEntity> desks = desks(helper);
        ReactorControllerBlockEntity controller = helper.getBlockEntity(findController(helper));
        helper.assertTrue(desks.size() == 4, "There are " + desks.size() + " desks");
        BlockPos middle = desks.get(1).getBlockPos();
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(600)
                .thenExecute(() -> {
                    helper.assertTrue(controller.getPressureSignal() > 0, "There should be some pressure");
                    for (ControlDeskBlockEntity desk : desks) {
                        helper.assertTrue(desk.getController() == controller, "Every desk should be linked");
                        helper.assertTrue(Math.abs(desk.getPressureSignal() - controller.getPressureSignal()) <= 1,
                                "Comparators should read the same on both");
                    }
                    List<String> summary = boardLines(helper, middle);
                    helper.assertTrue(summary.getFirst().equals("Burning"), "The board says " + summary);
                    helper.assertTrue(summary.stream().noneMatch(String::isBlank), "The board should be full: " + summary);
                    List<String> gauges = boardLines(helper, desks.get(3).getBlockPos());
                    helper.assertTrue(gauges.get(0).startsWith("Pressure ") && gauges.get(0).contains("\u2588"), "The board says " + gauges);
                    helper.assertTrue(gauges.get(2).startsWith("Power ") && gauges.get(4).endsWith("C"), "The board says " + gauges);
                    pullLever(helper, desks.get(1));
                })
                .thenWaitUntil(() -> assertStatus(helper, Status.SHUTDOWN))
                .thenIdle(100)
                .thenExecute(() -> {
                    assertStatus(helper, Status.SHUTDOWN);
                    pullLever(helper, desks.get(1));
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(controller.getStatus() != Status.SHUTDOWN, "The lever is up again");
                    pullLever(helper, desks.get(1));
                })
                .thenWaitUntil(() -> assertStatus(helper, Status.SHUTDOWN))
                .thenExecute(() -> helper.setBlock(relative(helper, middle), Blocks.AIR))
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(controller.getStatus() != Status.SHUTDOWN, "The desk is gone"))
                .thenSucceed();
    }

    /** Text of the board above a desk. */
    private static List<String> boardLines(GameTestHelper helper, BlockPos desk) {
        FlapDisplayBlockEntity board = (FlapDisplayBlockEntity) helper.getLevel().getBlockEntity(desk.offset(0, 6, -1));
        return board.getController().getLines().stream().map(line -> line.getSections().stream()
                .map(section -> section.getText() == null ? "" : section.getText().getString()).collect(Collectors.joining())).toList();
    }

    /** Each station only runs the reactor in front of it. */
    @GameTest(template = "twin_control_room", timeoutTicks = 4000)
    public static void stationsKeepToTheirReactor(GameTestHelper helper) {
        List<ControlDeskBlockEntity> desks = desks(helper);
        helper.startSequence()
                .thenWaitUntil(() -> desks.forEach(desk ->
                        helper.assertTrue(desk.getController() != null && desk.getController().getStatus() == Status.HEATING
                                || desk.getController().getStatus() == Status.BURNING, "Not started yet")))
                .thenExecute(() -> {
                    helper.assertTrue(desks.get(0).getController() == desks.get(1).getController()
                            && desks.get(2).getController() == desks.get(3).getController()
                            && desks.get(1).getController() != desks.get(2).getController(), "Desks are mixed up");
                    pullLever(helper, desks.get(3));
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(desks.get(2).getController().getStatus() == Status.SHUTDOWN, "The right one should stop");
                    helper.assertTrue(desks.get(0).getController().getStatus() != Status.SHUTDOWN, "The left one should not");
                })
                .thenSucceed();
    }

    /** First the controller, then where the desk goes, if that is not too far. */
    @GameTest(template = "empty")
    public static void desksAreLinkedToAController(GameTestHelper helper) {
        BlockPos floor = CENTER.east();
        helper.setBlock(CENTER, CFBlocks.REACTOR_CONTROLLER.get());
        helper.setBlock(floor, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = CFBlocks.CONTROL_DESK.asStack(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        useOn(helper, player, floor);
        helper.assertBlockPresent(Blocks.AIR, floor.above());
        useOn(helper, player, CENTER);
        useOn(helper, player, floor);
        ControlDeskBlockEntity desk = helper.getBlockEntity(floor.above());
        helper.assertTrue(desk.getController() == helper.getBlockEntity(CENTER), "The desk should be linked");

        helper.setBlock(floor.above(), Blocks.AIR);
        stack.set(AllDataComponents.CLICK_TO_LINK_DATA, new ClickToLinkBlockItem.ClickToLinkData(
                helper.absolutePos(CENTER).east(CFConfig.CONTROL_DESK_RANGE.get() + 5), helper.getLevel().dimension().location()));
        useOn(helper, player, floor);
        helper.assertBlockPresent(Blocks.AIR, floor.above());
        helper.succeed();
    }

    private static void useOn(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false)));
    }

    /** Nothing is moved by hand: pumps and pipes bring the fuel, and take the same water round and round. */
    @GameTest(template = "power_plant", timeoutTicks = 8000)
    public static void powerPlantRunsOnItsOwn(GameTestHelper helper) {
        BlockPos center = findController(helper).north(8);
        BlockPos exchanger = center.offset(-1, -5, -12);
        int before = countCasing(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(2000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    int power = helper.<FusionTurbineBlockEntity>getBlockEntity(exchanger.above(9)).getPower();
                    helper.assertTrue(power > 4 * 7 * 131_072, "The turbine only gives " + power + " SU");
                    IFluidHandler walls = fluids(helper, center.offset(6, 3, 0), Direction.UP);
                    int water = amount(walls, Fluids.WATER) + amount(walls, CFFluids.HOT_WATER.getSource())
                            + amount(fluids(helper, exchanger, Direction.UP), CFFluids.HOT_WATER.getSource())
                            + amount(fluids(helper, exchanger, Direction.UP), Fluids.WATER);
                    helper.assertTrue(water == 8000, "There were 8000 mB of water, and now " + water);
                    // The pump that brings the water back
                    helper.setBlock(center.offset(1, -1, -8), Blocks.AIR);
                })
                .thenWaitUntil(() -> assertStatus(helper, Status.OVERHEATING))
                .thenWaitUntil(() -> assertStatus(helper, Status.TRIPPED))
                .thenExecute(() -> helper.assertTrue(countCasing(helper) == before, "Nothing should break"))
                .thenSucceed();
    }

    /** Twice the fuel and twice the turbines, held by cold magnets. Without helium, the reactor stops before it breaks. */
    @GameTest(template = "superconducting_power_plant", timeoutTicks = 9000)
    public static void coldMagnetsDoubleThePower(GameTestHelper helper) {
        BlockPos center = findController(helper).north(8);
        BlockPos exchanger = center.offset(-1, -5, -12);
        BlockPos coil = center.offset(3, -2, -9);
        BlockPos supply = center.offset(new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH).find(CFBlocks.MAGNETIC_COIL).getFirst());
        int before = countCasing(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.COOLING))
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(3000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    int power = helper.<FusionTurbineBlockEntity>getBlockEntity(exchanger.above(9)).getPower();
                    helper.assertTrue(power > 8 * 1_048_576, "The turbine only gives " + power + " SU");
                    assertStress(helper, supply, 16);
                    IFluidHandler magnets = fluids(helper, coil, Direction.UP);
                    int helium = amount(magnets, CFFluids.LIQUID_HELIUM.getSource()) + amount(magnets, CFFluids.HELIUM.getSource())
                            + amount(fluids(helper, center.offset(4, -5, -12), Direction.UP), CFFluids.LIQUID_HELIUM.getSource())
                            + amount(fluids(helper, center.offset(5, -4, -12), Direction.UP), CFFluids.HELIUM.getSource());
                    helper.assertTrue(helium == 1000, "There were 1000 mB of helium, and now " + helium);
                    // The pump that brings the liquid
                    helper.setBlock(center.offset(3, -2, -10), Blocks.AIR);
                })
                .thenWaitUntil(() -> assertStatus(helper, Status.WARMING))
                .thenWaitUntil(() -> assertStatus(helper, Status.QUENCHED))
                .thenIdle(400)
                .thenExecute(() -> helper.assertTrue(countCasing(helper) == before, "Nothing should break"))
                .thenSucceed();
    }

    /** Coil supplies are only easier to spin as long as there is a reactor with cold magnets. */
    @GameTest(template = "superconducting_power_plant", timeoutTicks = 4000)
    public static void brokenReactorGivesNoDiscount(GameTestHelper helper) {
        BlockPos controller = findController(helper);
        BlockPos supply = controller.north(8).offset(new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH)
                .find(CFBlocks.MAGNETIC_COIL).getFirst());
        helper.startSequence()
                .thenWaitUntil(() -> assertStress(helper, supply, 16))
                .thenExecute(() -> helper.setBlock(controller, Blocks.AIR))
                .thenWaitUntil(() -> assertStress(helper, supply, 128))
                .thenSucceed();
    }

    private static void assertStress(GameTestHelper helper, BlockPos pos, float expected) {
        float stress = helper.<KineticBlockEntity>getBlockEntity(pos).calculateStressApplied();
        helper.assertTrue(stress == expected, "Stress is " + stress + ", not " + expected);
    }

    /** One tape for each coil, from the whole inventory, whatever they are and even around corners. Another click goes on. */
    @GameTest(template = "empty")
    public static void tapeUpgradesCoils(GameTestHelper helper) {
        for (int x = 0; x < 3; x++)
            helper.setBlock(new BlockPos(x, 1, 1), CFBlocks.TOROIDAL_COIL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(new BlockPos(3, 2, 2), CFBlocks.SOLENOID.get());
        helper.setBlock(new BlockPos(5, 1, 1), CFBlocks.TOROIDAL_COIL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(20, CFItems.SUPERCONDUCTING_TAPE.asStack(1));
        useTape(helper, player, 1);
        helper.assertBlockPresent(CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.get(), new BlockPos(1, 1, 1));
        helper.assertBlockProperty(new BlockPos(1, 1, 1), BlockStateProperties.AXIS, Direction.Axis.X);
        helper.assertBlockPresent(CFBlocks.TOROIDAL_COIL.get(), new BlockPos(2, 1, 1));
        helper.assertTrue(player.getInventory().countItem(CFItems.SUPERCONDUCTING_TAPE.get()) == 0, "There should be no tape left");

        useTape(helper, player, 5);
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "Left: " + player.getMainHandItem());
        helper.assertBlockPresent(CFBlocks.SUPERCONDUCTING_SOLENOID.get(), new BlockPos(3, 2, 2));
        helper.assertBlockPresent(CFBlocks.TOROIDAL_COIL.get(), new BlockPos(5, 1, 1));
        helper.succeed();
    }

    private static void useTape(GameTestHelper helper, Player player, int count) {
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 1));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, CFItems.SUPERCONDUCTING_TAPE.asStack(count));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    /** With enough tape, a single click is enough for all the magnets of a reactor. */
    @GameTest(template = "empty")
    public static void allTheCoilsOfAReactorAreAttached(GameTestHelper helper) {
        for (TokamakSize size : TokamakSize.values()) {
            Map<BlockPos, BlockState> blocks = new TokamakLayout(size, Direction.SOUTH).blocks;
            List<BlockPos> coils = blocks.keySet().stream().filter(pos -> SuperconductingTapeItem.isCoil(blocks.get(pos))).toList();
            int attached = SuperconductingTapeItem.attached(coils.getFirst(),
                    pos -> blocks.containsKey(pos) && SuperconductingTapeItem.isCoil(blocks.get(pos))).size();
            helper.assertTrue(attached == coils.size(), size + ": " + attached + " coils out of " + coils.size());
        }
        helper.succeed();
    }

    /** Cryostats that work as one have a single hatch, near the middle, but never below something. */
    @GameTest(template = "empty")
    public static void cryostatsShareOneHatch(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), CFBlocks.CRYOSTAT.get());
            // The template is smaller, and has walls
            helper.setBlock(new BlockPos(x, 2, 1), Blocks.AIR);
        }
        helper.startSequence()
                .thenWaitUntil(() -> assertHatch(helper, 2))
                .thenExecute(() -> helper.setBlock(new BlockPos(2, 2, 1), CFBlocks.HELIUM_LIQUEFIER.get()))
                .thenWaitUntil(() -> assertHatch(helper, 1))
                .thenExecute(() -> helper.setBlock(new BlockPos(1, 1, 1), Blocks.AIR))
                .thenWaitUntil(() -> assertHatch(helper, 0, 3))
                .thenSucceed();
    }

    /** Pipes and liquefiers may use a cryostat before its first tick: it still joins the ones around it. */
    @GameTest(template = "empty")
    public static void cryostatsUsedAtOnceStillJoin(GameTestHelper helper) {
        for (int x = 0; x < 3; x++) {
            BlockPos pos = new BlockPos(x, 1, 1);
            helper.runAfterDelay(1 + 5 * x, () -> {
                helper.setBlock(pos, CFBlocks.CRYOSTAT.get());
                helper.<CryostatBlockEntity>getBlockEntity(pos).collect(10);
            });
        }
        helper.startSequence()
                .thenIdle(25)
                .thenExecute(() -> {
                    assertHatch(helper, 1);
                    int members = helper.<CryostatBlockEntity>getBlockEntity(new BlockPos(0, 1, 1)).shared().members.size();
                    helper.assertTrue(members == 3, "Together: " + members);
                })
                .thenSucceed();
    }

    /** Cryostats on top of each other share their helium, which shows at the bottom first. Only the highest has a hatch. */
    @GameTest(template = "empty")
    public static void stackedCryostatsFillFromTheBottom(GameTestHelper helper) {
        BlockPos bottom = new BlockPos(1, 1, 1);
        helper.setBlock(bottom, CFBlocks.CRYOSTAT.get());
        helper.setBlock(bottom.above(), CFBlocks.CRYOSTAT.get());
        helper.startSequence()
                .thenExecuteAfter(1, () -> helper.<CryostatBlockEntity>getBlockEntity(bottom.above()).collect(1500))
                .thenWaitUntil(() -> {
                    float low = helper.<CryostatBlockEntity>getBlockEntity(bottom).getFill();
                    float high = helper.<CryostatBlockEntity>getBlockEntity(bottom.above()).getFill();
                    helper.assertTrue(low == 1 && high == 0.5F, "Levels: " + low + ", " + high);
                    helper.assertBlockProperty(bottom, CryostatBlock.HATCH, false);
                    helper.assertBlockProperty(bottom.above(), CryostatBlock.HATCH, true);
                })
                .thenSucceed();
    }

    private static void assertHatch(GameTestHelper helper, Integer... expected) {
        List<Integer> hatches = new ArrayList<>();
        for (int x = 0; x < 5; x++) {
            BlockState state = helper.getBlockState(new BlockPos(x, 1, 1));
            if (CFBlocks.CRYOSTAT.has(state) && state.getValue(CryostatBlock.HATCH))
                hatches.add(x);
        }
        helper.assertTrue(hatches.equals(List.of(expected)), "Hatches: " + hatches);
    }

    /** Without any helium, they still work as well as copper: a reactor has to run to make some. */
    @GameTest(template = "superconducting_power_plant", timeoutTicks = 4000)
    public static void warmMagnetsAreAsGoodAsCopper(GameTestHelper helper) {
        BlockPos center = findController(helper).north(8);
        helper.setBlock(center.offset(3, -2, -10), Blocks.AIR);
        BlockPos injector = center.offset(new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH).find(CFBlocks.FUEL_INJECTOR).getFirst());
        addMotor(helper, injector, 144);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(1000)
                .thenExecute(() -> assertStatus(helper, Status.BURNING))
                .thenSucceed();
    }

    /** Everything that a player can hold is in the creative tab, once. */
    @GameTest(template = "empty")
    public static void creativeTabHasEverything(GameTestHelper helper) {
        CreativeModeTab tab = CFCreativeTabs.MAIN.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), true,
                helper.getLevel().registryAccess()));
        List<Item> shown = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
        List<Item> missing = BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CreateFusion.ID))
                .filter(item -> !shown.contains(item))
                .toList();
        helper.assertTrue(missing.isEmpty(), "Not in the creative tab: " + missing);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlockCanBeCrafted(GameTestHelper helper) {
        for (RegistryEntry<Block, ?> block : CreateFusion.REGISTRATE.getAll(Registries.BLOCK)) {
            if (block.getId().equals(CFBlocks.ACTIVATED_TUNGSTEN_CASING.getId()) || block.getId().equals(CFBlocks.TUNGSTEN_ORE.getId()))
                continue;
            RecipeManager recipes = helper.getLevel().getRecipeManager();
            var recipe = recipes.byKey(block.getId())
                    .or(() -> recipes.byKey(block.getId().withPrefix("item_application/")));
            helper.assertTrue(recipe.isPresent()
                    && recipe.get().value().getIngredients().stream()
                            .noneMatch(i -> i != Ingredient.EMPTY && i.hasNoItems()),
                    "No usable recipe for " + block.getId());
        }
        helper.succeed();
    }

    /** A right click with a tungsten sheet, pure or not, on a block of industrial iron. */
    @GameTest(template = "empty")
    public static void sheetsTurnIronIntoCasing(GameTestHelper helper) {
        applyToIron(helper, CFItems.TUNGSTEN_SHEET.asStack(2));
        applyToIron(helper, CFItems.TUNGSTEN_ALLOY_SHEET.asStack(2));
        helper.succeed();
    }

    private static void applyToIron(GameTestHelper helper, ItemStack sheets) {
        helper.setBlock(CENTER, AllBlocks.INDUSTRIAL_IRON_BLOCK.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, sheets);
        BlockPos pos = helper.absolutePos(CENTER);
        ManualApplicationRecipe.manualApplicationRecipesApplyInWorld(new PlayerInteractEvent.RightClickBlock(player,
                InteractionHand.MAIN_HAND, pos, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        helper.assertBlockPresent(CFBlocks.TUNGSTEN_CASING.get(), CENTER);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "One sheet should be used");
    }

    /** Four divertors, as long as all the tiles are the same. */
    @GameTest(template = "empty")
    public static void divertorTilesDoNotMix(GameTestHelper helper) {
        ItemStack pure = CFItems.DIVERTOR_TILE.asStack();
        ItemStack alloy = CFItems.ALLOY_DIVERTOR_TILE.asStack();
        helper.assertTrue(CFBlocks.DIVERTOR.isIn(craftDivertor(helper, pure, pure)), "Pure tiles should make a divertor");
        helper.assertTrue(CFBlocks.ALLOY_DIVERTOR.isIn(craftDivertor(helper, alloy, alloy)), "Alloy tiles should make an alloy divertor");
        helper.assertTrue(craftDivertor(helper, pure, alloy).isEmpty(), "Mixed tiles should not make anything");
        helper.succeed();
    }

    private static ItemStack craftDivertor(GameTestHelper helper, ItemStack tile, ItemStack corner) {
        CraftingInput input = CraftingInput.of(3, 3, List.of(corner, tile, tile, tile, AllBlocks.FLUID_PIPE.asStack(), tile,
                tile, CFBlocks.TUNGSTEN_CASING.asStack(), tile));
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void waterMakesHeavyWater(GameTestHelper helper) {
        IFluidHandler basin = mixer(helper, HeatLevel.KINDLED, new FluidStack(Fluids.WATER, 1000), ItemStack.EMPTY);
        helper.succeedWhen(() -> helper.assertTrue(amount(basin, CFFluids.HEAVY_WATER.getSource()) == 100, "No heavy water"));
    }

    /** With enough water for heavy water as well: clay has to take over. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void clayMakesLithium(GameTestHelper helper) {
        mixer(helper, HeatLevel.KINDLED, new FluidStack(Fluids.WATER, 1000), new ItemStack(Items.CLAY));
        succeedWhenMade(helper, CFItems.LITHIUM_DUST.get());
    }

    /** All of it from a cobblestone generator. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void gravelAndSandMakeClay(GameTestHelper helper) {
        mixer(helper, HeatLevel.NONE, new FluidStack(Fluids.WATER, 1000), new ItemStack(Items.GRAVEL), new ItemStack(Items.SAND));
        succeedWhenMade(helper, Items.CLAY);
    }

    private static void succeedWhenMade(GameTestHelper helper, Item item) {
        IItemHandler basin = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(new BlockPos(1, 2, 1)), null);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (int i = 0; i < basin.getSlots(); i++)
                found |= basin.getStackInSlot(i).is(item);
            helper.assertTrue(found, "No " + item);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void lithiumMakesTheFirstTritium(GameTestHelper helper) {
        IFluidHandler basin = mixer(helper, HeatLevel.SEETHING, CFFluids.stack(CFFluids.DEUTERIUM, 100),
                CFItems.LITHIUM_DUST.asStack());
        helper.succeedWhen(() -> helper.assertTrue(amount(basin, CFFluids.TRITIUM.getSource()) == 25, "No tritium"));
    }

    /** Electrolyzer, pump, injector: nothing is moved by hand. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void deuteriumIsPumpedToTheInjector(GameTestHelper helper) {
        BlockPos basin = new BlockPos(1, 1, 1);
        BlockPos pump = basin.east();
        BlockPos injector = pump.east();
        electrolyzer(helper, basin);
        helper.setBlock(injector, CFBlocks.FUEL_INJECTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.setBlock(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        BlockPos cog = pump.above();
        helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        motor(helper, cog.east(), Direction.WEST, 128);

        fluids(helper, basin, Direction.UP).fill(CFFluids.stack(CFFluids.HEAVY_WATER, 200), FluidAction.EXECUTE);
        helper.succeedWhen(() -> helper.assertTrue(
                amount(fluids(helper, injector, Direction.UP), CFFluids.DEUTERIUM.getSource()) == 200
                        && amount(fluids(helper, basin, Direction.UP), CFFluids.HEAVY_WATER.getSource()) == 0,
                "Not all the deuterium arrived"));
    }

    /** At full speed, facing a motor on the north side. */
    private static ElectrolyzerBlockEntity electrolyzer(GameTestHelper helper, BlockPos basin) {
        BlockPos pos = basin.above(2);
        helper.setBlock(basin.above(), Blocks.AIR);
        helper.setBlock(basin, AllBlocks.BASIN.get());
        helper.setBlock(pos, CFBlocks.ELECTROLYZER.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z));
        motor(helper, pos.north(), Direction.SOUTH, 256);
        return helper.getBlockEntity(pos);
    }

    /** The electrodes only go down when there is heavy water, and come back up when it is all gone. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void electrodesFollowTheHeavyWater(GameTestHelper helper) {
        BlockPos basin = new BlockPos(1, 1, 1);
        ElectrolyzerBlockEntity electrolyzer = electrolyzer(helper, basin);
        IFluidHandler tanks = fluids(helper, basin, Direction.UP);
        helper.startSequence()
                .thenIdle(30)
                .thenExecute(() -> helper.assertTrue(electrolyzer.getDepth(1) == 0, "Down without heavy water"))
                .thenExecute(() -> tanks.fill(CFFluids.stack(CFFluids.HEAVY_WATER, 105), FluidAction.EXECUTE))
                .thenWaitUntil(() -> helper.assertTrue(electrolyzer.getDepth(1) == 1, "Not down yet"))
                .thenWaitUntil(() -> helper.assertTrue(amount(tanks, CFFluids.DEUTERIUM.getSource()) == 105
                        && amount(tanks, CFFluids.HEAVY_WATER.getSource()) == 0, "Not all split"))
                .thenWaitUntil(() -> helper.assertTrue(electrolyzer.getDepth(1) == 0, "Not up again"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void bucketsHoldTheFluids(GameTestHelper helper) {
        for (var bucket : List.of(CFItems.HEAVY_WATER_BUCKET, CFItems.DEUTERIUM_BUCKET, CFItems.TRITIUM_BUCKET)) {
            var full = bucket.asStack().getCapability(Capabilities.FluidHandler.ITEM);
            FluidStack content = full.drain(1000, FluidAction.EXECUTE);
            helper.assertTrue(Language.getInstance().has(content.getDescriptionId()), "No name for " + content);
            helper.assertTrue(content.getAmount() == 1000 && full.getContainer().is(Items.BUCKET), "Cannot empty " + bucket.getId());
            var empty = new ItemStack(Items.BUCKET).getCapability(Capabilities.FluidHandler.ITEM);
            empty.fill(content, FluidAction.EXECUTE);
            helper.assertTrue(bucket.isIn(empty.getContainer()), "Cannot fill " + bucket.getId());
        }
        helper.succeed();
    }

    /** Changes the divertors for ones that wear out, already this worn. */
    private static void useAlloy(GameTestHelper helper, Reactor reactor, double wear, double erosion) {
        for (TokamakShape.Cell cell : TokamakSize.SMALL.shape.cells) {
            if (cell.part() == TokamakShape.Part.DIVERTOR)
                helper.setBlock(reactor.center.offset(cell.x(), cell.y(), cell.z()), CFBlocks.ALLOY_DIVERTOR.get());
        }
        BlockEntity controller = helper.getBlockEntity(reactor.controller);
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = controller.saveWithoutMetadata(registries);
        tag.putDouble("DivertorWear", wear);
        tag.putDouble("Erosion", erosion);
        controller.loadWithComponents(tag, registries);
    }

    /** Once the divertors are worn out, the walls start to go, one at a time, and the reactor stops cleanly. */
    @GameTest(template = "tokamak_small", timeoutTicks = 12000)
    public static void wornDivertorsExposeTheWalls(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        useAlloy(helper, reactor, 0.95, 0.8);
        power(helper, reactor, 256, 256, 128);
        cool(helper, reactor, new int[1]);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    refuel(helper, reactor);
                    helper.assertTrue(countCasing(helper) < before, "No wall was ruined");
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(countCasing(helper) == before - 1, "Only one wall should be ruined");
                    helper.assertTrue(helper.<DivertorPortBlockEntity>getBlockEntity(reactor.divertorPort).getWear() == 1,
                            "The gauge should be at its end");
                    assertStatus(helper, Status.INCOMPLETE);
                })
                .thenSucceed();
    }

    /** Tiles are only used from half wear, and the walls are intact. */
    @GameTest(template = "tokamak_small", timeoutTicks = 12000)
    public static void tilesRepairTheDivertors(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        useAlloy(helper, reactor, 0.45, 0);
        power(helper, reactor, 256, 256, 128);
        cool(helper, reactor, new int[1]);
        IItemHandler tiles = items(helper, reactor.divertorPort);
        DivertorPortBlockEntity port = helper.getBlockEntity(reactor.divertorPort);
        helper.assertFalse(tiles.insertItem(0, CFItems.DIVERTOR_TILE.asStack(), true).isEmpty(), "Pure tiles are of no use there");
        helper.assertTrue(tiles.insertItem(0, CFItems.ALLOY_DIVERTOR_TILE.asStack(2), false).isEmpty(), "The port should take tiles");
        helper.assertTrue(tiles.extractItem(0, 1, true).isEmpty(), "New tiles should stay in the port");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(port.getWear() > 0.46, "No wear"))
                .thenExecute(() -> helper.assertTrue(tiles.extractItem(1, 1, true).isEmpty(), "A tile was used too early"))
                .thenWaitUntil(() -> {
                    refuel(helper, reactor);
                    helper.assertTrue(CFItems.ACTIVATED_TILE.isIn(tiles.extractItem(1, 1, true)), "No activated tile");
                })
                .thenExecuteAfter(200, () -> {
                    assertStatus(helper, Status.BURNING);
                    helper.assertTrue(port.getWear() > 0.24 && port.getWear() < 0.35, "Worn at " + port.getWear());
                    helper.assertTrue(tiles.getStackInSlot(0).getCount() == 1, "One tile should be left");
                    helper.assertTrue(countCasing(helper) == before, "Walls should be intact");
                })
                .thenSucceed();
    }

    /** Pure tungsten does without a divertor port. */
    @GameTest(template = "tokamak_small", timeoutTicks = 200)
    public static void onlyAlloyNeedsAPort(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        helper.setBlock(reactor.divertorPort, CFBlocks.TUNGSTEN_CASING.get());
        helper.startSequence()
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.IDLE))
                .thenExecute(() -> useAlloy(helper, reactor, 0, 0))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.INCOMPLETE))
                .thenSucceed();
    }

    /** Divertor, hopper, cask, hopper, chest: nothing is moved by hand, and nothing leaves the cask too early. */
    @GameTest(template = "empty", timeoutTicks = 12200)
    public static void wasteCoolsDownInTheCask(GameTestHelper helper) {
        BlockPos chest = new BlockPos(1, 1, 1);
        BlockPos cask = chest.above(2);
        BlockPos divertorPos = cask.above(2);
        helper.setBlock(chest, Blocks.CHEST);
        helper.setBlock(chest.above(), Blocks.HOPPER);
        helper.setBlock(cask, CFBlocks.COOLING_CASK.get());
        helper.setBlock(cask.above(), Blocks.HOPPER);
        helper.setBlock(divertorPos, CFBlocks.DIVERTOR_PORT.get());

        DivertorPortBlockEntity divertor = helper.getBlockEntity(divertorPos);
        helper.assertFalse(divertor.useTile(), "There should be no tile");
        items(helper, divertorPos).insertItem(0, CFItems.ALLOY_DIVERTOR_TILE.asStack(), false);
        helper.assertTrue(divertor.useTile() && !divertor.useTile(), "There should be one tile");

        helper.startSequence()
                .thenExecuteAfter(100, () -> helper.assertTrue(
                        CFItems.ACTIVATED_TILE.isIn(items(helper, cask).getStackInSlot(0)), "Waste should be in the cask"))
                .thenExecute(() -> helper.assertTrue(items(helper, cask)
                        .insertItem(1, CFBlocks.ACTIVATED_TUNGSTEN_CASING.asStack(), false).isEmpty(), "Cask should take ruined walls"))
                .thenIdle(11000)
                .thenExecute(() -> helper.assertTrue(items(helper, chest).getStackInSlot(0).isEmpty(), "Waste left too early"))
                // One for the tile, two for the wall
                .thenWaitUntil(() -> helper.assertTrue(CFItems.SPENT_TILE.isIn(items(helper, chest).getStackInSlot(0))
                        && items(helper, chest).getStackInSlot(0).getCount() == 3, "Cooled tiles should come out"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lavaMeltsRawTungsten(GameTestHelper helper) {
        IItemHandler items = press(helper, new FluidStack(Fluids.LAVA, 250), CFItems.RAW_TUNGSTEN.asStack());
        helper.succeedWhen(() -> assertHolds(helper, items, CFItems.TUNGSTEN_INGOT.asStack()));
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void ironMakesTungstenAlloy(GameTestHelper helper) {
        mixer(helper, HeatLevel.SMOULDERING, new FluidStack(Fluids.LAVA, 250), new ItemStack(Items.IRON_INGOT, 2),
                new ItemStack(Items.NETHERRACK));
        IItemHandler items = items(helper, new BlockPos(1, 2, 1));
        helper.succeedWhen(() -> assertHolds(helper, items, CFItems.TUNGSTEN_ALLOY_INGOT.asStack()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sheetsAreDrawnIntoWire(GameTestHelper helper) {
        // From x = 4 to x = 0: belt, wire drawer, belt
        for (int x = 0; x < 5; x++) {
            BlockPos pos = new BlockPos(x, 1, 1);
            for (int y = 0; y < 2; y++)
                helper.setBlock(pos.above(1 + y), Blocks.AIR);
            helper.setBlock(pos, x == 2 ? CFBlocks.WIRE_DRAWER.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z)
                    : AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        }
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 1)), helper.absolutePos(new BlockPos(3, 1, 1)));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(0, 1, 1)));
        for (int x = 0; x < 5; x += 2)
            motor(helper, new BlockPos(x, 1, 0), Direction.SOUTH, 128);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    IItemHandler belt = items(helper, new BlockPos(4, 1, 1));
                    helper.assertTrue(ItemHandlerHelper.insertItem(belt, AllItems.COPPER_SHEET.asStack(2), false).isEmpty(), "Belt takes no sheets");
                })
                .thenWaitUntil(() -> {
                    // The end of the belt is against the wall of the template
                    int wires = helper.<BeltBlockEntity>getBlockEntity(new BlockPos(1, 1, 1)).getInventory().getTransportedItems().stream()
                            .map(item -> item.stack).filter(CFItems.COPPER_WIRE::isIn).mapToInt(ItemStack::getCount).sum();
                    helper.assertTrue(wires == 16, "Wires on the belt: " + wires);
                })
                .thenSucceed();
    }

    /** Sheets can be thrown on it, and the wire goes to a depot. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wireDrawerCatchesItems(GameTestHelper helper) {
        helper.setBlock(CENTER, CFBlocks.WIRE_DRAWER.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z));
        helper.setBlock(CENTER.west(), AllBlocks.DEPOT.get());
        motor(helper, CENTER.north(), Direction.SOUTH, 64);
        helper.startSequence()
                .thenExecuteAfter(5, () -> helper.spawnItem(AllItems.COPPER_SHEET.get(), Vec3.atCenterOf(CENTER).add(0, 1, 0)))
                .thenWaitUntil(() -> assertHolds(helper, items(helper, CENTER.west()), CFItems.COPPER_WIRE.asStack(8)))
                .thenSucceed();
    }

    /** When there is no room after it. Hoppers can still take the wire. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wireDrawerWaitsWhenBlocked(GameTestHelper helper) {
        helper.setBlock(CENTER, CFBlocks.WIRE_DRAWER.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z));
        for (Direction side : List.of(Direction.EAST, Direction.WEST))
            helper.setBlock(CENTER.relative(side), AllBlocks.DEPOT.get());
        motor(helper, CENTER.north(), Direction.SOUTH, 128);
        IItemHandler items = items(helper, CENTER);
        IItemHandler depot = items(helper, CENTER.west());
        ItemHandlerHelper.insertItem(depot, new ItemStack(Items.STICK, 64), false);
        helper.assertTrue(items.insertItem(0, AllItems.COPPER_SHEET.asStack(2), false).getCount() == 1, "One sheet at a time");
        helper.startSequence()
                .thenIdle(60)
                .thenExecute(() -> helper.assertTrue(items.extractItem(1, 64, true).getCount() == 8, "The wire should wait"))
                .thenExecute(() -> helper.assertTrue(items.insertItem(0, AllItems.COPPER_SHEET.asStack(), true).getCount() == 1, "Should be busy"))
                .thenExecute(() -> items.extractItem(1, 64, false))
                .thenExecute(() -> helper.assertTrue(items.insertItem(0, AllItems.COPPER_SHEET.asStack(), false).isEmpty(), "Should be free"))
                .thenWaitUntil(() -> helper.assertTrue(items.extractItem(1, 64, true).getCount() == 8, "No wire the second time"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void netherHasTungsten(GameTestHelper helper) {
        ResourceKey<PlacedFeature> ore = ResourceKey.create(Registries.PLACED_FEATURE, CreateFusion.id("tungsten_ore"));
        Registry<Biome> biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (Holder<Biome> biome : biomes.getTagOrEmpty(BiomeTags.IS_NETHER))
            helper.assertTrue(biome.value().getGenerationSettings().features().stream()
                    .anyMatch(step -> step.stream().anyMatch(feature -> feature.is(ore))), "No tungsten in " + biome);
        helper.assertTrue(biomes.getTag(BiomeTags.IS_NETHER).isPresent(), "There should be biomes to check");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tungstenTakesNetherite(GameTestHelper helper) {
        BlockState ore = CFBlocks.TUNGSTEN_ORE.getDefaultState();
        helper.assertFalse(Items.DIAMOND_PICKAXE.getDefaultInstance().isCorrectToolForDrops(ore), "Diamond should not be enough");
        helper.assertTrue(Items.NETHERITE_PICKAXE.getDefaultInstance().isCorrectToolForDrops(ore), "Netherite should be enough");
        helper.succeed();
    }

    /** Everything but what is found, or left by the reactor. */
    @GameTest(template = "empty")
    public static void everyItemCanBeMade(GameTestHelper helper) {
        Set<Item> made = new HashSet<>(List.of(CFItems.COPPER_WIRE.get(), CFItems.ACTIVATED_TILE.get(),
                CFItems.SPENT_TILE.get(), CFItems.INCOMPLETE_CONTROL_MODULE.get(), CFBlocks.TUNGSTEN_ORE.asItem(),
                CFBlocks.ACTIVATED_TUNGSTEN_CASING.asItem()));
        for (var recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            made.add(recipe.value().getResultItem(helper.getLevel().registryAccess()).getItem());
            if (recipe.value() instanceof ProcessingRecipe<?, ?> processing)
                processing.getRollableResults().forEach(output -> made.add(output.getStack().getItem()));
        }
        for (RegistryEntry<Item, ?> item : CreateFusion.REGISTRATE.getAll(Registries.ITEM))
            helper.assertTrue(made.contains(item.get()) || item.get() instanceof SealedBucketItem, "No recipe for " + item.getId());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void spentTilesAreRecycled(GameTestHelper helper) {
        for (int x : new int[] {0, 2}) {
            BlockPos wheel = new BlockPos(x, 2, 1);
            helper.setBlock(wheel, AllBlocks.CRUSHING_WHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            motor(helper, wheel.north(), Direction.SOUTH, x == 0 ? -128 : 128);
        }
        helper.startSequence()
                .thenExecuteAfter(20, () -> helper.spawnItem(CFItems.SPENT_TILE.get(), 1.5F, 3.3F, 1.5F))
                .thenWaitUntil(() -> helper.assertItemEntityPresent(Items.IRON_NUGGET))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void activatedItemsMakePlayersSick(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.tickCount = 40;
        Radiation.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER), "Player should be fine");
        player.getInventory().add(CFItems.ACTIVATED_TILE.asStack());
        Radiation.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.hasEffect(MobEffects.HUNGER), "Player should be sick");
        helper.succeed();
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), null);
        helper.assertTrue(handler != null, "No item access at " + pos);
        return handler;
    }

    /** Does what the pipes would: brings water to the reactor, takes the hot water away and counts it. */
    private static void cool(GameTestHelper helper, Reactor reactor, int[] hotWater) {
        IFluidHandler tanks = fluids(helper, reactor.wall, Direction.UP);
        helper.onEachTick(() -> {
            tanks.fill(new FluidStack(Fluids.WATER, 128), FluidAction.EXECUTE);
            hotWater[0] += tanks.drain(128, FluidAction.EXECUTE).getAmount();
        });
    }

    /** Tops up the injector. */
    private static void refuel(GameTestHelper helper, Reactor reactor) {
        IFluidHandler tanks = fluids(helper, reactor.injector, Direction.UP);
        tanks.fill(CFFluids.stack(CFFluids.DEUTERIUM, 1000), FluidAction.EXECUTE);
        tanks.fill(CFFluids.stack(CFFluids.TRITIUM, 1000), FluidAction.EXECUTE);
    }

    /** Spins the parts with creative motors, at these speeds and fills the injector. */
    private static void power(GameTestHelper helper, Reactor reactor, int coils, int heater, int injector) {
        for (BlockPos coil : reactor.coilSupplies)
            addMotor(helper, coil, coils);
        addMotor(helper, reactor.heater, heater);
        addMotor(helper, reactor.injector, injector);
        addMotor(helper, reactor.vacuumPump, 256);

        IFluidHandler tanks = fluids(helper, reactor.injector, Direction.UP);
        helper.assertTrue(tanks.fill(CFFluids.stack(CFFluids.DEUTERIUM, 1000), FluidAction.EXECUTE) == 1000
                && tanks.fill(CFFluids.stack(CFFluids.TRITIUM, 1000), FluidAction.EXECUTE) == 1000
                && tanks.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0,
                "Injector should take deuterium and tritium, and nothing else");
    }

    private static IFluidHandler fluids(GameTestHelper helper, BlockPos pos, Direction side) {
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(pos), side);
        helper.assertTrue(handler != null, "No fluid access at " + pos);
        return handler;
    }

    private static int amount(IFluidHandler handler, Fluid fluid) {
        int sum = 0;
        for (int i = 0; i < handler.getTanks(); i++) {
            if (handler.getFluidInTank(i).is(fluid))
                sum += handler.getFluidInTank(i).getAmount();
        }
        return sum;
    }

    /** In the injector and the blankets. */
    private static int totalTritium(GameTestHelper helper, Reactor reactor) {
        int sum = amount(fluids(helper, reactor.injector, Direction.UP), CFFluids.TRITIUM.getSource());
        for (BlockPos blanket : reactor.blanketPorts)
            sum += amount(fluids(helper, blanket, Direction.UP), CFFluids.TRITIUM.getSource());
        return sum;
    }

    /** Press above a basin. */
    private static IItemHandler press(GameTestHelper helper, FluidStack fluid, ItemStack... items) {
        BlockPos basin = new BlockPos(1, 1, 1);
        BlockPos press = basin.above(2);
        helper.setBlock(basin, AllBlocks.BASIN.get());
        helper.setBlock(press, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        motor(helper, press.east(), Direction.WEST, 128);
        if (!fluid.isEmpty())
            fluids(helper, basin, null).fill(fluid, FluidAction.EXECUTE);
        IItemHandler handler = items(helper, basin);
        for (ItemStack item : items)
            ItemHandlerHelper.insertItem(handler, item, false);
        return handler;
    }

    private static void assertHolds(GameTestHelper helper, IItemHandler handler, ItemStack expected) {
        int count = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (ItemStack.isSameItem(handler.getStackInSlot(i), expected))
                count += handler.getStackInSlot(i).getCount();
        }
        helper.assertTrue(count == expected.getCount(), "Expected " + expected + ", got " + count);
    }

    /** Mixer above a basin and a burner, the way a player would build it. */
    private static IFluidHandler mixer(GameTestHelper helper, HeatLevel heat, FluidStack fluid, ItemStack... items) {
        BlockPos burner = new BlockPos(1, 1, 1);
        BlockPos basin = burner.above();
        if (heat != HeatLevel.NONE) {
            helper.setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
            // Keeps its heat without fuel
            BlockEntity burnerEntity = helper.getBlockEntity(burner);
            var registries = helper.getLevel().registryAccess();
            CompoundTag tag = burnerEntity.saveWithoutMetadata(registries);
            tag.putBoolean("isCreative", true);
            burnerEntity.loadWithComponents(tag, registries);
        }

        helper.setBlock(basin, AllBlocks.BASIN.get());
        helper.setBlock(basin.above(2), AllBlocks.MECHANICAL_MIXER.get());
        BlockPos cog = basin.above(2).east();
        helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        motor(helper, cog.above(), Direction.DOWN, 128);

        IFluidHandler tanks = fluids(helper, basin, null);
        helper.assertTrue(tanks.fill(fluid.copy(), FluidAction.EXECUTE) == fluid.getAmount(), "Basin should take the fluid");
        for (ItemStack item : items)
            ItemHandlerHelper.insertItem(items(helper, basin), item, false);
        return tanks;
    }

    private static void addMotor(GameTestHelper helper, BlockPos part, int speed) {
        Direction outward = helper.getBlockState(part).getValue(BlockStateProperties.FACING);
        motor(helper, part.relative(outward), outward.getOpposite(), speed);
    }

    private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int speed) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing));
        SmartBlockEntity motor = helper.getBlockEntity(pos);
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(speed);
    }

    private static void assertStatus(GameTestHelper helper, Status expected) {
        ReactorControllerBlockEntity controller = helper.getBlockEntity(findController(helper));
        helper.assertTrue(controller.getStatus() == expected, "Reactor is " + controller.getStatus() + ", not " + expected);
    }

    private static int countCasing(GameTestHelper helper) {
        int[] count = {0};
        helper.forEveryBlockInStructure(pos -> {
            BlockState state = helper.getBlockState(pos);
            if (CFBlocks.TUNGSTEN_CASING.has(state) || state.is(Blocks.GLASS))
                count[0]++;
        });
        return count[0];
    }
}
