package com.ancientbuilders;

import com.ancientbuilders.config.AncientBuildersConfig;
import com.ancientbuilders.entity.ModEntityTypes;
import com.ancientbuilders.boss.ModBossEntities;
import com.ancientbuilders.worldgen.ModFeatures;
import com.ancientbuilders.worldgen.ModBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AncientBuilders.MOD_ID)
public final class AncientBuilders {
    public static final String MOD_ID = "ancientbuilders";

    public AncientBuilders(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON,
                AncientBuildersConfig.SPEC);
        ModEntityTypes.ENTITY_TYPES.register(modEventBus);
        ModBossEntities.ENTITY_TYPES.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        com.ancientbuilders.worldgen.ModItems.ITEMS.register(modEventBus);
    }
}
