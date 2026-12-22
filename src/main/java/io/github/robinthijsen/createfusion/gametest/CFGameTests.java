package io.github.robinthijsen.createfusion.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlockEntity;
import io.github.robinthijsen.createfusion.reactor.DivertorBlockEntity;
import io.github.robinthijsen.createfusion.reactor.FusionTurbineBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity.Status;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.waste.Radiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

    // Positions in the "tokamak" template
    private static final BlockPos CONTROLLER = new BlockPos(3, 2, 6);
    private static final BlockPos TURBINE = new BlockPos(5, 2, 6);
    private static final BlockPos INJECTOR = new BlockPos(2, 2, 0);
    private static final BlockPos HEATER = new BlockPos(4, 2, 0);
    private static final BlockPos DIVERTOR = new BlockPos(1, 2, 6);
    private static final List<BlockPos> COILS = List.of(
            new BlockPos(0, 2, 2), new BlockPos(0, 2, 4), new BlockPos(6, 2, 2), new BlockPos(6, 2, 4));
    private static final List<BlockPos> BLANKETS = List.of(
            new BlockPos(0, 2, 1), new BlockPos(0, 2, 3), new BlockPos(0, 2, 5),
            new BlockPos(6, 2, 1), new BlockPos(6, 2, 3), new BlockPos(6, 2, 5));

    @GameTest(template = "empty")
    public static void reactorPartsDropThemselves(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<BlockEntry<?>> parts = List.of(CFBlocks.REACTOR_CONTROLLER, CFBlocks.REACTOR_WALL, CFBlocks.MAGNETIC_COIL,
                CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.FUSION_TURBINE,
                CFBlocks.BREEDING_BLANKET, CFBlocks.ELECTROLYZER, CFBlocks.DIVERTOR, CFBlocks.ACTIVATED_REACTOR_WALL,
                CFBlocks.COOLING_CASK);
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

    @GameTest(template = "tokamak")
    public static void structureIsChecked(GameTestHelper helper) {
        BlockPos wall = new BlockPos(3, 1, 3);
        helper.startSequence()
                .thenExecuteAfter(5, () -> assertStatus(helper, Status.IDLE))
                .thenExecute(() -> helper.setBlock(wall, Blocks.DIRT))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.INCOMPLETE))
                .thenExecute(() -> helper.setBlock(wall, Blocks.GLASS))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.IDLE))
                .thenExecute(() -> helper.setBlock(new BlockPos(1, 2, 1), Blocks.DIRT))
                .thenExecuteAfter(25, () -> assertStatus(helper, Status.INCOMPLETE))
                .thenSucceed();
    }

    /** From cold to nominal power, then on its own without the heater. */
    @GameTest(template = "tokamak", timeoutTicks = 4000)
    public static void reactorIgnitesAndSustainsItself(GameTestHelper helper) {
        power(helper, 256, 256, 128);
        int[] tritium = {0};
        for (BlockPos blanket : BLANKETS) {
            IItemHandler inventory = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    helper.absolutePos(blanket), Direction.DOWN);
            helper.assertTrue(inventory != null
                    && inventory.insertItem(0, CFItems.LITHIUM_DUST.asStack(64), false).isEmpty()
                    && !inventory.insertItem(0, new ItemStack(Items.DIRT), true).isEmpty(),
                    "Blanket should take lithium, and nothing else");
        }
        // The turbine turns whatever is attached to it
        BlockPos shaft = TURBINE.south();
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));

        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> helper.setBlock(HEATER.north(), Blocks.AIR))
                .thenIdle(200)
                .thenExecute(() -> tritium[0] = totalTritium(helper))
                .thenIdle(1000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
                    helper.assertTrue(totalTritium(helper) >= tritium[0],
                            "Six blankets should make up for the tritium burned: " + tritium[0] + " mB, then "
                                    + totalTritium(helper));
                    helper.assertTrue(helper.<BreedingBlanketBlockEntity>getBlockEntity(BLANKETS.getFirst())
                            .lithium.getStackInSlot(0).getCount() < 64, "Lithium should be used");

                    FusionTurbineBlockEntity turbine = helper.getBlockEntity(TURBINE);
                    helper.assertTrue(turbine.getPower() > 3_000_000, "Turbine only provides " + turbine.getPower() + " SU");

                    KineticBlockEntity driven = helper.getBlockEntity(shaft);
                    helper.assertTrue(Math.abs(driven.getSpeed()) == 64, "Shaft turns at " + driven.getSpeed() + " RPM");
                    float capacity = driven.getOrCreateNetwork().calculateCapacity();
                    helper.assertTrue(Math.abs(capacity - turbine.getPower()) < 1024,
                            "Network has " + capacity + " SU for a turbine of " + turbine.getPower());

                    ReactorControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER);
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

    @GameTest(template = "tokamak", timeoutTicks = 4000)
    public static void tooMuchFuelBreaksTheWalls(GameTestHelper helper) {
        int before = countCasing(helper);
        power(helper, 256, 256, 256);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(countCasing(helper) < before, "No disruption"))
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(countCasing(helper) == before - 3, "3 blocks should be destroyed");
                    assertStatus(helper, Status.INCOMPLETE);
                    FusionTurbineBlockEntity turbine = helper.getBlockEntity(TURBINE);
                    helper.assertTrue(turbine.getPower() == 0 && turbine.getSpeed() == 0, "Turbine should stop");
                })
                .thenSucceed();
    }

    @GameTest(template = "tokamak", timeoutTicks = 4000)
    public static void redstoneShutsDownSafely(GameTestHelper helper) {
        int before = countCasing(helper);
        power(helper, 256, 256, 128);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> helper.setBlock(CONTROLLER.above(), Blocks.REDSTONE_BLOCK))
                // The heat already extracted keeps the turbine going for a while
                .thenIdle(1000)
                .thenExecute(() -> {
                    assertStatus(helper, Status.SHUTDOWN);
                    FusionTurbineBlockEntity turbine = helper.getBlockEntity(TURBINE);
                    helper.assertTrue(turbine.getPower() == 0, "Turbine should stop");
                    helper.assertTrue(countCasing(helper) == before, "Nothing should break");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void everyBlockCanBeCrafted(GameTestHelper helper) {
        for (RegistryEntry<Block, ?> block : CreateFusion.REGISTRATE.getAll(Registries.BLOCK)) {
            if (block.getId().equals(CFBlocks.ACTIVATED_REACTOR_WALL.getId()))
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
        ItemStack[] items = {ItemStack.EMPTY, AllItems.IRON_SHEET.asStack(), AllItems.STURDY_SHEET.asStack(),
                AllBlocks.INDUSTRIAL_IRON_BLOCK.asStack()};
        int[][] pattern = {{0, 1, 2, 1, 0}, {1, 2, 3, 2, 1}, {2, 3, 3, 3, 2}, {1, 2, 3, 2, 1}, {0, 1, 2, 1, 0}};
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
        helper.assertTrue(result != null && CFBlocks.REACTOR_WALL.isIn(result) && result.getCount() == 16,
                "Expected 16 walls, got " + result);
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
    @GameTest(template = "tokamak", timeoutTicks = 12000)
    public static void withoutLiningAWallIsRuined(GameTestHelper helper) {
        int before = countCasing(helper);
        power(helper, 256, 256, 128);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    refuel(helper);
                    helper.assertTrue(countCasing(helper) < before, "No wall was ruined");
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(countCasing(helper) == before - 1, "Only one wall should be ruined");
                    assertStatus(helper, Status.INCOMPLETE);
                })
                .thenSucceed();
    }

    /** Same thing with two plates: one is used up, the walls are intact. */
    @GameTest(template = "tokamak", timeoutTicks = 12000)
    public static void liningProtectsTheWalls(GameTestHelper helper) {
        int before = countCasing(helper);
        power(helper, 256, 256, 128);
        IItemHandler divertor = items(helper, DIVERTOR);
        helper.assertTrue(divertor.insertItem(0, CFItems.REACTOR_LINING.asStack(2), false).isEmpty(), "Divertor should take lining");
        helper.assertTrue(divertor.extractItem(0, 1, true).isEmpty(), "Fresh lining should stay in the divertor");
        helper.startSequence()
                .thenWaitUntil(() -> {
                    refuel(helper);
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
        helper.setBlock(divertorPos, CFBlocks.DIVERTOR.get());

        DivertorBlockEntity divertor = helper.getBlockEntity(divertorPos);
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

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void sheetsMakeLining(GameTestHelper helper) {
        BlockPos basin = new BlockPos(1, 1, 1);
        BlockPos press = basin.above(2);
        helper.setBlock(basin, AllBlocks.BASIN.get());
        helper.setBlock(press, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        motor(helper, press.east(), Direction.WEST, 128);
        IItemHandler items = items(helper, basin);
        ItemHandlerHelper.insertItem(items, AllItems.IRON_SHEET.asStack(2), false);
        ItemHandlerHelper.insertItem(items, AllItems.STURDY_SHEET.asStack(), false);
        helper.succeedWhen(() -> {
            int count = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                if (CFItems.REACTOR_LINING.isIn(items.getStackInSlot(i)))
                    count += items.getStackInSlot(i).getCount();
            }
            helper.assertTrue(count == 2, "Expected 2 plates, got " + count);
        });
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

    /** Tops up the injector. */
    private static void refuel(GameTestHelper helper) {
        IFluidHandler tanks = fluids(helper, INJECTOR, Direction.UP);
        tanks.fill(CFFluids.stack(CFFluids.DEUTERIUM, 1000), FluidAction.EXECUTE);
        tanks.fill(CFFluids.stack(CFFluids.TRITIUM, 1000), FluidAction.EXECUTE);
    }

    /** Spins the parts with creative motors, at these speeds and fills the injector. */
    private static void power(GameTestHelper helper, int coils, int heater, int injector) {
        for (BlockPos coil : COILS)
            addMotor(helper, coil, coils);
        addMotor(helper, HEATER, heater);
        addMotor(helper, INJECTOR, injector);

        IFluidHandler tanks = fluids(helper, INJECTOR, Direction.UP);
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
    private static int totalTritium(GameTestHelper helper) {
        int sum = amount(fluids(helper, INJECTOR, Direction.UP), CFFluids.TRITIUM.getSource());
        for (BlockPos blanket : BLANKETS)
            sum += amount(fluids(helper, blanket, Direction.UP), CFFluids.TRITIUM.getSource());
        return sum;
    }

    /** Mixer above a basin and a burner, the way a player would build it. */
    private static IFluidHandler mixer(GameTestHelper helper, HeatLevel heat, FluidStack fluid, ItemStack item) {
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
        if (!item.isEmpty())
            helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(basin), null)
                    .insertItem(0, item, false);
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
        ReactorControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER);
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
