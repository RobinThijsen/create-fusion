package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * Structural blocks of the tokamak. They have no behaviour yet: the multiblock
 * and the plasma simulation come with 0.2.
 */
public class CFBlocks {
    public static final BlockEntry<Block> REACTOR_CONTROLLER =
            reactorPart("reactor_controller", MapColor.COLOR_CYAN).register();

    public static final BlockEntry<Block> REACTOR_WALL =
            reactorPart("reactor_wall", MapColor.METAL).register();

    public static final BlockEntry<Block> MAGNETIC_COIL =
            reactorPart("magnetic_coil", MapColor.COLOR_ORANGE).register();

    public static final BlockEntry<Block> FUEL_INJECTOR =
            reactorPart("fuel_injector", MapColor.COLOR_PURPLE).register();

    /** Heavy metal block, mined with an iron pickaxe, dropping itself. */
    private static BlockBuilder<Block, ?> reactorPart(String name, MapColor color) {
        return REGISTRATE.block(name, Block::new)
                .properties(p -> p.mapColor(color)
                        .strength(5.0F, 6.0F)
                        .sound(SoundType.NETHERITE_BLOCK)
                        .requiresCorrectToolForDrops())
                .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
                .simpleItem();
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
