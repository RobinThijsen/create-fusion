package io.github.robinthijsen.createfusion.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tterrag.registrate.util.entry.BlockEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.FusionTurbineBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity.Status;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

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
    private static final List<BlockPos> COILS = List.of(
            new BlockPos(0, 2, 2), new BlockPos(0, 2, 4), new BlockPos(6, 2, 2), new BlockPos(6, 2, 4));

    @GameTest(template = "empty")
    public static void reactorPartsDropThemselves(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<BlockEntry<?>> parts = List.of(CFBlocks.REACTOR_CONTROLLER, CFBlocks.REACTOR_WALL, CFBlocks.MAGNETIC_COIL,
                CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.FUSION_TURBINE);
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
        // The turbine turns whatever is attached to it
        BlockPos shaft = TURBINE.south();
        helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));

        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, Status.BURNING))
                .thenIdle(400)
                .thenExecute(() -> helper.setBlock(HEATER.north(), Blocks.AIR))
                .thenIdle(1200)
                .thenExecute(() -> {
                    assertStatus(helper, Status.BURNING);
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

    /** Spins the parts with creative motors, at these speeds, and fills the injector. */
    private static void power(GameTestHelper helper, int coils, int heater, int injector) {
        for (BlockPos coil : COILS)
            addMotor(helper, coil, coils);
        addMotor(helper, HEATER, heater);
        addMotor(helper, INJECTOR, injector);

        IItemHandler inventory = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(INJECTOR), Direction.UP);
        helper.assertTrue(inventory != null
                && inventory.insertItem(0, CFItems.FUEL_CAPSULE.asStack(64), false).isEmpty()
                && !inventory.insertItem(0, new ItemStack(Items.DIRT), true).isEmpty(),
                "Injector should take fuel capsules, and nothing else");
    }

    private static void addMotor(GameTestHelper helper, BlockPos part, int speed) {
        Direction outward = helper.getBlockState(part).getValue(BlockStateProperties.FACING);
        BlockPos pos = part.relative(outward);
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, outward.getOpposite()));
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
