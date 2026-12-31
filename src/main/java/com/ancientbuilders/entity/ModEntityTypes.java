package com.ancientbuilders.entity;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Registry declarations for custom entities. */
public final class ModEntityTypes {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, AncientBuilders.MOD_ID);

    public static final Supplier<EntityType<BuilderEntity>> ANCIENT_BUILDER = ENTITY_TYPES.register(
            "ancient_builder",
            () -> EntityType.Builder.of(BuilderEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .updateInterval(3)
                    .build(AncientBuilders.MOD_ID + ":ancient_builder")
    );

    /** Backwards-compatible name used by settlement and campaign services. */
    public static final Supplier<EntityType<BuilderEntity>> BUILDER = ANCIENT_BUILDER;

    public static final Supplier<EntityType<AiravataEntity>> AIRAVATA = ENTITY_TYPES.register(
            "airavata", () -> EntityType.Builder.of(AiravataEntity::new, MobCategory.CREATURE)
                    .sized(2.0F, 3.0F).clientTrackingRange(12).updateInterval(2)
                    .build(AncientBuilders.MOD_ID + ":airavata"));

    public static final Supplier<EntityType<ReubenEntity>> REUBEN = ENTITY_TYPES.register(
            "reuben", () -> EntityType.Builder.of(ReubenEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.9F).clientTrackingRange(10).updateInterval(3)
                    .build(AncientBuilders.MOD_ID + ":reuben"));

    private ModEntityTypes() {}
}
