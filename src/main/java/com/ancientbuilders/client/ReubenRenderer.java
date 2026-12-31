package com.ancientbuilders.client;

import com.ancientbuilders.entity.ReubenEntity;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Uses the vanilla pig rig and texture for Jesse's named companion. */
public final class ReubenRenderer extends MobRenderer<ReubenEntity, PigModel<ReubenEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/pig/pig.png");

    public ReubenRenderer(EntityRendererProvider.Context context) {
        super(context, new PigModel<>(context.bakeLayer(ModelLayers.PIG)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(ReubenEntity entity) {
        return TEXTURE;
    }
}
