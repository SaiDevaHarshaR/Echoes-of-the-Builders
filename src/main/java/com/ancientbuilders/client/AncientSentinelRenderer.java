package com.ancientbuilders.client;

import com.ancientbuilders.boss.AncientSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Unique guardian armor geometry and animation; texture/profile selection remains variant-driven. */
public final class AncientSentinelRenderer extends MobRenderer<AncientSentinelEntity, AncientSentinelModel> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            texture("ancient_sentinel_0"), texture("ancient_sentinel_1"),
            texture("ancient_sentinel_2"), texture("ancient_sentinel_3"),
            texture("ancient_sentinel_4"), texture("ancient_sentinel_5")
    };

    public AncientSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientSentinelModel(context.bakeLayer(AncientSentinelModel.LAYER_LOCATION)), 0.78F);
    }

    @Override
    public ResourceLocation getTextureLocation(AncientSentinelEntity entity) {
        return TEXTURES[Math.floorMod(entity.getVariant(), TEXTURES.length)];
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("ancientbuilders", "textures/entity/" + name + ".png");
    }
}
