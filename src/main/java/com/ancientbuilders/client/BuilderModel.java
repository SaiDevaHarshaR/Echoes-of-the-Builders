package com.ancientbuilders.client;

import com.ancientbuilders.entity.BuilderEntity;
import com.ancientbuilders.simulation.SpecialBuilderCharacter;
import com.ancientbuilders.simulation.BuilderActivity;
import com.ancientbuilders.client.animation.BlockbenchAnimationPlayer;
import net.minecraft.util.Mth;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/** Modular Builder silhouette: robe panels, mantle, four procedural ornaments and named-character regalia. */
public final class BuilderModel extends HumanoidModel<BuilderEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("ancientbuilders", "builder"), "main");

    private final ModelPart crown;
    private final ModelPart hood;
    private final ModelPart horns;
    private final ModelPart mantle;
    private final ModelPart satchel;
    private final ModelPart shoulderRune;
    private final ModelPart backBanner;
    private final ModelPart[] residentRegalia;

    public BuilderModel(ModelPart root) {
        super(root);
        crown = head.getChild("crown");
        hood = head.getChild("hood");
        horns = head.getChild("horns");
        mantle = body.getChild("mantle");
        satchel = body.getChild("satchel");
        shoulderRune = body.getChild("shoulder_rune");
        backBanner = body.getChild("back_banner");
        residentRegalia = new ModelPart[] {
                head.getChild("archivist_glyph"), head.getChild("wayfinder_compass"),
                head.getChild("mason_circlet"), head.getChild("cartographer_lens"),
                head.getChild("herbalist_leaves"), head.getChild("sentinel_crest"),
                head.getChild("artisan_tools"), head.getChild("envoy_collar"),
                head.getChild("scribe_feather"), head.getChild("relic_amulet"),
                head.getChild("farmer_brim"), head.getChild("weaver_band"),
                head.getChild("astronomer_orbit"), head.getChild("trader_coins"),
                head.getChild("caretaker_scarf"), head.getChild("scholar_cap")
        };
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.25F)), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4, 0, -2, 8, 12, 4), PartPose.offset(0, 0, 0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-3, -2, -2, 4, 12, 4), PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48)
                .addBox(-1, -2, -2, 4, 12, 4), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48)
                .addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(1.9F, 12, 0));

        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4.5F, -9.5F, -4.5F, 9, 2, 9)
                .texOffs(0, 43).addBox(-1, -12.5F, -1, 2, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(36, 32)
                .addBox(-4.6F, -8.7F, -4.6F, 9.2F, 7.7F, 1.5F), PartPose.ZERO);
        head.addOrReplaceChild("horns", CubeListBuilder.create().texOffs(48, 32)
                .addBox(-6.2F, -8, -1, 2, 4, 2)
                .addBox(4.2F, -8, -1, 2, 4, 2), PartPose.ZERO);

        // Sixteen distinct profession silhouettes. Textures remain roster-driven, while these
        // modular pieces make each ordinary resident recognisable even at a distance.
        head.addOrReplaceChild("archivist_glyph", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-1, -12, -1, 2, 4, 2).addBox(-4, -10, -1, 8, 1, 2), PartPose.ZERO);
        head.addOrReplaceChild("wayfinder_compass", CubeListBuilder.create().texOffs(10, 56)
                .addBox(3.5F, -5, -4.7F, 2, 3, 1).addBox(4, -4.5F, -5.2F, 1, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("mason_circlet", CubeListBuilder.create().texOffs(18, 56)
                .addBox(-4.5F, -7.5F, -4.5F, 9, 1, 9).addBox(-1, -9, -4.6F, 2, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("cartographer_lens", CubeListBuilder.create().texOffs(0, 60)
                .addBox(2.7F, -5.5F, -4.8F, 2, 3, 1).addBox(4.1F, -4.5F, -4.6F, 1, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("herbalist_leaves", CubeListBuilder.create().texOffs(8, 60)
                .addBox(-5, -10, -1, 3, 4, 1).addBox(2, -11, -1, 3, 4, 1), PartPose.ZERO);
        head.addOrReplaceChild("sentinel_crest", CubeListBuilder.create().texOffs(16, 60)
                .addBox(-5, -8, -2, 2, 4, 4).addBox(3, -8, -2, 2, 4, 4).addBox(-2, -10, -1, 4, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("artisan_tools", CubeListBuilder.create().texOffs(28, 56)
                .addBox(-5, -9, -2, 2, 5, 2).addBox(3, -9, -2, 2, 5, 2), PartPose.ZERO);
        head.addOrReplaceChild("envoy_collar", CubeListBuilder.create().texOffs(36, 56)
                .addBox(-4.5F, -2, -4.8F, 9, 2, 2).addBox(-4.5F, -2, 2.8F, 9, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("scribe_feather", CubeListBuilder.create().texOffs(44, 56)
                .addBox(2, -14, -1, 1, 7, 1).addBox(1, -13, -1, 3, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("relic_amulet", CubeListBuilder.create().texOffs(52, 56)
                .addBox(-1.5F, -10, -4.7F, 3, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("farmer_brim", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-6, -7, -6, 12, 1, 12).addBox(-3, -9, -3, 6, 2, 6), PartPose.ZERO);
        head.addOrReplaceChild("weaver_band", CubeListBuilder.create().texOffs(36, 48)
                .addBox(-4.5F, -6, -4.6F, 9, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("astronomer_orbit", CubeListBuilder.create().texOffs(48, 48)
                .addBox(-6, -11, -0.5F, 12, 1, 1).addBox(-0.5F, -13, -0.5F, 1, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("trader_coins", CubeListBuilder.create().texOffs(56, 48)
                .addBox(-4, -10, -4.5F, 2, 2, 1).addBox(2, -10, -4.5F, 2, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("caretaker_scarf", CubeListBuilder.create().texOffs(0, 52)
                .addBox(-5, -1, -4.5F, 10, 2, 2).addBox(3, 0, -2.5F, 2, 5, 1), PartPose.ZERO);
        head.addOrReplaceChild("scholar_cap", CubeListBuilder.create().texOffs(20, 52)
                .addBox(-4, -10, -4, 8, 2, 8).addBox(-5, -8, -5, 10, 1, 10), PartPose.ZERO);

        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-5, -1, -2.8F, 10, 5, 5.6F, new CubeDeformation(0.25F)), PartPose.ZERO);
        body.addOrReplaceChild("satchel", CubeListBuilder.create().texOffs(52, 16)
                .addBox(2.8F, 3.5F, -2.6F, 2, 4, 2.4F), PartPose.ZERO);
        body.addOrReplaceChild("shoulder_rune", CubeListBuilder.create().texOffs(52, 24)
                .addBox(-5.3F, 0.0F, -2.8F, 2, 3, 1), PartPose.ZERO);
        body.addOrReplaceChild("back_banner", CubeListBuilder.create().texOffs(20, 32)
                .addBox(-3, 2, 2.1F, 6, 8, 1, new CubeDeformation(0.05F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BuilderEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        SpecialBuilderCharacter special = entity.getSpecialCharacter();
        crown.visible = special == SpecialBuilderCharacter.NOTCH || special == SpecialBuilderCharacter.INDRA
                || special == SpecialBuilderCharacter.APAM_NAPAT;
        hood.visible = special == SpecialBuilderCharacter.HEROBRINE
                || special == SpecialBuilderCharacter.PRE_HEROBRINE
                || special == SpecialBuilderCharacter.DREADLORD
                || special == SpecialBuilderCharacter.IVOR;
        horns.visible = special == SpecialBuilderCharacter.ENTITY_303;
        mantle.visible = special != null || entity.getAppearanceVariant() % 4 == 0;
        satchel.visible = special == null && entity.getAppearanceVariant() % 4 == 1;
        shoulderRune.visible = special == null && entity.getAppearanceVariant() % 4 == 2;
        backBanner.visible = special == null && entity.getAppearanceVariant() % 4 == 3;
        int appearance = entity.getAppearanceVariant();
        for (int index = 0; index < residentRegalia.length; index++) {
            residentRegalia[index].visible = special == null && appearance == index;
        }
        // Named Builders now play their exported Blockbench clips on the native Java model.
        // Regular generated residents retain occupation/activity-driven procedural animation.
        if (special != null) {
            String id = special.key();
            String animationFile = "named_" + id;
            boolean moving = limbSwingAmount > 0.12F;
            long gestureTick = Math.floorMod((long) entity.tickCount + entity.getUUID().hashCode(), 260L);
            String clip;
            float clipTime;
            if (!moving && gestureTick < 28L) {
                clip = "animation." + id + ".gesture";
                clipTime = gestureTick / 20.0F;
            } else {
                clip = "animation." + id + (moving ? ".walk" : ".idle");
                clipTime = ageInTicks / 20.0F;
            }
            BlockbenchAnimationPlayer.apply(animationFile, clip, clipTime, Map.of(
                    "body", body, "head", head, "left_arm", leftArm,
                    "right_arm", rightArm, "left_leg", leftLeg, "right_leg", rightLeg));
        }
        // Every resident uses a persistent identity phase so nearby Builders do not move in
        // lockstep. Activity-specific poses are runtime animations, not static roster art.
        float identityPhase = (entity.getUUID().hashCode() & 255) * 0.024543693F;
        float breathing = Mth.sin(ageInTicks * 0.075F + identityPhase) * 0.045F;
        float idleGesture = Mth.sin(ageInTicks * 0.11F + identityPhase) * 0.10F;
        body.zRot = Mth.sin(ageInTicks * 0.045F + identityPhase) * 0.035F;
        body.y += breathing;
        mantle.zRot = body.zRot * 0.7F;
        mantle.y = Mth.sin(ageInTicks * 0.075F + identityPhase) * 0.12F;

        BuilderActivity activity = entity.getCurrentActivity();
        switch (activity) {
            case REST -> {
                head.xRot += Mth.sin(ageInTicks * 0.035F + identityPhase) * 0.035F;
                rightArm.xRot -= 0.035F + Math.max(0.0F, idleGesture) * 0.15F;
                leftArm.xRot -= 0.035F + Math.max(0.0F, -idleGesture) * 0.15F;
            }
            case WORK -> {
                float workBeat = Mth.sin(ageInTicks * 0.22F + identityPhase);
                rightArm.xRot += -0.32F + Math.max(0.0F, workBeat) * 0.48F;
                leftArm.xRot += 0.08F + Math.max(0.0F, -workBeat) * 0.12F;
                head.xRot += 0.12F + Mth.sin(ageInTicks * 0.18F + identityPhase) * 0.035F;
                body.xRot += 0.035F;
            }
            case SOCIALIZE -> {
                float talkBeat = Mth.sin(ageInTicks * 0.16F + identityPhase);
                rightArm.zRot -= 0.12F + Math.max(0.0F, talkBeat) * 0.30F;
                leftArm.zRot += 0.08F + Math.max(0.0F, -talkBeat) * 0.22F;
                head.yRot += Mth.sin(ageInTicks * 0.055F + identityPhase) * 0.11F;
                head.xRot -= 0.035F;
            }
            case TRAVEL -> {
                body.xRot -= 0.035F;
                mantle.zRot += Mth.sin(limbSwing * 0.5F + identityPhase) * 0.07F;
                satchel.y = 1.0F + Mth.sin(limbSwing * 0.65F + identityPhase) * 0.7F;
            }
            case EXPLORE -> {
                float scan = Mth.sin(ageInTicks * 0.055F + identityPhase);
                head.yRot += scan * 0.28F;
                head.xRot += Mth.sin(ageInTicks * 0.037F + identityPhase) * 0.10F;
                leftArm.xRot -= 0.08F;
                rightArm.xRot -= 0.08F;
            }
            case SEEK_SHELTER -> {
                body.xRot += 0.12F;
                body.y += 0.25F;
                head.xRot += 0.12F;
                leftArm.xRot -= 0.18F;
                rightArm.xRot -= 0.18F;
                mantle.zRot *= 1.4F;
            }
        }

        // Named Builders have subtle, identity-specific gestures while retaining the same
        // activity system and server-authoritative behaviour.
        if (special != null) {
            float signature = Mth.sin(ageInTicks * 0.065F + identityPhase);
            switch (special) {
                case NOTCH -> {
                    crown.y = signature * 0.08F;
                    head.yRot += signature * 0.035F;
                }
                case HEROBRINE -> {
                    hood.yRot = Mth.sin(ageInTicks * 0.028F + identityPhase) * 0.045F;
                    mantle.zRot += signature * 0.025F;
                }
                case ENTITY_303 -> {
                    horns.yRot = signature * 0.04F;
                    rightArm.zRot += signature * 0.035F;
                }
                case PRE_HEROBRINE -> {
                    hood.xRot = Mth.sin(ageInTicks * 0.045F + identityPhase) * 0.025F;
                    leftArm.zRot -= signature * 0.025F;
                }
                case INDRA, APAM_NAPAT, TRITA_APTYA, AHI_BUDHNYA, RBHUS -> {
                    crown.y = signature * 0.035F;
                    head.yRot += signature * 0.018F;
                }
                case DREADLORD -> {
                    hood.yRot = Mth.sin(ageInTicks * 0.02F + identityPhase) * 0.035F;
                    mantle.zRot += signature * 0.04F;
                }
                default -> head.yRot += signature * 0.01F;
            }
        }
    }
}
