package io.github.robinthijsen.createfusion.gametest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.registry.CFCreativeTabs;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.fuel.SealedBucketItem;
import io.github.robinthijsen.createfusion.reactor.BlanketPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.DivertorPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity.Status;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlock;
import io.github.robinthijsen.createfusion.reactor.ReactorWallBlock;
import io.github.robinthijsen.createfusion.reactor.TokamakLayout;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import io.github.robinthijsen.createfusion.reactor.TokamakSize;
import io.github.robinthijsen.createfusion.reactor.TokamakStructure;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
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
import net.minecraft.nbt.ListTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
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
        List<BlockEntry<?>> parts = List.of(CFBlocks.REACTOR_CONTROLLER, CFBlocks.REACTOR_WALL, CFBlocks.MAGNETIC_COIL,
                CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.FUSION_TURBINE,
                CFBlocks.BREEDING_BLANKET, CFBlocks.ELECTROLYZER, CFBlocks.DIVERTOR, CFBlocks.ACTIVATED_REACTOR_WALL,
                CFBlocks.COOLING_CASK, CFBlocks.BLANKET_PORT, CFBlocks.DIVERTOR_PORT, CFBlocks.TOROIDAL_COIL,
                CFBlocks.POLOIDAL_COIL, CFBlocks.SOLENOID, CFBlocks.STEAM_COLLECTOR, CFBlocks.VACUUM_PUMP,
                CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL, CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL, CFBlocks.SUPERCONDUCTING_SOLENOID,
                CFBlocks.HELIUM_LIQUEFIER, CFBlocks.CRYOSTAT,
                CFBlocks.STEAM_BOILER);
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
        helper.assertTrue(CFBlocks.REACTOR_WALL.has(original), "Expected a wall, not " + original);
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
        helper.setBlock(CENTER, CFBlocks.REACTOR_WALL.get());
        helper.setBlock(blanket, CFBlocks.BREEDING_BLANKET.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        for (boolean open : new boolean[] {true, false}) {
            BlockPos pos = helper.absolutePos(CENTER);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false)));
            helper.assertBlockProperty(CENTER, ReactorWallBlock.WINDOW, open);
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
    public static void boilersDriveTheTurbines(GameTestHelper helper) {
        // As much as a boiler can take
        boilers(helper, 20, 10 * 131_072);
    }

    /** With less hot water, there is less for each of them. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void turbinesShareTheHeat(GameTestHelper helper) {
        boilers(helper, 8, 4 * 131_072);
    }

    /** Two boilers, each with a turbine, and a shaft at the end of the row. */
    private static void boilers(GameTestHelper helper, int hotWater, int expected) {
        for (int x = 0; x < 2; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), CFBlocks.STEAM_BOILER.get());
            helper.setBlock(new BlockPos(x, 2, 1), CFBlocks.FUSION_TURBINE.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            helper.setBlock(new BlockPos(x, 3, 1), CFBlocks.STEAM_COLLECTOR.get());
        }
        BlockPos shaft = new BlockPos(2, 2, 1);
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        int[] collected = {0};
        helper.onEachTick(() -> {
            IFluidHandler in = fluids(helper, new BlockPos(0, 1, 1), Direction.WEST);
            in.fill(CFFluids.stack(CFFluids.HOT_WATER, hotWater), FluidAction.EXECUTE);
            collected[0] += fluids(helper, new BlockPos(1, 3, 1), Direction.EAST).drain(1000, FluidAction.EXECUTE).getAmount();
        });
        helper.startSequence()
                .thenIdle(200)
                .thenExecute(() -> {
                    float capacity = helper.<KineticBlockEntity>getBlockEntity(shaft).getOrCreateNetwork().calculateCapacity();
                    for (int x = 0; x < 2; x++) {
                        int power = helper.<FusionTurbineBlockEntity>getBlockEntity(new BlockPos(x, 2, 1)).getPower();
                        helper.assertTrue(Math.abs(power - expected) <= expected / 25, "Turbine gives " + power + ", not " + expected);
                    }
                    helper.assertTrue(Math.abs(capacity - 2 * expected) <= expected / 12, "Shaft has " + capacity + " SU");
                    helper.assertTrue(Math.abs(helper.<KineticBlockEntity>getBlockEntity(shaft).getSpeed()) == 64, "Wrong speed");
                    helper.assertTrue(collected[0] >= 190 * hotWater && collected[0] <= 201 * hotWater,
                            "The water should come back, and no more: " + collected[0]);
                    helper.destroyBlock(new BlockPos(1, 1, 1));
                })
                .thenIdle(80)
                .thenExecute(() -> helper.assertTrue(
                        helper.<FusionTurbineBlockEntity>getBlockEntity(new BlockPos(1, 2, 1)).getPower() == 0,
                        "A turbine without boiler should stop"))
                .thenSucceed();
    }

    /** Another source on the same shaft starts the reactor. Once there is steam, it can go without any interruption. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void turbinesTakeOverFromAnotherSource(GameTestHelper helper) {
        BlockPos shaft = new BlockPos(2, 2, 1);
        BlockPos clutch = shaft.east();
        BlockPos motor = clutch.east();
        helper.setBlock(new BlockPos(1, 1, 1), CFBlocks.STEAM_BOILER.get());
        helper.setBlock(new BlockPos(1, 2, 1), CFBlocks.FUSION_TURBINE.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(clutch, AllBlocks.CLUTCH.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        // Same way round as the turbine
        motor(helper, motor, Direction.WEST, -64);
        boolean[] steam = {false};
        helper.onEachTick(() -> {
            if (steam[0])
                fluids(helper, new BlockPos(1, 1, 1), Direction.WEST)
                        .fill(CFFluids.stack(CFFluids.HOT_WATER, 10), FluidAction.EXECUTE);
            if (helper.getTick() > 20)
                assertSpeed(helper, shaft, 64);
        });
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> steam[0] = true)
                .thenIdle(100)
                .thenExecute(() -> helper.setBlock(clutch.above(), Blocks.REDSTONE_BLOCK))
                .thenIdle(100)
                .thenExecute(() -> {
                    assertSpeed(helper, shaft, 64);
                    helper.assertTrue(helper.<KineticBlockEntity>getBlockEntity(shaft).getOrCreateNetwork().calculateCapacity()
                            > 1_000_000, "Only the turbine should be left");
                })
                .thenSucceed();
    }

    private static void assertSpeed(GameTestHelper helper, BlockPos pos, float expected) {
        float speed = helper.<KineticBlockEntity>getBlockEntity(pos).getSpeed();
        helper.assertTrue(speed == expected, "Speed is " + speed + ", not " + expected);
    }

    /** Nothing is moved by hand: pumps and pipes bring the fuel, and take the same water round and round. */
    @GameTest(template = "power_plant", timeoutTicks = 8000)
    public static void powerPlantRunsOnItsOwn(GameTestHelper helper) {
        BlockPos center = findController(helper).north(8);
        BlockPos boiler = center.offset(-2, -5, -12);
        int before = countCasing(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(2000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    for (int x = 0; x < 4; x++) {
                        int power = helper.<FusionTurbineBlockEntity>getBlockEntity(boiler.offset(x, 1, 0)).getPower();
                        helper.assertTrue(power > 7 * 131_072, "Turbine " + x + " only gives " + power + " SU");
                    }
                    IFluidHandler walls = fluids(helper, center.offset(6, 3, 0), Direction.UP);
                    int water = amount(walls, Fluids.WATER) + amount(walls, CFFluids.HOT_WATER.getSource())
                            + amount(fluids(helper, boiler, Direction.UP), CFFluids.HOT_WATER.getSource())
                            + amount(fluids(helper, boiler.above(2), Direction.UP), Fluids.WATER);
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
        BlockPos boiler = center.offset(-2, -5, -12);
        BlockPos coil = center.offset(3, -2, -9);
        BlockPos supply = center.offset(new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH).find(CFBlocks.MAGNETIC_COIL).getFirst());
        int before = countCasing(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.COOLING))
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(3000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    int power = 0;
                    for (int i = 0; i < 8; i++)
                        power += helper.<FusionTurbineBlockEntity>getBlockEntity(boiler.offset(i % 4, 1, -i / 4)).getPower();
                    helper.assertTrue(power > 8 * 1_048_576, "The turbines only give " + power + " SU");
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

    /** One tape for each coil, and no more than there are. Copper coils next to other ones are left alone. */
    @GameTest(template = "empty")
    public static void tapeUpgradesCoils(GameTestHelper helper) {
        for (int x = 0; x < 3; x++)
            helper.setBlock(new BlockPos(x, 1, 1), CFBlocks.TOROIDAL_COIL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(new BlockPos(0, 2, 1), CFBlocks.SOLENOID.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 1));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
        for (int[] step : new int[][] {{2, 0}, {5, 5}}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, CFItems.SUPERCONDUCTING_TAPE.asStack(step[0]));
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(player.getMainHandItem().getCount() == step[1], "Left: " + player.getMainHandItem());
        }
        helper.assertBlockPresent(CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.get(), new BlockPos(1, 1, 1));
        helper.assertBlockProperty(new BlockPos(1, 1, 1), BlockStateProperties.AXIS, Direction.Axis.X);
        helper.assertBlockPresent(CFBlocks.TOROIDAL_COIL.get(), new BlockPos(2, 1, 1));
        helper.assertBlockPresent(CFBlocks.SOLENOID.get(), new BlockPos(0, 2, 1));
        helper.succeed();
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
            if (block.getId().equals(CFBlocks.ACTIVATED_REACTOR_WALL.getId()) || block.getId().equals(CFBlocks.TUNGSTEN_ORE.getId()))
                continue;
            RecipeManager recipes = helper.getLevel().getRecipeManager();
            var recipe = recipes.byKey(block.getId())
                    .or(() -> recipes.byKey(block.getId().withPrefix("mechanical_crafting/")));
            helper.assertTrue(recipe.isPresent()
                    && recipe.get().value().getIngredients().stream()
                            .noneMatch(i -> i != Ingredient.EMPTY && i.hasNoItems()),
                    "No usable recipe for " + block.getId());
        }
        helper.succeed();
    }

    /** Walls take 21 mechanical crafters, in the same shape as crushing wheels. */
    @GameTest(template = "empty")
    public static void wallsNeedMechanicalCrafters(GameTestHelper helper) {
        ItemStack[] items = {ItemStack.EMPTY, CFItems.STEEL_SHEET.asStack(), AllBlocks.INDUSTRIAL_IRON_BLOCK.asStack()};
        int[][] pattern = {{0, 1, 1, 1, 0}, {1, 1, 2, 1, 1}, {1, 2, 2, 2, 1}, {1, 1, 2, 1, 1}, {0, 1, 1, 1, 0}};
        ListTag grid = new ListTag();
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                if (pattern[y][x] == 0)
                    continue;
                CompoundTag entry = new CompoundTag();
                entry.putInt("x", x);
                entry.putInt("y", y);
                entry.put("item", items[pattern[y][x]].saveOptional(helper.getLevel().registryAccess()));
                grid.add(entry);
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Grid", grid);
        ItemStack result = RecipeGridHandler.tryToApplyRecipe(helper.getLevel(),
                RecipeGridHandler.GroupedItems.read(tag, helper.getLevel().registryAccess()));
        helper.assertTrue(result != null && CFBlocks.REACTOR_WALL.isIn(result) && result.getCount() == 64,
                "Expected 64 walls, got " + result);
        helper.succeed();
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
        IItemHandler basin = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(new BlockPos(1, 2, 1)), null);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (int i = 0; i < basin.getSlots(); i++)
                found |= CFItems.LITHIUM_DUST.isIn(basin.getStackInSlot(i));
            helper.assertTrue(found, "No lithium");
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
        BlockPos electrolyzer = new BlockPos(1, 1, 1);
        BlockPos pump = electrolyzer.east();
        BlockPos injector = pump.east();
        helper.setBlock(electrolyzer, CFBlocks.ELECTROLYZER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        addMotor(helper, electrolyzer, 256);
        helper.setBlock(injector, CFBlocks.FUEL_INJECTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.setBlock(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        BlockPos cog = pump.above();
        helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        motor(helper, cog.east(), Direction.WEST, 128);

        fluids(helper, electrolyzer, Direction.UP).fill(CFFluids.stack(CFFluids.HEAVY_WATER, 200), FluidAction.EXECUTE);
        helper.succeedWhen(() -> helper.assertTrue(
                amount(fluids(helper, injector, Direction.UP), CFFluids.DEUTERIUM.getSource()) == 200
                        && amount(fluids(helper, electrolyzer, Direction.UP), CFFluids.HEAVY_WATER.getSource()) == 0,
                "Not all the deuterium arrived"));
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

    /** About 6 minutes at nominal power: the walls start to go, one at a time, and the reactor stops cleanly. */
    @GameTest(template = "tokamak_small", timeoutTicks = 12000)
    public static void withoutLiningAWallIsRuined(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 128);
        cool(helper, reactor, new int[1]);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    refuel(helper, reactor);
                    helper.assertTrue(countCasing(helper) < before, "No wall was ruined");
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(countCasing(helper) == before - 1, "Only one wall should be ruined");
                    assertStatus(helper, Status.INCOMPLETE);
                })
                .thenSucceed();
    }

    /** Same thing with two plates: one is used up, the walls are intact. */
    @GameTest(template = "tokamak_small", timeoutTicks = 12000)
    public static void liningProtectsTheWalls(GameTestHelper helper) {
        Reactor reactor = new Reactor(helper);
        int before = countCasing(helper);
        power(helper, reactor, 256, 256, 128);
        cool(helper, reactor, new int[1]);
        IItemHandler divertor = items(helper, reactor.divertorPort);
        helper.assertTrue(divertor.insertItem(0, CFItems.REACTOR_LINING.asStack(2), false).isEmpty(), "Divertor should take lining");
        helper.assertTrue(divertor.extractItem(0, 1, true).isEmpty(), "Fresh lining should stay in the divertor");
        helper.startSequence()
                .thenWaitUntil(() -> {
                    refuel(helper, reactor);
                    helper.assertTrue(CFItems.ACTIVATED_LINING.isIn(divertor.extractItem(1, 1, true)), "No activated lining");
                })
                .thenExecuteAfter(200, () -> {
                    assertStatus(helper, Status.BURNING);
                    helper.assertTrue(countCasing(helper) == before, "Walls should be intact");
                })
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
        helper.assertFalse(divertor.absorb(0.1), "An empty divertor should not protect anything");
        items(helper, divertorPos).insertItem(0, CFItems.REACTOR_LINING.asStack(1), false);
        helper.assertTrue(divertor.absorb(1), "The plate should take the wear");
        helper.assertFalse(divertor.absorb(0.1), "The plate should be used up");

        helper.startSequence()
                .thenExecuteAfter(100, () -> helper.assertTrue(
                        CFItems.ACTIVATED_LINING.isIn(items(helper, cask).getStackInSlot(0)), "Waste should be in the cask"))
                .thenExecute(() -> helper.assertTrue(items(helper, cask)
                        .insertItem(1, CFBlocks.ACTIVATED_REACTOR_WALL.asStack(), false).isEmpty(), "Cask should take ruined walls"))
                .thenIdle(11000)
                .thenExecute(() -> helper.assertTrue(items(helper, chest).getStackInSlot(0).isEmpty(), "Waste left too early"))
                // One for the plate, two for the wall
                .thenWaitUntil(() -> helper.assertTrue(CFItems.SPENT_LINING.isIn(items(helper, chest).getStackInSlot(0))
                        && items(helper, chest).getStackInSlot(0).getCount() == 3, "Cooled lining should come out"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sheetsMakeLining(GameTestHelper helper) {
        IItemHandler items = press(helper, FluidStack.EMPTY, CFItems.TUNGSTEN_ALLOY_SHEET.asStack(2), AllItems.COPPER_SHEET.asStack());
        helper.succeedWhen(() -> assertHolds(helper, items, CFItems.REACTOR_LINING.asStack(2)));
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

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void ironMakesSteel(GameTestHelper helper) {
        mixer(helper, HeatLevel.KINDLED, FluidStack.EMPTY, new ItemStack(Items.IRON_INGOT, 3),
                new ItemStack(Items.CHARCOAL), AllItems.POWDERED_OBSIDIAN.asStack());
        IItemHandler items = items(helper, new BlockPos(1, 2, 1));
        helper.succeedWhen(() -> assertHolds(helper, items, CFItems.STEEL_INGOT.asStack(3)));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sheetsAreDrawnIntoWire(GameTestHelper helper) {
        helper.setBlock(CENTER, CFBlocks.WIRE_DRAWER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        addMotor(helper, CENTER, 128);
        IItemHandler items = items(helper, CENTER);
        helper.assertTrue(items.insertItem(0, AllItems.COPPER_SHEET.asStack(2), false).isEmpty()
                && !items.insertItem(0, AllItems.IRON_SHEET.asStack(), true).isEmpty(), "Should take copper only");
        helper.succeedWhen(() -> helper.assertTrue(items.extractItem(1, 64, true).getCount() == 16, "Not all the wire"));
    }

    /** A thousand plates' worth of wear. */
    @GameTest(template = "empty")
    public static void pureLiningNeverWearsOut(GameTestHelper helper) {
        helper.setBlock(CENTER, CFBlocks.DIVERTOR_PORT.get());
        items(helper, CENTER).insertItem(0, CFItems.PURE_LINING.asStack(), false);
        DivertorPortBlockEntity divertor = helper.getBlockEntity(CENTER);
        for (int i = 0; i < 1000; i++)
            helper.assertTrue(divertor.absorb(1), "Pure tungsten should not wear out");
        helper.assertTrue(items(helper, CENTER).getStackInSlot(1).isEmpty(), "There should be no waste");
        helper.succeed();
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

    /** Everything but what is found, or left by the reactor. */
    @GameTest(template = "empty")
    public static void everyItemCanBeMade(GameTestHelper helper) {
        Set<Item> made = new HashSet<>(List.of(CFItems.COPPER_WIRE.get(), CFItems.ACTIVATED_LINING.get(),
                CFItems.SPENT_LINING.get(), CFItems.INCOMPLETE_CONTROL_MODULE.get(), CFBlocks.TUNGSTEN_ORE.asItem(),
                CFBlocks.ACTIVATED_REACTOR_WALL.asItem()));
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
    public static void spentLiningIsRecycled(GameTestHelper helper) {
        for (int x : new int[] {0, 2}) {
            BlockPos wheel = new BlockPos(x, 2, 1);
            helper.setBlock(wheel, AllBlocks.CRUSHING_WHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            motor(helper, wheel.north(), Direction.SOUTH, x == 0 ? -128 : 128);
        }
        helper.startSequence()
                .thenExecuteAfter(20, () -> helper.spawnItem(CFItems.SPENT_LINING.get(), 1.5F, 3.3F, 1.5F))
                .thenWaitUntil(() -> helper.assertItemEntityPresent(Items.IRON_NUGGET))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void activatedItemsMakePlayersSick(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.tickCount = 40;
        Radiation.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER), "Player should be fine");
        player.getInventory().add(CFItems.ACTIVATED_LINING.asStack());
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
        helper.setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        // Keeps its heat without fuel
        BlockEntity burnerEntity = helper.getBlockEntity(burner);
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = burnerEntity.saveWithoutMetadata(registries);
        tag.putBoolean("isCreative", true);
        burnerEntity.loadWithComponents(tag, registries);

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
            if (CFBlocks.REACTOR_WALL.has(state) || state.is(Blocks.GLASS))
                count[0]++;
        });
        return count[0];
    }
}
