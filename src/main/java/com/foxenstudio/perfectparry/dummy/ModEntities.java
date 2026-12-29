package com.foxenstudio.perfectparry.dummy;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Registers the testing dummy entity type and its attributes. */
public final class ModEntities {
    public static final EntityType<ParryDummyEntity> PARRY_DUMMY = Registry.register(
            Registries.ENTITY_TYPE,
            PerfectParryMod.id("parry_dummy"),
            EntityType.Builder.create(ParryDummyEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .maxTrackingRange(10)
                    .build("perfect_parry:parry_dummy"));

    private ModEntities() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(PARRY_DUMMY, ParryDummyEntity.createDummyAttributes());
    }
}
