package io.github.robinthijsen.createfusion.client;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = CreateFusion.ID, dist = Dist.CLIENT)
public class CreateFusionClient {
    public CreateFusionClient(IEventBus modBus) {
        CFPartialModels.register();
        HeatExchangerModel.init();
        PortRenderer.init();
        modBus.addListener((FMLClientSetupEvent event) -> PonderIndex.addPlugin(new CFPonderPlugin()));
    }
}
