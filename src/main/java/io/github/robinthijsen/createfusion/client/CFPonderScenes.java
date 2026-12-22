package io.github.robinthijsen.createfusion.client;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import io.github.robinthijsen.createfusion.reactor.PlasmaModel;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/** The texts are exported to en_us.json by the data generator. Keep fr_fr.json in step. */
public class CFPonderScenes {
    // In the "tokamak" structure, whose controller faces north
    private static final BlockPos CONTROLLER = new BlockPos(4, 2, 1);
    private static final BlockPos TURBINE = new BlockPos(2, 2, 1);
    private static final BlockPos HEATER = new BlockPos(1, 2, 2);
    private static final BlockPos COIL = new BlockPos(1, 2, 4);
    private static final BlockPos INJECTOR = new BlockPos(1, 2, 6);

    public static void structure(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tokamak_structure", "Building a fusion reactor");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.75F);
        scene.showBasePlate();
        scene.idle(10);

        scene.world().showSection(util.select().fromTo(2, 1, 2, 6, 1, 6), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
                .text("A tokamak starts with a floor of 5 by 5 Reactor Walls")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(2, 1, 4));
        scene.idle(70);

        Selection core = util.select().fromTo(3, 2, 3, 5, 2, 5);
        scene.world().showSection(core, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("On top of it, a solid core of 3 by 3. The plasma goes around it: leave that space empty")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(3, 2, 4));
        scene.idle(80);

        Selection ring = ring(util);
        scene.world().showSection(ring, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("A ring closes the chamber. It holds the parts of the reactor, facing outwards")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(1, 2, 5));
        scene.idle(80);
        point(scene, util, CONTROLLER, Direction.NORTH, "The controller, in the middle of a side");
        point(scene, util, COIL, Direction.WEST, "At least 4 magnetic coils, anywhere on the ring");
        point(scene, util, HEATER, Direction.WEST, "At least one plasma heater...");
        point(scene, util, INJECTOR, Direction.WEST, "...one fuel injector...");
        point(scene, util, TURBINE, Direction.NORTH, "...and one fusion turbine");

        scene.world().showSection(util.select().fromTo(2, 3, 2, 6, 3, 6), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("The roof is like the floor. Any wall can be replaced by glass")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(2, 3, 4));
        scene.idle(80);
        scene.overlay().showControls(util.vector().blockSurface(CONTROLLER, Direction.NORTH), Pointing.RIGHT, 60)
                .rightClick();
        scene.overlay().showText(70)
                .text("Right-click the controller to know what is missing, and where")
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(CONTROLLER, Direction.NORTH));
        scene.idle(80);
        scene.markAsFinished();
    }

    public static void operation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tokamak_operation", "Lighting the plasma and keeping it burning");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.75F);
        scene.showBasePlate();
        scene.world().showSection(util.select().fromTo(2, 1, 2, 6, 1, 6), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(3, 2, 3, 5, 2, 5).add(ring(util)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(2, 3, 2, 6, 3, 6), Direction.DOWN);
        scene.idle(20);

        Selection coils = util.select().fromTo(0, 2, 4, 1, 2, 4)
                .add(util.select().fromTo(7, 2, 3, 8, 2, 3))
                .add(util.select().fromTo(7, 2, 5, 8, 2, 5))
                .add(util.select().fromTo(4, 2, 7, 4, 2, 8));
        scene.world().showSection(util.select().fromTo(0, 2, 0, 0, 2, 8)
                .add(util.select().fromTo(8, 2, 0, 8, 2, 8))
                .add(util.select().position(4, 2, 8))
                .add(util.select().position(2, 2, 0)), Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(coils, 256);
        scene.effects().rotationSpeedIndicator(COIL);
        scene.overlay().showText(70)
                .text("First spin the coils, as fast as possible: they hold the plasma in place")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(COIL));
        scene.idle(80);

        Selection injector = util.select().fromTo(0, 2, 6, 1, 2, 6);
        scene.world().setKineticSpeed(injector, 128);
        scene.effects().rotationSpeedIndicator(INJECTOR);
        scene.overlay().showControls(util.vector().topOf(INJECTOR), Pointing.DOWN, 60)
                .withItem(CFFluids.TRITIUM.getBucket().map(ItemStack::new).orElse(ItemStack.EMPTY));
        scene.overlay().showText(70)
                .text("Supply the injector with deuterium and tritium. Its speed sets the density of the fuel")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(INJECTOR, Direction.WEST));
        scene.idle(80);

        Selection heater = util.select().fromTo(0, 2, 2, 1, 2, 2);
        scene.world().setKineticSpeed(heater, 256);
        scene.effects().rotationSpeedIndicator(HEATER);
        plasma(scene, util, 0.3, 0.5, false);
        scene.overlay().showText(70)
                .text("The heater brings the plasma to ignition, in about half a minute")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(HEATER));
        scene.idle(80);

        plasma(scene, util, 0.85, 0.7, false);
        scene.world().setKineticSpeed(heater, 0);
        scene.world().setKineticSpeed(util.select().fromTo(2, 2, 0, 2, 2, 1), 64);
        scene.effects().rotationSpeedIndicator(TURBINE);
        scene.overlay().showText(80)
                .colored(PonderPalette.GREEN)
                .text("It then burns by itself: the heater can stop, and the turbine turns its heat into rotation")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(TURBINE, Direction.NORTH));
        scene.idle(90);

        plasma(scene, util, 1, 1, true);
        scene.overlay().showControls(util.vector().blockSurface(CONTROLLER, Direction.NORTH), Pointing.RIGHT, 80)
                .withItem(AllItems.GOGGLES.asStack());
        scene.overlay().showText(90)
                .colored(PonderPalette.RED)
                .text("Too much fuel, or slow coils, and the pressure passes its limit: the plasma collapses and breaks walls")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(CONTROLLER, Direction.NORTH));
        scene.idle(100);

        plasma(scene, util, 0, 0, false);
        scene.world().setKineticSpeed(util.select().fromTo(2, 2, 0, 2, 2, 1), 0);
        scene.effects().indicateRedstone(CONTROLLER);
        scene.overlay().showText(80)
                .text("A redstone signal puts the plasma out safely, and a comparator reads its pressure")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(CONTROLLER, Direction.NORTH));
        scene.idle(90);
        scene.markAsFinished();
    }

    public static void fuel(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fuel", "Making deuterium and tritium");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos electrolyzer = new BlockPos(1, 1, 1);
        BlockPos blanket = new BlockPos(3, 1, 3);
        scene.world().showSection(util.select().fromTo(0, 1, 1, 1, 1, 1), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(electrolyzer), Pointing.DOWN, 60)
                .withItem(CFFluids.HEAVY_WATER.getBucket().map(ItemStack::new).orElse(ItemStack.EMPTY));
        scene.overlay().showText(70)
                .text("The electrolyzer splits heavy water, which a heated mixer makes from water")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(electrolyzer));
        scene.idle(80);
        scene.world().setKineticSpeed(util.select().fromTo(0, 1, 1, 1, 1, 1), 64);
        scene.effects().rotationSpeedIndicator(electrolyzer);
        scene.overlay().showText(60)
                .text("The faster it spins, the more deuterium it makes. Pump it out with pipes")
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(electrolyzer, Direction.NORTH));
        scene.idle(70);

        scene.world().showSection(util.select().fromTo(2, 1, 3, 4, 1, 3), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("Breeding blankets replace walls of the reactor, and make tritium while the plasma burns")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(blanket, Direction.NORTH));
        scene.idle(80);
        scene.world().showSection(util.select().position(3, 2, 3), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(3, 2, 3), Pointing.DOWN, 60)
                .withItem(CFItems.LITHIUM_DUST.asStack());
        scene.overlay().showText(70)
                .text("Supply them with lithium dust. Six blankets make as much tritium as the reactor burns")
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
                .text("The plasma wears the reactor out. A divertor, in place of a wall, takes the damage")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(divertor, Direction.NORTH));
        scene.idle(80);

        scene.world().showSection(util.select().position(divertor.above()), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(divertor.above()), Pointing.DOWN, 60)
                .withItem(CFItems.REACTOR_LINING.asStack());
        scene.overlay().showText(70)
                .text("It needs reactor lining. Without any, the walls are ruined one after the other")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(divertor));
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(2, 3, 2, 2, 4, 2), Direction.UP);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(divertor.below(), Direction.WEST), Pointing.LEFT, 60)
                .withItem(CFItems.ACTIVATED_LINING.asStack());
        scene.overlay().showText(80)
                .colored(PonderPalette.RED)
                .text("Used plates come out radioactive. Do not carry them: send them to a cooling cask")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(cask, Direction.NORTH));
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.UP);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(chest, Direction.WEST), Pointing.LEFT, 60)
                .withItem(CFItems.SPENT_LINING.asStack());
        scene.overlay().showText(80)
                .colored(PonderPalette.GREEN)
                .text("The cask only lets go of what has cooled down. Crushing wheels then recycle it")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(chest, Direction.NORTH));
        scene.idle(90);
        scene.markAsFinished();
    }

    private static Selection ring(SceneBuildingUtil util) {
        return util.select().fromTo(1, 2, 1, 7, 2, 7).substract(util.select().fromTo(2, 2, 2, 6, 2, 6));
    }

    private static void point(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, Direction side, String text) {
        scene.overlay().showOutlineWithText(util.select().position(pos), 45)
                .text(text)
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(pos, side));
        scene.idle(55);
    }

    /** Sets what the renderer shows. Nothing is simulated in a scene. */
    private static void plasma(CreateSceneBuilder scene, SceneBuildingUtil util, double heat, double density,
                               boolean unstable) {
        scene.world().modifyBlockEntityNBT(util.select().position(CONTROLLER), ReactorControllerBlockEntity.class, tag -> {
            tag.putDouble("Temperature", heat * PlasmaModel.PEAK_TEMPERATURE);
            tag.putDouble("Density", density);
            tag.putDouble("Confinement", 1);
            tag.putDouble("Instability", unstable ? 1 : 0);
        });
    }
}
