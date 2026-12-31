package com.ancientbuilders.client;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dedicated 64x64 robe-and-regalia model with a sixteen-texture procedural character roster. */
public final class BuilderRenderer extends MobRenderer<BuilderEntity, BuilderModel> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[] {
            texture("builder_archivist"), texture("builder_wayfinder"), texture("builder_mason"),
            texture("builder_cartographer"), texture("builder_herbalist"), texture("builder_sentinel"),
            texture("builder_artisan"), texture("builder_envoy"), texture("builder_scribe"),
            texture("builder_relic_keeper"), texture("builder_farmer"), texture("builder_weaver"),
            texture("builder_astronomer"), texture("builder_trader"), texture("builder_caretaker"),
            texture("builder_scholar")
    };

    public BuilderRenderer(EntityRendererProvider.Context context) {
        super(context, new BuilderModel(context.bakeLayer(BuilderModel.LAYER_LOCATION)), 0.42F);
    }

    @Override
    public ResourceLocation getTextureLocation(BuilderEntity entity) {
        SpecialBuilderCharacter special = entity.getSpecialCharacter();
        if (special != null) return texture("special_" + special.key());
        return TEXTURES[Math.floorMod(entity.getAppearanceVariant(), TEXTURES.length)];
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("ancientbuilders", "textures/entity/" + name + ".png");
    }
}
