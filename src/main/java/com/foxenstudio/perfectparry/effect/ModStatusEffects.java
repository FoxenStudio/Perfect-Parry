package com.foxenstudio.perfectparry.effect;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** Registers the custom status effects of Perfect Parry. */
public final class ModStatusEffects {
    public static final RegistryEntry<StatusEffect> STUNNED = Registry.registerReference(
            Registries.STATUS_EFFECT, PerfectParryMod.id("stunned"), new StunnedEffect());

    private ModStatusEffects() {
    }

    /** Triggers the static registration. Called from the common entrypoint. */
    public static void register() {
        // Registration happens in the static initializer above.
    }
}
