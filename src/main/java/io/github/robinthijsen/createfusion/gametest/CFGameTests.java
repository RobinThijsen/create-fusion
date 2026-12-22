package io.github.robinthijsen.createfusion.gametest;

import java.util.List;

import com.simibubi.create.AllBlocks;
import com.tterrag.registrate.util.entry.BlockEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(CreateFusion.ID)
@PrefixGameTestTemplate(false)
public class CFGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    private static final List<BlockEntry<Block>> REACTOR_PARTS = List.of(
            CFBlocks.REACTOR_CONTROLLER, CFBlocks.REACTOR_WALL, CFBlocks.MAGNETIC_COIL, CFBlocks.FUEL_INJECTOR);

    @GameTest(template = "empty")
    public static void createIsLoaded(GameTestHelper helper) {
        helper.setBlock(CENTER, AllBlocks.SHAFT.get());
        helper.assertBlockPresent(AllBlocks.SHAFT.get(), CENTER);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reactorPartsDropThemselves(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        for (BlockEntry<Block> part : REACTOR_PARTS) {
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
}
