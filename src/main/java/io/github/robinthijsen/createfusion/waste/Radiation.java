package io.github.robinthijsen.createfusion.waste;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Carrying activated items makes players sick. It does not kill: the point is to use belts and casks instead. */
public class Radiation {
    private static final int INTERVAL = 40;

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % INTERVAL != 0 || player.hasInfiniteMaterials()
                || player.isSpectator() || !CFConfig.RADIATION.get())
            return;
        if (player.getInventory().contains(CFTags.RADIOACTIVE)) {
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, INTERVAL * 3, 1));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, INTERVAL * 3));
        }
    }
}
