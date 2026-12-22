package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.providers.ProviderType;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

public class CFTags {
    /** Blocks accepted as the shell of a reactor: reactor walls and any full glass block. */
    public static final TagKey<Block> REACTOR_CASING =
            TagKey.create(Registries.BLOCK, CreateFusion.id("reactor_casing"));

    public static void register() {
        REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS,
                tags -> tags.addTag(REACTOR_CASING).addTag(Tags.Blocks.GLASS_BLOCKS));
    }
}
