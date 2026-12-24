package io.github.robinthijsen.createfusion.client;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import com.tterrag.registrate.util.entry.BlockEntry;

import io.github.robinthijsen.createfusion.cold.CryostatBlock;
import io.github.robinthijsen.createfusion.cold.CryostatBlockEntity;
import io.github.robinthijsen.createfusion.data.TemplateProvider;
import io.github.robinthijsen.createfusion.reactor.BreedingBlanketBlock;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import io.github.robinthijsen.createfusion.reactor.PlasmaModel;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.TokamakLayout;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Cell;
import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import io.github.robinthijsen.createfusion.reactor.TokamakSize;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The texts are exported to en_us.json by the data generator. Keep fr_fr.json in step. */
public class CFPonderScenes {
    private static final TokamakShape SHAPE = TokamakSize.SMALL.shape;
    private static final BlockPos CENTER = TemplateProvider.PONDER_CENTER;
    private static final int SIZE = TemplateProvider.PONDER_SIZE;

    /** The reactor of the "tokamak" structure, whose controller faces north. The viewer is to the north-west. */
    private static class Reactor {
        final SceneBuildingUtil util;
        final TokamakLayout layout = new TokamakLayout(TokamakSize.SMALL, Direction.NORTH);
        final BlockPos controller = CENTER.offset(layout.controller);

        Reactor(SceneBuildingUtil util) {
            this.util = util;
        }

        Selection cells(Predicate<Cell> filter) {
            Selection selection = null;
            for (Cell cell : SHAPE.cells) {
                if (cell.part() == Part.CHAMBER || !filter.test(cell))
                    continue;
                Selection position = util.select().position(at(cell));
                selection = selection == null ? position : selection.add(position);
            }
            return selection;
        }

        Selection part(Part... parts) {
            return cells(cell -> List.of(parts).contains(cell.part()));
        }

        /** The same without the quarter in front of the viewer, to see the inside. */
        Selection cut(Part... parts) {
            return cells(cell -> List.of(parts).contains(cell.part()) && !isInFront(cell));
        }

        static boolean isInFront(Cell cell) {
            return cell.x() < 0 && cell.z() < 0;
        }

        static BlockPos at(Cell cell) {
            return CENTER.offset(cell.x(), cell.y(), cell.z());
        }

        /** Lifted out of the way when a scene is about the belt, which they hide. */
        Selection upperCoils() {
            return cells(cell -> cell.part() == Part.POLOIDAL_COIL && cell.y() > 0);
        }

        /** The one of these machines that shows best. */
        BlockPos machine(BlockEntry<?> block) {
            return layout.find(block).stream()
                    .filter(pos -> pos.getX() < 0 || pos.getZ() < 0)
                    .min(Comparator.comparingInt(pos -> pos.getX() + pos.getZ()))
                    .map(CENTER::offset)
                    .orElseThrow();
        }

        /** These machines and their shafts. */
        Selection machines(BlockEntry<?>... blocks) {
            Selection selection = null;
            for (BlockEntry<?> block : blocks) {
                for (BlockPos pos : layout.find(block)) {
                    Selection machine = util.select().position(CENTER.offset(pos));
                    BlockState state = layout.blocks.get(pos);
                    if (state.hasProperty(FrontShaftBlock.FACING))
                        machine = machine.add(util.select().position(
                                CENTER.offset(pos).relative(state.getValue(FrontShaftBlock.FACING))));
                    selection = selection == null ? machine : selection.add(machine);
                }
            }
            return selection;
        }

        Selection allMachines() {
            return machines(CFBlocks.VACUUM_PUMP, CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR,
                    CFBlocks.MAGNETIC_COIL, CFBlocks.BLANKET_PORT, CFBlocks.DIVERTOR_PORT);
        }

        /** A wall that the coils do not hide, for the water. */
        BlockPos wall() {
            return CENTER.offset(-2, 0, -7);
        }

        Direction side(BlockPos pos) {
            return pos.getX() - CENTER.getX() < pos.getZ() - CENTER.getZ() ? Direction.WEST : Direction.NORTH;
        }

        /** Where to point at. Coils often hide the machines, but not their shafts. */
        Vec3 face(BlockPos pos) {
            BlockState state = layout.blocks.get(pos.subtract(CENTER));
            if (state != null && state.getBlock() instanceof FrontShaftBlock) {
                Direction front = state.getValue(FrontShaftBlock.FACING);
                return util.vector().blockSurface(pos.relative(front), front);
            }
            return util.vector().blockSurface(pos, side(pos));
        }
    }

