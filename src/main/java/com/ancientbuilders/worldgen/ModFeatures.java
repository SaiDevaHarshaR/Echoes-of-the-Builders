package com.ancientbuilders.worldgen;

import com.ancientbuilders.AncientBuilders;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(BuiltInRegistries.FEATURE, AncientBuilders.MOD_ID);

    public static final Supplier<Feature<NoneFeatureConfiguration>> ANCIENT_RUIN =
            FEATURES.register("ancient_ruin", AncientRuinFeature::new);

    public static final Supplier<Feature<NoneFeatureConfiguration>> CIVILIZATION_SITE =
            FEATURES.register("civilization_site", CivilizationSiteFeature::new);

    private ModFeatures() {}
}
