package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import io.github.robinthijsen.createfusion.client.ElectrolyzerRenderer;
import io.github.robinthijsen.createfusion.client.WireDrawerRenderer;
import io.github.robinthijsen.createfusion.client.ControlDeskRenderer;
import io.github.robinthijsen.createfusion.client.CryostatRenderer;
import io.github.robinthijsen.createfusion.control.ControlDeskBlockEntity;
import io.github.robinthijsen.createfusion.client.DivertorGaugeRenderer;
import io.github.robinthijsen.createfusion.client.PortRenderer;
import io.github.robinthijsen.createfusion.client.PlasmaRenderer;
import io.github.robinthijsen.createfusion.client.TurbineRenderer;
import io.github.robinthijsen.createfusion.client.TurbineVisual;
import io.github.robinthijsen.createfusion.fuel.ElectrolyzerBlockEntity;
import io.github.robinthijsen.createfusion.material.WireDrawerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.BlanketPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.DivertorPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.FuelInjectorBlockEntity;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import io.github.robinthijsen.createfusion.steam.HeatExchangerBlockEntity;
import io.github.robinthijsen.createfusion.cold.CryostatBlockEntity;
import io.github.robinthijsen.createfusion.cold.HeliumLiquefierBlockEntity;
import io.github.robinthijsen.createfusion.reactor.KineticPortBlockEntity;
import io.github.robinthijsen.createfusion.reactor.TungstenCasingBlockEntity;
import io.github.robinthijsen.createfusion.reactor.SuperconductingCoilBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.waste.CoolingCaskBlockEntity;

public class CFBlockEntities {
    public static final BlockEntityEntry<ReactorControllerBlockEntity> REACTOR_CONTROLLER = REGISTRATE
            .blockEntity("reactor_controller", ReactorControllerBlockEntity::new)
            .validBlocks(CFBlocks.REACTOR_CONTROLLER)
            .renderer(() -> PlasmaRenderer::new)
            .register();

    public static final BlockEntityEntry<ControlDeskBlockEntity> CONTROL_DESK = REGISTRATE
            .blockEntity("control_desk", ControlDeskBlockEntity::new)
            .validBlocks(CFBlocks.CONTROL_DESK)
            .renderer(() -> ControlDeskRenderer::new)
            .register();

    public static final BlockEntityEntry<KineticPortBlockEntity> KINETIC_PORT = REGISTRATE
            .blockEntity("kinetic_port", KineticPortBlockEntity::new)
            .visual(() -> OrientedRotatingVisual.of(AllPartialModels.SHAFT_HALF))
            .validBlocks(CFBlocks.MAGNETIC_COIL, CFBlocks.PLASMA_HEATER, CFBlocks.VACUUM_PUMP)
            .renderer(() -> PortRenderer::new)
            .register();

    public static final BlockEntityEntry<FuelInjectorBlockEntity> FUEL_INJECTOR = REGISTRATE
            .blockEntity("fuel_injector", FuelInjectorBlockEntity::new)
            .visual(() -> OrientedRotatingVisual.of(AllPartialModels.SHAFT_HALF))
            .validBlocks(CFBlocks.FUEL_INJECTOR)
            .renderer(() -> PortRenderer::new)
            .register();

    public static final BlockEntityEntry<FusionTurbineBlockEntity> FUSION_TURBINE = REGISTRATE
            .blockEntity("fusion_turbine", FusionTurbineBlockEntity::new)
            .visual(() -> TurbineVisual::new)
            .validBlocks(CFBlocks.FUSION_TURBINE)
            .renderer(() -> TurbineRenderer::new)
            .register();

    public static final BlockEntityEntry<HeatExchangerBlockEntity> HEAT_EXCHANGER = REGISTRATE
            .blockEntity("heat_exchanger", HeatExchangerBlockEntity::new)
            .validBlocks(CFBlocks.HEAT_EXCHANGER)
            .register();
    public static final BlockEntityEntry<TungstenCasingBlockEntity> TUNGSTEN_CASING = REGISTRATE
            .blockEntity("tungsten_casing", TungstenCasingBlockEntity::new)
            .validBlocks(CFBlocks.TUNGSTEN_CASING)
            .register();
    public static final BlockEntityEntry<SuperconductingCoilBlockEntity> SUPERCONDUCTING_COIL = REGISTRATE
            .blockEntity("superconducting_coil", SuperconductingCoilBlockEntity::new)
            .validBlocks(CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL, CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL,
                    CFBlocks.SUPERCONDUCTING_SOLENOID)
            .register();

    public static final BlockEntityEntry<HeliumLiquefierBlockEntity> HELIUM_LIQUEFIER = REGISTRATE
            .blockEntity("helium_liquefier", HeliumLiquefierBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft)
            .validBlocks(CFBlocks.HELIUM_LIQUEFIER)
            .renderer(() -> ShaftRenderer::new)
            .register();
    public static final BlockEntityEntry<CryostatBlockEntity> CRYOSTAT = REGISTRATE
            .blockEntity("cryostat", CryostatBlockEntity::new)
            .validBlocks(CFBlocks.CRYOSTAT)
            .renderer(() -> CryostatRenderer::new)
            .register();

    public static final BlockEntityEntry<BlanketPortBlockEntity> BLANKET_PORT = REGISTRATE
            .blockEntity("blanket_port", BlanketPortBlockEntity::new)
            .validBlocks(CFBlocks.BLANKET_PORT)
            .register();

    public static final BlockEntityEntry<DivertorPortBlockEntity> DIVERTOR_PORT = REGISTRATE
            .blockEntity("divertor_port", DivertorPortBlockEntity::new)
            .validBlocks(CFBlocks.DIVERTOR_PORT)
            .renderer(() -> DivertorGaugeRenderer::new)
            .register();

    public static final BlockEntityEntry<CoolingCaskBlockEntity> COOLING_CASK = REGISTRATE
            .blockEntity("cooling_cask", CoolingCaskBlockEntity::new)
            .validBlocks(CFBlocks.COOLING_CASK)
            .register();

    public static final BlockEntityEntry<ElectrolyzerBlockEntity> ELECTROLYZER = REGISTRATE
            .blockEntity("electrolyzer", ElectrolyzerBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft)
            .validBlocks(CFBlocks.ELECTROLYZER)
            .renderer(() -> ElectrolyzerRenderer::new)
            .register();

    public static final BlockEntityEntry<WireDrawerBlockEntity> WIRE_DRAWER = REGISTRATE
            .blockEntity("wire_drawer", WireDrawerBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft)
            .validBlocks(CFBlocks.WIRE_DRAWER)
            .renderer(() -> WireDrawerRenderer::new)
            .register();

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
