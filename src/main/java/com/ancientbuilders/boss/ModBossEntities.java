package com.ancientbuilders.boss;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

/** Six separate registered encounter entities; all share a tested base renderer and profile system. */
public final class ModBossEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, AncientBuilders.MOD_ID);

    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_SENTINEL = register("ancient_sentinel", 0);
    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_ENCOUNTER_2 = register("ancient_encounter_2", 1);
    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_ENCOUNTER_3 = register("ancient_encounter_3", 2);
    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_ENCOUNTER_4 = register("ancient_encounter_4", 3);
    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_ENCOUNTER_5 = register("ancient_encounter_5", 4);
    public static final Supplier<EntityType<AncientSentinelEntity>> ANCIENT_ENCOUNTER_6 = register("ancient_encounter_6", 5);

    public static final List<Supplier<EntityType<AncientSentinelEntity>>> ALL = List.of(
            ANCIENT_SENTINEL, ANCIENT_ENCOUNTER_2, ANCIENT_ENCOUNTER_3,
            ANCIENT_ENCOUNTER_4, ANCIENT_ENCOUNTER_5, ANCIENT_ENCOUNTER_6);

    private static Supplier<EntityType<AncientSentinelEntity>> register(String path, int variant) {
        return ENTITY_TYPES.register(path, () -> EntityType.Builder.of((type, level) -> {
                    AncientSentinelEntity entity = new AncientSentinelEntity(type, level);
                    entity.setVariant(variant);
                    return entity;
                }, MobCategory.MONSTER)
                .sized(0.9F, 2.7F).clientTrackingRange(12).updateInterval(2)
                .build(AncientBuilders.MOD_ID + ":" + path));
    }

    private ModBossEntities() {}
}
