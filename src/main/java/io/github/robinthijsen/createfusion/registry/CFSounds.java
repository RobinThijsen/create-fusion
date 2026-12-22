package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** The files are listed in assets/createfusion/sounds.json. */
public class CFSounds {
    /** Loops for as long as there is plasma. */
    public static final RegistryEntry<SoundEvent, SoundEvent> PLASMA_HUM = sound("plasma_hum");
    public static final RegistryEntry<SoundEvent, SoundEvent> IGNITION = sound("ignition");
    public static final RegistryEntry<SoundEvent, SoundEvent> ALARM = sound("alarm");

    private static RegistryEntry<SoundEvent, SoundEvent> sound(String name) {
        return REGISTRATE.simple(name, Registries.SOUND_EVENT,
                () -> SoundEvent.createVariableRangeEvent(CreateFusion.id(name)));
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
