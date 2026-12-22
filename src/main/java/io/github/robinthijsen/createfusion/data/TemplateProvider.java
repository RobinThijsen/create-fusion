package io.github.robinthijsen.createfusion.data;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.common.hash.Hashing;
import com.simibubi.create.AllBlocks;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import io.github.robinthijsen.createfusion.reactor.TokamakLayout;
import io.github.robinthijsen.createfusion.reactor.TokamakSize;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.PackOutput.Target;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Writes complete reactors as structures: one of each size to place with a command, and one for the Ponder scenes. */
public class TemplateProvider implements DataProvider {
    /** Position of the center of the reactor in the Ponder structure. */
    public static final BlockPos PONDER_CENTER = new BlockPos(10, 6, 10);
    public static final int PONDER_SIZE = 21;

    private final PackOutput output;

    public TemplateProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (TokamakSize size : TokamakSize.values()) {
            BlockPos center = new BlockPos(size.shape.reach, size.shape.height, size.shape.reach);
            Map<BlockPos, BlockState> blocks = new HashMap<>();
            new TokamakLayout(size, Direction.SOUTH).blocks.forEach((pos, state) -> blocks.put(pos.offset(center), state));
            files.add(save(cache, Target.DATA_PACK, "structure", "tokamak_" + size.id(), blocks,
                    new Vec3i(2 * center.getX() + 1, 2 * center.getY() + 1, 2 * center.getZ() + 1), size));
        }

        Map<BlockPos, BlockState> scene = new HashMap<>();
        for (int x = 0; x < PONDER_SIZE; x++) {
            for (int z = 0; z < PONDER_SIZE; z++)
                scene.put(new BlockPos(x, 0, z), ((x + z) % 2 == 0 ? Blocks.SNOW_BLOCK : Blocks.WHITE_CONCRETE).defaultBlockState());
        }
        new TokamakLayout(TokamakSize.SMALL, Direction.NORTH).blocks.forEach((pos, state) -> {
            if (state.isAir())
                return;
            BlockPos placed = pos.offset(PONDER_CENTER);
            scene.put(placed, state);
            if (state.hasProperty(FrontShaftBlock.FACING) && state.getBlock() instanceof FrontShaftBlock) {
                Direction front = state.getValue(FrontShaftBlock.FACING);
                scene.put(placed.relative(front), AllBlocks.SHAFT.getDefaultState()
                        .setValue(BlockStateProperties.AXIS, front.getAxis()));
            }
        });
        files.add(save(cache, Target.RESOURCE_PACK, "ponder", "tokamak", scene,
                new Vec3i(PONDER_SIZE, PONDER_CENTER.getY() + TokamakSize.SMALL.shape.height + 1, PONDER_SIZE), TokamakSize.SMALL));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> save(CachedOutput cache, Target target, String folder, String name,
                                      Map<BlockPos, BlockState> blocks, Vec3i size, TokamakSize reactor) {
        Path path = output.createPathProvider(target, folder).file(CreateFusion.id(name), "nbt");
        return CompletableFuture.runAsync(() -> {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                NbtIo.writeCompressed(template(target, blocks, size, reactor), bytes);
                cache.writeIfNeeded(path, bytes.toByteArray(), Hashing.sha256().hashBytes(bytes.toByteArray()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.backgroundExecutor());
    }

    private static CompoundTag template(Target target, Map<BlockPos, BlockState> blocks, Vec3i size, TokamakSize reactor) {
        List<BlockState> palette = new ArrayList<>();
        ListTag blockList = new ListTag();
        blocks.entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator
                .<BlockPos>comparingInt(Vec3i::getY).thenComparing(Vec3i::getX).thenComparing(Vec3i::getZ))).forEach(entry -> {
            BlockState state = entry.getValue();
            if (!palette.contains(state))
                palette.add(state);
            CompoundTag block = new CompoundTag();
            block.put("pos", vector(entry.getKey()));
            block.putInt("state", palette.indexOf(state));
            // Ponder needs to be told of every block entity. Elsewhere, only the controller is not left at its defaults.
            if (state.getBlock() instanceof EntityBlock entityBlock
                    && (target == Target.RESOURCE_PACK || CFBlocks.REACTOR_CONTROLLER.has(state))) {
                CompoundTag data = new CompoundTag();
                data.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE
                        .getKey(entityBlock.newBlockEntity(entry.getKey(), state).getType()).toString());
                // Setting on the front of the controller
                if (CFBlocks.REACTOR_CONTROLLER.has(state))
                    data.putInt("ScrollValue", reactor.ordinal());
                block.put("nbt", data);
            }
            blockList.add(block);
        });
        ListTag paletteList = new ListTag();
        palette.forEach(state -> paletteList.add(NbtUtils.writeBlockState(state)));

        CompoundTag tag = new CompoundTag();
        tag.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        tag.put("size", vector(size));
        tag.put("palette", paletteList);
        tag.put("blocks", blockList);
        tag.put("entities", new ListTag());
        return tag;
    }

    private static ListTag vector(Vec3i vector) {
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(vector.getX()));
        list.add(IntTag.valueOf(vector.getY()));
        list.add(IntTag.valueOf(vector.getZ()));
        return list;
    }

    @Override
    public String getName() {
        return "Create: Fusion structures";
    }
}
