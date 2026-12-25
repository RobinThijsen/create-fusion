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

import org.jetbrains.annotations.Nullable;

import com.google.common.hash.Hashing;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.display.FlapDisplayBlock;

import io.github.robinthijsen.createfusion.cold.CryostatBlock;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import io.github.robinthijsen.createfusion.reactor.TokamakLayout;
import io.github.robinthijsen.createfusion.reactor.TokamakSize;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.steam.HeatExchangerBlockEntity;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Writes complete reactors as structures: one of each size to place with a command, two with
 * their whole power plant, the same with a control room, and one for the Ponder scenes.
 */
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
                    new Vec3i(2 * center.getX() + 1, 2 * center.getY() + 1, 2 * center.getZ() + 1), size, Map.of()));
        }

        files.add(powerPlant(cache, false));
        files.add(powerPlant(cache, true));
        files.add(controlRoom(cache));
        files.add(twinControlRoom(cache));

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
                new Vec3i(PONDER_SIZE, PONDER_CENTER.getY() + TokamakSize.SMALL.shape.height + 1, PONDER_SIZE), TokamakSize.SMALL, Map.of()));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    /**
     * A small reactor with all that it takes to make rotation: water goes from its walls to the heat
     * exchangers under a boiler, and back. With superconducting magnets, there is a loop of helium as well, and twice the
     * power. Creative motors and tanks only stand for the rest of a factory.
     */
    private CompletableFuture<?> powerPlant(CachedOutput cache, boolean superconducting) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        Map<BlockPos, CompoundTag> settings = new HashMap<>();
        powerPlant(blocks, settings, superconducting);
        return save(cache, superconducting ? "superconducting_power_plant" : "power_plant", blocks, settings,
                new BlockPos(9, 5, 14), new Vec3i(19, 11, 24));
    }

    /** With the center of the reactor at the origin, and its controller to the south. */
    private static void powerPlant(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, boolean superconducting) {
        TokamakLayout layout = new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH);
        layout.blocks.forEach((pos, state) -> blocks.put(pos, superconducting ? superconducting(state) : state));
        layout.blocks.forEach((pos, state) -> {
            if (!(state.getBlock() instanceof FrontShaftBlock))
                return;
            Direction front = state.getValue(FrontShaftBlock.FACING);
            motor(blocks, settings, pos.relative(front), front.getOpposite(), CFBlocks.FUEL_INJECTOR.has(state) && !superconducting ? 144 : 256);
        });
        CompoundTag water = new CompoundTag();
        water.putInt("WaterInWalls", 8000);
        settings.put(layout.controller, water);

        // Two pairs of pumps against the walls, each with a cogwheel in the middle: water below, fuel above
        for (int y : new int[] {-1, 1}) {
            blocks.put(new BlockPos(0, y, -8), AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            motor(blocks, settings, new BlockPos(0, y, -9), Direction.SOUTH, superconducting ? 256 : 128);
            for (int x : new int[] {-1, 1}) {
                boolean out = y == -1 && x == -1;
                blocks.put(new BlockPos(x, y, -8), AllBlocks.MECHANICAL_PUMP.getDefaultState()
                        .setValue(BlockStateProperties.FACING, out ? Direction.NORTH : Direction.SOUTH));
            }
        }
        source(blocks, settings, new BlockPos(-1, 1, -9), CFFluids.DEUTERIUM.getSource());
        source(blocks, settings, new BlockPos(1, 1, -9), CFFluids.TRITIUM.getSource());

        tower(blocks, settings, superconducting ? 3 : 2);
        pipe(blocks, new BlockPos(-1, -1, -8), new BlockPos(-1, -1, -10), new BlockPos(-1, -5, -10), new BlockPos(-1, -5, -12));
        pipe(blocks, new BlockPos(1, -1, -8), new BlockPos(1, -1, -11), new BlockPos(1, -5, -11), new BlockPos(1, -5, -13), new BlockPos(0, -5, -13));

        if (superconducting)
            coldLoop(blocks, settings);
    }

    /** Saves blocks that are around the origin, which goes to the given place. */
    private CompletableFuture<?> save(CachedOutput cache, String name, Map<BlockPos, BlockState> blocks,
                                      Map<BlockPos, CompoundTag> settings, BlockPos origin, Vec3i size) {
        Map<BlockPos, BlockState> placed = new HashMap<>();
        Map<BlockPos, CompoundTag> placedSettings = new HashMap<>();
        move(blocks, settings, placed, placedSettings, origin);
        return save(cache, Target.DATA_PACK, "structure", name, placed, size, TokamakSize.SMALL, placedSettings);
    }

    private static void move(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, Map<BlockPos, BlockState> toBlocks,
                             Map<BlockPos, CompoundTag> toSettings, BlockPos offset) {
        blocks.forEach((pos, state) -> toBlocks.put(pos.offset(offset), state));
        settings.forEach((pos, tag) -> toSettings.put(pos.offset(offset), tag));
    }

    /** One power plant, seen from two stations: everything about it on the left, a few values as large gauges on the right. */
    private CompletableFuture<?> controlRoom(CachedOutput cache) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        Map<BlockPos, CompoundTag> settings = new HashMap<>();
        powerPlant(blocks, settings, false);
        room(blocks);
        BlockPos controller = new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH).controller;
        station(blocks, settings, -4, controller, true);
        station(blocks, settings, 4, controller, false);
        return save(cache, "control_room", blocks, settings, new BlockPos(9, 5, 14), new Vec3i(19, 11, 14 + ROOM + 9));
    }

    /** Two power plants run from the same room. The one on the right has superconducting magnets. */
    private CompletableFuture<?> twinControlRoom(CachedOutput cache) {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        Map<BlockPos, CompoundTag> settings = new HashMap<>();
        room(blocks);
        BlockPos controller = new TokamakLayout(TokamakSize.SMALL, Direction.SOUTH).controller;
        for (int side : new int[] {-1, 1}) {
            Map<BlockPos, BlockState> plant = new HashMap<>();
            Map<BlockPos, CompoundTag> plantSettings = new HashMap<>();
            powerPlant(plant, plantSettings, side == 1);
            // Seen from the desks, which face the reactors
            BlockPos center = new BlockPos(10 * side, 0, 0);
            move(plant, plantSettings, blocks, settings, center);
            station(blocks, settings, 4 * side, controller.offset(center), true);
        }
        return save(cache, "twin_control_room", blocks, settings, new BlockPos(19, 5, 14), new Vec3i(39, 11, 14 + ROOM + 9));
    }

    /** Where the front wall of the control room is, from the center of the reactor. */
    private static final int ROOM = 18;
    private static final int ROOM_FLOOR = -5;

    /** Large windows on the reactors, and the way in at the back. */
    private static void room(Map<BlockPos, BlockState> blocks) {
        BlockState wall = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        for (int x = -8; x <= 8; x++) {
            for (int z = ROOM; z <= ROOM + 7; z++) {
                for (int y = ROOM_FLOOR; y <= 3; y++) {
                    boolean front = z == ROOM;
                    BlockState state = y == ROOM_FLOOR ? Blocks.POLISHED_ANDESITE.defaultBlockState() : wall;
                    if (y == 3 && Math.abs(x) % 4 == 0 && z == ROOM + 3)
                        state = Blocks.SEA_LANTERN.defaultBlockState();
                    else if (y > ROOM_FLOOR && y < 3 && Math.abs(x) < 8 && z < ROOM + 7) {
                        if (!front)
                            state = Blocks.AIR.defaultBlockState();
                        else if (y == ROOM_FLOOR + 2 || y == ROOM_FLOOR + 3)
                            state = Blocks.GLASS.defaultBlockState();
                    }
                    blocks.put(new BlockPos(x, y, z), state);
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 1; y <= 3; y++)
                blocks.put(new BlockPos(x, ROOM_FLOOR + y, ROOM + 7), Blocks.AIR.defaultBlockState());
            blocks.put(new BlockPos(x, ROOM_FLOOR, ROOM + 8), Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
    }

    /** Two desks, an emergency stop on their right, and a display board above, which display links under the desks write on. */
    private static void station(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, int x, BlockPos controller,
                                boolean summary) {
        BlockPos desk = new BlockPos(x, ROOM_FLOOR + 1, ROOM + 1);
        for (BlockPos pos : new BlockPos[] {desk.west(), desk}) {
            blocks.put(pos, CFBlocks.CONTROL_DESK.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            CompoundTag tag = new CompoundTag();
            tag.put("TargetOffset", NbtUtils.writeBlockPos(controller.subtract(pos)));
            settings.put(pos, tag);
        }
        blocks.put(desk.east(), Blocks.RED_CONCRETE.defaultBlockState());
        blocks.put(desk.east().south(), Blocks.LEVER.defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));

        BlockPos board = new BlockPos(x, 0, ROOM);
        for (int column = x < 0 ? -3 : -2; column <= (x < 0 ? 2 : 3); column++) {
            for (int row = 0; row <= 2; row++)
                blocks.put(board.offset(column, row, 0), AllBlocks.DISPLAY_BOARD.getDefaultState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                        .setValue(FlapDisplayBlock.UP, row < 2).setValue(FlapDisplayBlock.DOWN, row > 0));
        }
        // Boards turn like cogwheels: this one is next to it, on the side of the middle of the room
        BlockPos cogwheel = board.offset(x < 0 ? 3 : -3, 1, 0);
        blocks.put(cogwheel, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        motor(blocks, settings, cogwheel.north(), Direction.SOUTH, 64);

        BlockPos top = board.above(2);
        if (summary) {
            link(blocks, settings, desk.below(), Direction.DOWN, top, 0, "reactor_summary", null);
            return;
        }
        link(blocks, settings, desk.below(), Direction.DOWN, top, 0, "reactor_pressure", "Pressure");
        link(blocks, settings, desk.west().below(), Direction.DOWN, top, 2, "reactor_power", "Power");
        link(blocks, settings, desk.west(2), Direction.WEST, top, 4, "reactor_temperature", "Plasma");
    }

    /** Facing away from what it reads. Percentages are shown as bars. */
    private static void link(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, BlockPos pos, Direction facing,
                             BlockPos board, int line, String source, @Nullable String label) {
        blocks.put(pos, AllBlocks.DISPLAY_LINK.getDefaultState().setValue(BlockStateProperties.FACING, facing));
        CompoundTag config = new CompoundTag();
        config.putString("Id", CreateFusion.id(source).toString());
        config.putInt("Mode", 1);
        if (label != null)
            config.putString("Label", label);
        CompoundTag tag = new CompoundTag();
        tag.put("TargetOffset", NbtUtils.writeBlockPos(board.subtract(pos)));
        tag.putInt("TargetLine", line);
        tag.put("Source", config);
        settings.put(pos, tag);
    }

    /**
     * Heat exchangers, a boiler and its pumps, a turbine as wide as it, and its shaft. The front right corner of the
     * exchangers is always at the same place, for the pipes.
     */
    private static void tower(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, int width) {
        BlockPos corner = new BlockPos(1 - width, -5, -11 - width);
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                BlockPos exchanger = corner.offset(x, 0, z);
                blocks.put(exchanger, CFBlocks.HEAT_EXCHANGER.getDefaultState());
                for (int y = 1; y <= HeatExchangerBlockEntity.TANK_BLOCKS; y++)
                    blocks.put(exchanger.above(y), AllBlocks.FLUID_TANK.getDefaultState());
                blocks.put(exchanger.above(HeatExchangerBlockEntity.TANK_BLOCKS + 1), CFBlocks.FUSION_TURBINE.getDefaultState());
            }
        }
        BlockPos middle = corner.offset(width / 2, HeatExchangerBlockEntity.TANK_BLOCKS + 2, width / 2);
        // The boiler uses up its own water
        BlockPos cogwheel = new BlockPos(1, -2, -12);
        blocks.put(cogwheel, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        motor(blocks, settings, cogwheel.east(), Direction.WEST, 256);
        for (BlockPos pump : new BlockPos[] {cogwheel.above(), cogwheel.below()}) {
            blocks.put(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, Direction.WEST));
            source(blocks, settings, pump.east(), Fluids.WATER);
        }
        blocks.put(middle, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
    }

    /** Liquid helium goes from the cryostat to one of the coils, and comes back as gas from another one. */
    private static void coldLoop(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings) {
        BlockPos cryostat = new BlockPos(4, -5, -12);
        BlockPos liquefier = new BlockPos(5, -4, -12);
        blocks.put(cryostat, CFBlocks.CRYOSTAT.getDefaultState());
        blocks.put(cryostat.east(), CFBlocks.CRYOSTAT.getDefaultState().setValue(CryostatBlock.HATCH, false));
        blocks.put(liquefier, CFBlocks.HELIUM_LIQUEFIER.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        motor(blocks, settings, liquefier.east(), Direction.WEST, 256);
        CompoundTag helium = new CompoundTag();
        helium.putInt("Amount", 1000);
        settings.put(cryostat, helium);

        BlockPos in = new BlockPos(3, -2, -10);
        BlockPos out = new BlockPos(5, -2, -9);
        pump(blocks, settings, in, Direction.SOUTH, in.west());
        pump(blocks, settings, out, Direction.NORTH, out.east());
        pipe(blocks, cryostat, new BlockPos(4, -5, -11), new BlockPos(4, -2, -11), new BlockPos(3, -2, -11), in);
        pipe(blocks, out, new BlockPos(5, -2, -12), liquefier);
    }

    /** Pump along the Z axis, with the cogwheel and the motor that drive it. */
    private static void pump(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, BlockPos pos,
                             Direction facing, BlockPos cogwheel) {
        blocks.put(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING, facing));
        blocks.put(cogwheel, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        motor(blocks, settings, cogwheel.north(), Direction.SOUTH, 32);
    }

    private static BlockState superconducting(BlockState state) {
        if (CFBlocks.TOROIDAL_COIL.has(state))
            return CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.get().withPropertiesOf(state);
        if (CFBlocks.POLOIDAL_COIL.has(state))
            return CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL.get().withPropertiesOf(state);
        return CFBlocks.SOLENOID.has(state) ? CFBlocks.SUPERCONDUCTING_SOLENOID.get().withPropertiesOf(state) : state;
    }

    private static void motor(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, BlockPos pos,
                              Direction facing, int speed) {
        blocks.put(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing));
        CompoundTag tag = new CompoundTag();
        tag.putInt("ScrollValue", speed);
        settings.put(pos, tag);
    }

    private static void source(Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> settings, BlockPos pos, Fluid fluid) {
        blocks.put(pos, AllBlocks.CREATIVE_FLUID_TANK.getDefaultState());
        CompoundTag stack = new CompoundTag();
        stack.putString("id", BuiltInRegistries.FLUID.getKey(fluid).toString());
        stack.putInt("amount", 8000);
        CompoundTag content = new CompoundTag();
        content.put("Fluid", stack);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Size", 1);
        tag.putInt("Height", 1);
        tag.put("TankContent", content);
        settings.put(pos, tag);
    }

    /**
     * Pipes in straight lines from one corner to the next. The first and last positions are what they connect.
     * Straight parts are made of glass, which never connects to what it goes past.
     */
    private static void pipe(Map<BlockPos, BlockState> blocks, BlockPos... corners) {
        List<BlockPos> path = new ArrayList<>(List.of(corners[0]));
        for (int i = 1; i < corners.length; i++) {
            Vec3i way = corners[i].subtract(corners[i - 1]);
            Direction side = Direction.getNearest(way.getX(), way.getY(), way.getZ());
            while (!path.getLast().equals(corners[i]))
                path.add(path.getLast().relative(side));
        }
        for (int i = 1; i < path.size() - 1; i++) {
            Vec3i way = path.get(i + 1).subtract(path.get(i - 1));
            Direction.Axis axis = Direction.getNearest(way.getX(), way.getY(), way.getZ()).getAxis();
            if (way.distManhattan(Vec3i.ZERO) == 2 && Math.abs(way.get(axis)) == 2) {
                blocks.put(path.get(i), AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue(BlockStateProperties.AXIS, axis));
                continue;
            }
            BlockState state = AllBlocks.FLUID_PIPE.getDefaultState();
            for (Direction side : Direction.values()) {
                BlockPos next = path.get(i).relative(side);
                state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side),
                        next.equals(path.get(i - 1)) || next.equals(path.get(i + 1)));
            }
            blocks.put(path.get(i), state);
        }
    }

    private CompletableFuture<?> save(CachedOutput cache, Target target, String folder, String name,
                                      Map<BlockPos, BlockState> blocks, Vec3i size, TokamakSize reactor,
                                      Map<BlockPos, CompoundTag> settings) {
        Path path = output.createPathProvider(target, folder).file(CreateFusion.id(name), "nbt");
        return CompletableFuture.runAsync(() -> {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                NbtIo.writeCompressed(template(target, blocks, size, reactor, settings), bytes);
                cache.writeIfNeeded(path, bytes.toByteArray(), Hashing.sha256().hashBytes(bytes.toByteArray()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.backgroundExecutor());
    }

    private static CompoundTag template(Target target, Map<BlockPos, BlockState> blocks, Vec3i size, TokamakSize reactor,
                                        Map<BlockPos, CompoundTag> settings) {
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
            // Ponder needs to be told of every block entity. Elsewhere, most of them are left at their defaults.
            if (state.getBlock() instanceof EntityBlock entityBlock
                    && (target == Target.RESOURCE_PACK || CFBlocks.REACTOR_CONTROLLER.has(state)
                    || settings.containsKey(entry.getKey()))) {
                CompoundTag data = settings.getOrDefault(entry.getKey(), new CompoundTag()).copy();
                // Structures do without, and some block entities of Create need a config that is not there yet
                if (target == Target.RESOURCE_PACK || CFBlocks.REACTOR_CONTROLLER.has(state))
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