    private static CreateSceneBuilder tokamak(SceneBuilder builder, String id, String title) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, SIZE);
        scene.scaleSceneView(0.42F);
        scene.setSceneOffsetY(-3);
        scene.showBasePlate();
        scene.idle(10);
        return scene;
    }

    private static void say(CreateSceneBuilder scene, Vec3 where, int ticks, String text) {
        scene.overlay().showText(ticks).text(text).attachKeyFrame().placeNearTarget().pointAt(where);
        scene.idle(ticks + 10);
    }

    /** Same thing, with a frame around what it is about. */
    private static void show(CreateSceneBuilder scene, Selection what, Vec3 where, int ticks, String text) {
        scene.overlay().showOutlineWithText(what, ticks).text(text).attachKeyFrame().placeNearTarget().pointAt(where);
        scene.idle(ticks + 10);
    }

    /** Where the cut shows the inside of the ring, from the middle of the plasma. */
    private static Vec3 cutFace(double across, double up) {
        return new Vec3(CENTER.getX() + 0.5 - SHAPE.majorRadius + across, CENTER.getY() + 0.5 + up, CENTER.getZ());
    }

    public static void parts(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = tokamak(builder, "tokamak_parts", "What a tokamak is made of");
        Reactor reactor = new Reactor(util);

        scene.world().showSection(reactor.cut(Part.VESSEL, Part.BELT), Direction.DOWN);
        scene.idle(20);
        say(scene, cutFace(-2, 1), 80, "A tokamak is a hollow ring, the vacuum vessel. A quarter is left out here to show the inside");
        scene.world().showSection(reactor.cut(Part.BLANKET), Direction.DOWN);
        scene.idle(15);
        say(scene, cutFace(-1, 0), 80, "The breeding blanket lines it. Hit by the neutrons of the plasma, it makes tritium out of lithium");
        scene.world().showSection(reactor.cut(Part.DIVERTOR), Direction.UP);
        scene.idle(15);
        say(scene, cutFace(0, -2), 80, "At the bottom, the divertor takes the heat and the particles that the plasma sheds");
        scene.world().showSection(reactor.cut(Part.TOROIDAL_COIL), Direction.DOWN);
        scene.idle(15);
        say(scene, util.vector().topOf(CENTER.offset(5, 4, -2)), 80, "Toroidal coils stand around the ring. They make the main magnetic field, which holds the plasma");
        scene.world().showSection(reactor.cut(Part.POLOIDAL_COIL), Direction.DOWN);
        scene.idle(15);
        say(scene, util.vector().topOf(CENTER.offset(5, 5, 0)), 80, "Poloidal coils lie flat. They shape the plasma and keep it from drifting");
        scene.world().showSection(reactor.part(Part.SOLENOID), Direction.DOWN);
        scene.idle(15);
        say(scene, util.vector().topOf(CENTER.offset(0, 4, 0)), 80, "The central solenoid starts the current that runs through the plasma");
        plasma(scene, reactor, 1, 1, false);
        scene.idle(20);
        say(scene, cutFace(0, 0), 90, "The plasma floats in the middle at 150 million degrees, and touches nothing");
        show(scene, reactor.cells(cell -> cell.part() == Part.BELT && !Reactor.isInFront(cell)),
                reactor.face(reactor.controller), 90,
                "Machines go on the belt, halfway up and between the coils. They are the only parts that need shafts, pipes or belts");
        scene.markAsFinished();
    }

    public static void building(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = tokamak(builder, "tokamak_building", "Building a tokamak");
        Reactor reactor = new Reactor(util);
        BlockState wall = CFBlocks.TUNGSTEN_CASING.getDefaultState();
        Selection machines = null;
        for (BlockPos pos : reactor.layout.blocks.keySet()) {
            Cell cell = SHAPE.at(pos.getX(), pos.getY(), pos.getZ());
            if (cell.part() == Part.BELT && !pos.equals(reactor.layout.controller)) {
                Selection position = util.select().position(CENTER.offset(pos));
                machines = machines == null ? position : machines.add(position);
            }
        }
        // Machines and windows come later
        scene.world().setBlocks(machines, wall, false);
        scene.world().modifyBlocks(reactor.part(Part.BLANKET), state -> state.setValue(BreedingBlanketBlock.OPEN, false), false);

        BlockPos controller = reactor.controller;
        scene.world().showSection(util.select().position(controller), Direction.DOWN);
        scene.idle(15);
        say(scene, reactor.face(controller), 90, "Start with the controller. It sits halfway up: 5 blocks above the ground for a small tokamak");
        scene.overlay().showCenteredScrollInput(controller, Direction.NORTH, 80);
        say(scene, reactor.face(controller), 80, "Hold right-click on its front to pick a size. Bigger reactors give much more power, and need more machines");
        scene.overlay().showControls(reactor.face(controller), Pointing.RIGHT, 80).rightClick().withItem(AllItems.WRENCH.asStack());
        say(scene, reactor.face(controller), 90, "Then use a wrench on it. It shows what goes where, one layer at a time, and frames in red what is in the way");

        for (int y = -SHAPE.height; y <= SHAPE.height; y++) {
            int layer = y;
            scene.world().showSection(reactor.cells(cell -> cell.y() == layer && !Reactor.at(cell).equals(controller)), Direction.DOWN);
            scene.idle(12);
            if (y == -SHAPE.height)
                say(scene, util.vector().topOf(CENTER.offset(-3, y, -4)), 60, "Begin with the lowest poloidal coils...");
            if (y == -2)
                say(scene, util.vector().topOf(CENTER.offset(-4, y, -3)), 80, "...then the bottom of the vessel, and the divertor inside it");
            if (y == -1)
                say(scene, util.vector().topOf(CENTER.offset(-4, y, -3)), 80, "The space above the divertor is the plasma chamber: nothing goes there");
            if (y == 0)
                say(scene, util.vector().topOf(CENTER.offset(-3, y, -3)), 80, "Breeding blanket goes all around the chamber, between the plasma and the vessel");
        }
        say(scene, util.vector().topOf(CENTER.offset(0, 4, 0)), 80, "The goggles count what is left to place, part by part. A schematicannon can do all of this too");

        Selection upperCoils = reactor.upperCoils();
        scene.world().hideSection(upperCoils, Direction.UP);
        scene.idle(15);
        scene.world().restoreBlocks(reactor.allMachines());
        scene.world().showSection(reactor.allMachines(), Direction.DOWN);
        scene.idle(15);
        say(scene, reactor.face(controller), 80, "Machines replace the casing of the belt, up to one block above or below the controller. Their shaft faces outwards");
        point(scene, reactor, CFBlocks.MAGNETIC_COIL, "A small tokamak takes 4 coil supplies, which power every magnet...");
        point(scene, reactor, CFBlocks.PLASMA_HEATER, "...a plasma heater...");
        point(scene, reactor, CFBlocks.FUEL_INJECTOR, "...a fuel injector...");
        point(scene, reactor, CFBlocks.VACUUM_PUMP, "...a vacuum pump...");
        point(scene, reactor, CFBlocks.DIVERTOR_PORT, "...and, for divertors made of alloy, a divertor port");
        show(scene, util.select().position(reactor.wall()), util.vector().blockSurface(reactor.wall(), Direction.NORTH), 90,
                "Water needs no machine: pumps can push it into any wall, and pull it out of any other");

        BlockPos window = CENTER.offset(-3, 1, -7);
        scene.overlay().showControls(util.vector().blockSurface(window, Direction.NORTH), Pointing.DOWN, 60).rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.idle(10);
        scene.world().restoreBlocks(reactor.part(Part.BELT, Part.BLANKET));
        say(scene, util.vector().blockSurface(window, Direction.NORTH), 90, "A wrench opens windows in the vessel. The blanket behind them opens by itself");
        scene.world().showSection(upperCoils, Direction.DOWN);
        scene.idle(20);
        scene.markAsFinished();
    }

    private static void point(CreateSceneBuilder scene, Reactor reactor, BlockEntry<?> machine, String text) {
        BlockPos pos = reactor.machine(machine);
        show(scene, reactor.util.select().position(pos), reactor.face(pos), 60, text);
    }

    /** Shows the cut reactor without these parts, then adds them. */
    private static CreateSceneBuilder component(SceneBuilder builder, Reactor reactor, String id, String title, Part... parts) {
        CreateSceneBuilder scene = tokamak(builder, id, title);
        Part[] others = Arrays.stream(Part.values())
                .filter(part -> part != Part.CHAMBER && !List.of(parts).contains(part))
                .toArray(Part[]::new);
        scene.world().showSection(reactor.cut(others), Direction.DOWN);
        scene.idle(25);
        scene.world().showSection(reactor.cut(parts), Direction.DOWN);
        scene.idle(20);
        return scene;
    }

    public static void vessel(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "vessel", "The vacuum vessel", Part.VESSEL, Part.BELT);
        show(scene, reactor.cut(Part.VESSEL, Part.BELT), cutFace(-2, 0), 80,
                "Tungsten casing makes the vacuum vessel. It is one block thick, and has to be closed on all sides");
        say(scene, cutFace(-2, 1), 80, "Glass works too, and windows opened with a wrench show the plasma");
        say(scene, cutFace(-2, -1), 90, "When a plasma collapses, or burns above worn out divertors, walls on the outside are the ones that break");
        scene.markAsFinished();
    }

    public static void blanket(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "blanket", "The breeding blanket", Part.BLANKET);
        show(scene, reactor.cut(Part.BLANKET), cutFace(-1, 0), 80,
                "The blanket covers the inside of the vessel, except for the bottom. Lithium ceramic stops the neutrons there");
        BlockPos port = reactor.machine(CFBlocks.BLANKET_PORT);
        scene.world().showSection(reactor.part(Part.VESSEL, Part.BELT, Part.BLANKET, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)
                .substract(reactor.cut(Part.VESSEL, Part.BELT, Part.BLANKET, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)), Direction.SOUTH);
        scene.world().hideSection(reactor.upperCoils(), Direction.UP);
        scene.idle(20);
        scene.overlay().showControls(reactor.face(port), Pointing.RIGHT, 70).withItem(CFItems.LITHIUM_DUST.asStack());
        show(scene, util.select().position(port), reactor.face(port), 80,
                "Blanket ports on the belt connect it to the outside: lithium dust goes in, tritium comes out through pipes");
        say(scene, reactor.face(port), 80, "Three ports make as much tritium as one injector uses. Any more is a surplus");
        scene.markAsFinished();
    }

    public static void divertor(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "divertor", "The divertor", Part.DIVERTOR);
        show(scene, reactor.cut(Part.DIVERTOR), cutFace(0, -2), 90,
                "The magnets guide the edge of the plasma down to the divertor. Only tungsten can face that much heat");
        say(scene, cutFace(0, -2), 80, "It covers the bottom of the chamber, right below the plasma");
        BlockPos port = reactor.machine(CFBlocks.DIVERTOR_PORT);
        scene.world().showSection(reactor.part(Part.VESSEL, Part.BELT, Part.BLANKET, Part.DIVERTOR, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)
                .substract(reactor.cut(Part.VESSEL, Part.BELT, Part.BLANKET, Part.DIVERTOR, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)), Direction.SOUTH);
        scene.world().hideSection(reactor.upperCoils(), Direction.UP);
        scene.idle(20);
        show(scene, util.select().position(port), reactor.face(port), 80,
                "Divertors of pure tungsten last forever. Those of tungsten alloy wear out, and need a divertor port on the belt: its gauge shows how much");
        scene.overlay().showControls(reactor.face(port), Pointing.RIGHT, 80).withItem(CFItems.ALLOY_DIVERTOR_TILE.asStack());
        say(scene, reactor.face(port), 90, "Fill it with alloy divertor tiles, by hand, funnel or belt. From half wear, it uses them to repair the divertors by itself");
        say(scene, reactor.face(port), 80, "The helium that the vacuum pumps take out of the plasma also comes out here. Pipes can store it");
        scene.markAsFinished();
    }

    public static void toroidalCoils(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "toroidal_coils", "Toroidal coils", Part.TOROIDAL_COIL);
        show(scene, reactor.cut(Part.TOROIDAL_COIL), util.vector().topOf(CENTER.offset(5, 4, -2)), 90,
                "Toroidal coils go around the vessel like rings on a finger. Together, they bend the path of the plasma into a circle");
        say(scene, util.vector().topOf(CENTER.offset(5, 4, -2)), 80, "The stronger the field, the better the plasma keeps its heat, and the more pressure it can take");
        supplies(scene, reactor);
        scene.markAsFinished();
    }

    public static void poloidalCoils(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "poloidal_coils", "Poloidal coils", Part.POLOIDAL_COIL);
        show(scene, reactor.cut(Part.POLOIDAL_COIL), util.vector().topOf(CENTER.offset(5, 5, 0)), 90,
                "Poloidal coils are four large flat rings: one on top, one below, and two around");
        say(scene, util.vector().topOf(CENTER.offset(5, 5, 0)), 80, "They push the plasma from all sides, to keep it in the middle of the chamber");
        supplies(scene, reactor);
        scene.markAsFinished();
    }

    public static void solenoid(SceneBuilder builder, SceneBuildingUtil util) {
        Reactor reactor = new Reactor(util);
        CreateSceneBuilder scene = component(builder, reactor, "solenoid", "The central solenoid", Part.SOLENOID);
        Vec3 top = util.vector().topOf(CENTER.offset(0, 4, 0));
        show(scene, reactor.part(Part.SOLENOID), top, 90,
                "The solenoid stands in the hole of the ring. Its pulse starts a current in the plasma, like in a transformer");
        say(scene, top, 90, "It charges in 20 seconds with the coil supplies at full speed. Until then, neither heat nor fuel gets in");
        plasma(scene, reactor, 0.8, 0.8, false);
        say(scene, top, 80, "Each start uses the whole charge. Once the plasma is out, it has to be charged again");
        scene.markAsFinished();
    }

    private static void supplies(CreateSceneBuilder scene, Reactor reactor) {
        scene.world().showSection(reactor.part(Part.VESSEL, Part.BELT, Part.BLANKET, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)
                .substract(reactor.cut(Part.VESSEL, Part.BELT, Part.BLANKET, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL)), Direction.SOUTH);
        scene.world().hideSection(reactor.upperCoils(), Direction.UP);
        scene.world().showSection(reactor.machines(CFBlocks.MAGNETIC_COIL), Direction.SOUTH);
        scene.idle(20);
        scene.world().setKineticSpeed(reactor.machines(CFBlocks.MAGNETIC_COIL), 256);
        BlockPos supply = reactor.machine(CFBlocks.MAGNETIC_COIL);
        scene.effects().rotationSpeedIndicator(supply);
        show(scene, reactor.util.select().position(supply), reactor.face(supply), 90,
                "Coils need no shaft of their own: coil supplies on the belt power them all. Spin them as fast as possible");
    }

    public static void operation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = tokamak(builder, "tokamak_operation", "Lighting the plasma and keeping it burning");
        Reactor reactor = new Reactor(util);
        scene.world().showSection(reactor.cells(cell -> true), Direction.DOWN);
        scene.world().showSection(reactor.allMachines(), Direction.DOWN);
        scene.idle(25);
        scene.world().hideSection(reactor.upperCoils(), Direction.UP);
        scene.idle(15);

        Selection coils = reactor.machines(CFBlocks.MAGNETIC_COIL);
        BlockPos coil = reactor.machine(CFBlocks.MAGNETIC_COIL);
        scene.world().setKineticSpeed(coils, 256);
        scene.effects().rotationSpeedIndicator(coil);
        say(scene, reactor.face(coil), 90, "First spin the coil supplies, as fast as possible. They hold the plasma, and charge the solenoid in 20 seconds");

        BlockPos pump = reactor.machine(CFBlocks.VACUUM_PUMP);
        scene.world().setKineticSpeed(reactor.machines(CFBlocks.VACUUM_PUMP), 256);
        scene.effects().rotationSpeedIndicator(pump);
        say(scene, reactor.face(pump), 90, "Vacuum pumps empty the chamber meanwhile. Keep them running: they then remove the helium, the ash that smothers the plasma");

        BlockPos injector = reactor.machine(CFBlocks.FUEL_INJECTOR);
        scene.world().setKineticSpeed(reactor.machines(CFBlocks.FUEL_INJECTOR), 128);
        scene.effects().rotationSpeedIndicator(injector);
        scene.overlay().showControls(reactor.face(injector), Pointing.DOWN, 60)
                .withItem(CFFluids.TRITIUM.getBucket().map(ItemStack::new).orElse(ItemStack.EMPTY));
        say(scene, reactor.face(injector), 80, "Pump deuterium and tritium into any wall, or straight into the injector. Its speed sets the density of the fuel");

        BlockPos heater = reactor.machine(CFBlocks.PLASMA_HEATER);
        scene.world().setKineticSpeed(reactor.machines(CFBlocks.PLASMA_HEATER), 256);
        scene.effects().rotationSpeedIndicator(heater);
        plasma(scene, reactor, 0.3, 0.5, false);
        say(scene, reactor.face(heater), 80, "The heater brings the plasma to ignition, in about half a minute");

        Vec3 wall = util.vector().blockSurface(reactor.wall(), Direction.NORTH);
        plasma(scene, reactor, 0.85, 0.7, false);
        scene.world().setKineticSpeed(reactor.machines(CFBlocks.PLASMA_HEATER), 0);
        say(scene, reactor.face(heater), 70, "It then burns by itself: the heater can stop");
        scene.overlay().showControls(wall, Pointing.DOWN, 80).withItem(new ItemStack(Items.WATER_BUCKET));
        say(scene, wall, 90, "Its heat goes into the water of the walls. Pump it out to heat exchangers, and pump the water back in");
        scene.overlay().showText(100)
                .colored(PonderPalette.RED)
                .text("Without water, the walls burn and the alarm sounds, then the reactor stops by itself. Click on the controller to allow a new start, which takes a full charge")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(reactor.face(reactor.controller));
        scene.idle(110);

        plasma(scene, reactor, 1, 1, true);
        scene.overlay().showControls(reactor.face(reactor.controller), Pointing.RIGHT, 80).withItem(AllItems.GOGGLES.asStack());
        scene.overlay().showText(90)
                .colored(PonderPalette.RED)
                .text("Too much fuel, or slow coils, and the pressure passes its limit: the plasma collapses and breaks walls")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(reactor.face(reactor.controller));
        scene.idle(100);

        plasma(scene, reactor, 0, 0, false);
        scene.effects().indicateRedstone(reactor.controller);
        say(scene, reactor.face(reactor.controller), 80, "A redstone signal puts the plasma out safely, and a comparator reads its pressure");
        scene.markAsFinished();
    }

    public static void steam(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("steam", "Turning heat into rotation");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.6F);
        scene.setSceneOffsetY(-3);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos wall = new BlockPos(6, 1, 3);
        BlockPos hotPump = new BlockPos(5, 1, 3);
        BlockPos returnPump = new BlockPos(5, 1, 2);
        BlockPos tank = new BlockPos(2, 2, 2);
        BlockPos turbine = new BlockPos(2, 10, 2);
        BlockPos waterPump = new BlockPos(1, 3, 3);
        BlockPos shaft = turbine.above();
        Selection exchangers = util.select().fromTo(2, 1, 2, 3, 1, 3);
        Selection tanks = util.select().fromTo(2, 2, 2, 3, 9, 3);
        Selection turbines = util.select().fromTo(2, 10, 2, 3, 10, 3);

        scene.world().showSection(util.select().fromTo(6, 1, 1, 6, 3, 4), Direction.WEST);
        scene.idle(15);
        say(scene, util.vector().blockSurface(wall, Direction.WEST), 80, "The plasma heats the water inside the walls of the reactor");
        scene.world().showSection(util.select().fromTo(4, 1, 3, 5, 1, 3), Direction.EAST);
        scene.world().setKineticSpeed(util.select().position(hotPump), 64);
        scene.idle(15);
        say(scene, util.vector().topOf(hotPump), 80, "A pump on any wall takes the hot water out...");

        scene.world().showSection(exchangers, Direction.DOWN);
        scene.idle(15);
        show(scene, exchangers, util.vector().blockSurface(tank.below(), Direction.NORTH), 90,
                "...to heat exchangers, which take its heat. Side by side, they work as one");
        scene.world().showSection(util.select().fromTo(4, 1, 2, 5, 1, 2), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(returnPump), -64);
        scene.idle(15);
        say(scene, util.vector().topOf(returnPump), 90, "Pump the water back into any wall. The same water goes round and round: fill the walls once to begin");

        scene.world().showSection(tanks, Direction.DOWN);
        scene.idle(15);
        show(scene, tanks, util.vector().blockSurface(tank.above(3), Direction.NORTH), 80,
                "Put a fluid tank on top of them, 8 blocks high to use them fully");

        scene.world().showSection(turbines, Direction.DOWN);
        scene.idle(15);
        boil(scene, tanks, tank, 0);
        // Each block has edges on its two outer sides only
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                Direction insideX = x == 0 ? Direction.EAST : Direction.WEST;
                Direction insideZ = z == 0 ? Direction.SOUTH : Direction.NORTH;
                scene.world().modifyBlock(turbine.offset(x, 0, z), state -> state.setValue(FusionTurbineBlock.OPEN, true)
                        .setValue(FusionTurbineBlock.WALLS.get(insideX), false)
                        .setValue(FusionTurbineBlock.WALLS.get(insideZ), false), false);
            }
        }
        show(scene, turbines, util.vector().blockSurface(turbine, Direction.NORTH), 100,
                "Fusion turbines go on top: they open the roof of the tank, and turn it into a boiler. Up to 3x3 of them make a single large propeller");

        scene.world().showSection(util.select().fromTo(0, 1, 3, 1, 3, 3), Direction.EAST);
        scene.world().setKineticSpeed(util.select().position(waterPump), 160);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(waterPump), Pointing.DOWN, 80).withItem(new ItemStack(Items.WATER_BUCKET));
        say(scene, util.vector().topOf(waterPump), 100, "All of the water of the boiler turns into steam: a pump has to bring some all the time, 20 mB per tick for each exchanger");
        boil(scene, tanks, tank, 8);
        scene.overlay().showControls(util.vector().blockSurface(tank, Direction.NORTH), Pointing.RIGHT, 100).withItem(AllItems.GOGGLES.asStack());
        say(scene, util.vector().blockSurface(tank, Direction.NORTH), 110, "Goggles compare its size, water and heat, as with steam engines. The lowest of them sets the power, shown by the gauge");

        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(turbine, state -> state.setValue(FusionTurbineBlock.OUTPUT, true), false);
        scene.world().setKineticSpeed(util.select().fromTo(turbine, shaft), 64);
        scene.effects().rotationSpeedIndicator(shaft);
        say(scene, util.vector().topOf(shaft), 100, "A shaft on top takes the rotation. On a 3x3 turbine, it goes in the middle");

        show(scene, exchangers.copy().add(tanks).add(turbines), util.vector().blockSurface(turbine, Direction.NORTH), 100,
                "A small reactor feeds 4 blocks of turbine, a giant one 32. Put as many exchangers as blocks of turbine");
        scene.world().setKineticSpeed(util.select().position(returnPump), 0);
        scene.overlay().showText(100)
                .colored(PonderPalette.RED)
                .text("If the water does not come back to the reactor, the walls burn, and the controller stops it")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(wall, Direction.WEST));
        scene.idle(110);
        scene.markAsFinished();
    }

    /** The tank as a boiler, with all of its levels at this one. */
    private static void boil(CreateSceneBuilder scene, Selection tanks, BlockPos controller, int level) {
        scene.world().modifyBlocks(tanks, state -> state.setValue(FluidTankBlock.SHAPE, FluidTankBlock.Shape.PLAIN), false);
        scene.world().modifyBlockEntity(controller, FluidTankBlockEntity.class, tank -> {
            CompoundTag boiler = new CompoundTag();
            boiler.putInt("Engines", 8);
            boiler.putInt("ActiveHeat", level);
            boiler.putFloat("Supply", level * 10);
            tank.boiler.read(boiler, tank.getTotalTankSize());
            tank.setWindows(false);
        });
    }

    public static void cold(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cold", "Superconducting magnets");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.9F);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos coil = new BlockPos(6, 2, 3);
        BlockPos gasPump = new BlockPos(5, 3, 3);
        BlockPos liquefier = new BlockPos(3, 2, 3);
        BlockPos liquidPump = new BlockPos(5, 1, 3);
        Selection coils = util.select().fromTo(6, 1, 1, 6, 3, 5);
        Selection cryostats = util.select().fromTo(2, 1, 3, 3, 1, 3);
        Selection shaft = util.select().fromTo(3, 2, 1, 3, 2, 3);
        Vec3 coilFace = util.vector().blockSurface(coil, Direction.WEST);
        scene.world().modifyBlock(liquefier.below(), state -> state.setValue(CryostatBlock.HATCH, false), false);

        scene.world().setBlocks(coils, CFBlocks.TOROIDAL_COIL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z), false);
        scene.world().showSection(coils, Direction.WEST);
        scene.idle(15);
        say(scene, coilFace, 80, "Copper magnets lose power as heat, and can only hold so much pressure");
        scene.overlay().showControls(coilFace, Pointing.DOWN, 60).rightClick().withItem(CFItems.SUPERCONDUCTING_TAPE.asStack());
        scene.idle(10);
        scene.world().restoreBlocks(coils);
        say(scene, coilFace, 100, "Superconducting tape changes them in place: the coil that is clicked and all those attached to it, one tape each. All the magnets of the reactor need it");

        scene.world().showSection(util.select().fromTo(4, 3, 3, 5, 3, 3), Direction.EAST);
        scene.world().showSection(util.select().position(3, 3, 3), Direction.EAST);
        scene.world().setKineticSpeed(util.select().position(gasPump), 32);
        scene.idle(15);
        say(scene, util.vector().topOf(gasPump), 90, "They only work once they are cold. It takes helium, the ash of the plasma, which comes out of the divertor port");

        scene.world().showSection(cryostats, Direction.DOWN);
        scene.world().showSection(shaft, Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(shaft, 128);
        scene.effects().rotationSpeedIndicator(liquefier.north());
        scene.world().modifyBlockEntityNBT(cryostats, CryostatBlockEntity.class, nbt -> nbt.putFloat("Fill", 0.75F));
        say(scene, util.vector().blockSurface(liquefier, Direction.WEST), 90, "A helium liquefier makes it liquid, and drops it into the cryostat below. The faster it spins, the more it makes");

        scene.world().showSection(util.select().fromTo(4, 1, 3, 5, 1, 3), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(liquidPump), 32);
        scene.idle(15);
        say(scene, util.vector().topOf(liquidPump), 90, "A pump on any coil brings the liquid in, and another one takes the gas back to the liquefier. The same helium goes round and round");
        show(scene, coils, coilFace, 110, "After 40 seconds, the magnets are cold: they hold almost twice the pressure. Injectors can spin at full speed, for twice the power");
        scene.world().setKineticSpeed(util.select().position(liquidPump), 0);
        scene.overlay().showText(100)
                .colored(PonderPalette.RED)
                .text("If they warm up, the alarm sounds, and the controller stops the reactor")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(coilFace);
        scene.idle(110);
        scene.markAsFinished();
    }

    public static void wire(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wire", "Drawing copper wire");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos drawer = new BlockPos(2, 1, 2);
        Selection machine = util.select().fromTo(2, 1, 2, 2, 1, 4);
        Selection in = util.select().fromTo(3, 1, 2, 4, 1, 2);
        Selection out = util.select().fromTo(0, 1, 2, 1, 1, 2);
        scene.world().showSection(machine, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(util.select().fromTo(0, 1, 2, 4, 1, 4), 64);
        scene.effects().rotationSpeedIndicator(drawer.south());
        say(scene, util.vector().topOf(drawer), 80, "The wire drawer pulls copper sheets through a die. The faster it spins, the faster it works");
        scene.world().showSection(in, Direction.WEST);
        scene.idle(5);
        scene.world().showSection(out, Direction.EAST);
        scene.idle(10);
        for (int i = 0; i < 3; i++) {
            scene.world().createItemOnBelt(new BlockPos(4, 1, 2), Direction.EAST, AllItems.COPPER_SHEET.asStack());
            scene.idle(12);
        }
        say(scene, util.vector().topOf(drawer), 80, "A belt brings the sheets on one side, and another one takes the wire on the other. The way they go depends on the way the shaft turns");
        scene.overlay().showControls(util.vector().topOf(1, 1, 2), Pointing.DOWN, 80).withItem(CFItems.COPPER_WIRE.asStack());
        say(scene, util.vector().topOf(1, 1, 2), 90, "One sheet gives 8 wires, and 9 wires make a copper winding, which every magnet is made of");
        scene.markAsFinished();
    }

    public static void fuel(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fuel", "Making deuterium and tritium");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos basin = new BlockPos(1, 1, 1);
        BlockPos electrolyzer = basin.above(2);
        Selection winch = util.select().fromTo(0, 3, 1, 1, 3, 1);
        BlockPos blanket = new BlockPos(3, 1, 3);
        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(winch, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(basin, Direction.WEST), Pointing.LEFT, 60)
                .withItem(CFFluids.HEAVY_WATER.getBucket().map(ItemStack::new).orElse(ItemStack.EMPTY));
        scene.overlay().showText(70)
                .text("The electrolyzer goes above a basin of heavy water, which a heated mixer makes from water")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(electrolyzer));
        scene.idle(80);
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> be.inputTank.getCapability()
                .fill(CFFluids.stack(CFFluids.HEAVY_WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        scene.world().setKineticSpeed(winch, 64);
        scene.effects().rotationSpeedIndicator(electrolyzer);
        scene.overlay().showText(80)
                .text("Its winch lowers the electrodes, and the heavy water becomes deuterium. The faster it spins, the more it makes")
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(electrolyzer, Direction.NORTH));
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(2, 1, 3, 4, 1, 3), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("Blanket ports go on the belt of the reactor, and make tritium while the plasma burns")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(blanket, Direction.NORTH));
        scene.idle(80);
        scene.world().showSection(util.select().position(3, 2, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(3, 2, 3), Pointing.DOWN, 60)
                .withItem(CFItems.LITHIUM_DUST.asStack());
        scene.overlay().showText(70)
                .text("Supply them with lithium dust. Three ports make as much tritium as one injector uses")
                .placeNearTarget()
                .pointAt(util.vector().topOf(blanket));
        scene.idle(80);
        scene.markAsFinished();
    }

    public static void maintenance(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("maintenance", "Protecting the walls and handling waste");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85F);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos chest = new BlockPos(2, 1, 2);
        BlockPos cask = chest.above(2);
        BlockPos divertor = cask.above(2);
        scene.world().showSection(util.select().fromTo(1, 5, 2, 3, 5, 2), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("The plasma wears the reactor out. A divertor port, on its belt, shows how worn the alloy divertors are")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(divertor, Direction.NORTH));
        scene.idle(80);

        scene.world().showSection(util.select().position(divertor.above()), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(divertor.above()), Pointing.DOWN, 60)
                .withItem(CFItems.ALLOY_DIVERTOR_TILE.asStack());
        scene.overlay().showText(70)
                .text("Give it alloy divertor tiles to repair them. Without any, the walls end up ruined one after the other")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(divertor));
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(2, 3, 2, 2, 4, 2), Direction.UP);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(divertor.below(), Direction.WEST), Pointing.LEFT, 60)
                .withItem(CFItems.ACTIVATED_TILE.asStack());
        scene.overlay().showText(80)
                .colored(PonderPalette.RED)
                .text("Used tiles come out radioactive. Do not carry them: send them to a cooling cask")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(cask, Direction.NORTH));
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.UP);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(chest, Direction.WEST), Pointing.LEFT, 60)
                .withItem(CFItems.SPENT_TILE.asStack());
        scene.overlay().showText(80)
                .colored(PonderPalette.GREEN)
                .text("The cask only lets go of what has cooled down. Crushing wheels then recycle it")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(chest, Direction.NORTH));
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Sets what the renderer shows. Nothing is simulated in a scene. */
    private static void plasma(CreateSceneBuilder scene, Reactor reactor, double heat, double density,
                               boolean unstable) {
        scene.world().modifyBlockEntityNBT(reactor.util.select().position(reactor.controller), ReactorControllerBlockEntity.class, tag -> {
            tag.putDouble("Temperature", heat * PlasmaModel.PEAK_TEMPERATURE);
            tag.putDouble("Density", density);
            tag.putDouble("Confinement", 1);
            tag.putDouble("Instability", unstable ? 1 : 0);
        });
    }
}
