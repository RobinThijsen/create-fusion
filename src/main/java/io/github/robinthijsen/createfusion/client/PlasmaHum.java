package io.github.robinthijsen.createfusion.client;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/** The sound of the plasma of one reactor: louder and higher as it gets hotter. */
public class PlasmaHum extends AbstractTickableSoundInstance {
    private static final Map<ReactorControllerBlockEntity, PlasmaHum> PLAYING = new WeakHashMap<>();

    private final ReactorControllerBlockEntity reactor;

    private PlasmaHum(ReactorControllerBlockEntity reactor) {
        super(CFSounds.PLASMA_HUM.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.reactor = reactor;
        looping = true;
        delay = 0;
        BlockPos center = reactor.center();
        x = center.getX() + 0.5;
        y = center.getY() + 0.5;
        z = center.getZ() + 0.5;
        update();
    }

    /** Starts the sound again if it is not playing: the game drops sounds that are too far away. */
    public static void ensurePlaying(ReactorControllerBlockEntity reactor) {
        Minecraft minecraft = Minecraft.getInstance();
        // Not in Ponder scenes
        if (reactor.getLevel() != minecraft.level)
            return;
        PlasmaHum playing = PLAYING.get(reactor);
        if (playing != null && minecraft.getSoundManager().isActive(playing))
            return;
        PlasmaHum hum = new PlasmaHum(reactor);
        PLAYING.put(reactor, hum);
        minecraft.getSoundManager().play(hum);
    }

    @Override
    public void tick() {
        if (reactor.isRemoved() || !reactor.hasVisiblePlasma())
            stop();
        else
            update();
    }

    private void update() {
        float heat = reactor.heat.getValue();
        volume = 0.15F + 0.45F * heat;
        pitch = 0.7F + 0.4F * heat + 0.3F * reactor.strain.getValue();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
