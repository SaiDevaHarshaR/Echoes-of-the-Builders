package com.ancientbuilders.client;

import com.ancientbuilders.entity.AiravataEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class AiravataRenderer extends MobRenderer<AiravataEntity, AiravataModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "ancientbuilders", "textures/entity/airavata.png");

    public AiravataRenderer(EntityRendererProvider.Context context) {
        super(context, new AiravataModel(context.bakeLayer(AiravataModel.LAYER_LOCATION)), 1.1F);
    }

    @Override
    public ResourceLocation getTextureLocation(AiravataEntity entity) { return TEXTURE; }
}
