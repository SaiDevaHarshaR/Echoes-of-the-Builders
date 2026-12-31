package com.ancientbuilders.client;

import com.ancientbuilders.boss.AncientSentinelEntity;
import com.ancientbuilders.client.animation.BlockbenchAnimationPlayer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;

/** Large animated guardian with six selectively visible armor silhouettes. */
public final class AncientSentinelModel extends HierarchicalModel<AncientSentinelEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("ancientbuilders", "ancient_sentinel"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart torso;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart stoneCrown;
    private final ModelPart emberCrest;
    private final ModelPart oracleHalo;
    private final ModelPart wardenHorns;
    private final ModelPart astralRing;
    private final ModelPart echoBlades;
    private final ModelPart core;
    private final ModelPart stoneMantle;
    private final ModelPart cinderShroud;
    private final ModelPart oracleMantle;
    private final ModelPart verdantBoughs;
    private final ModelPart astralWings;
    private final ModelPart echoPlates;

    public AncientSentinelModel(ModelPart root) {
        this.root = root;
        torso = root.getChild("torso");
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        stoneCrown = head.getChild("stone_crown");
        emberCrest = head.getChild("ember_crest");
        oracleHalo = head.getChild("oracle_halo");
        wardenHorns = head.getChild("warden_horns");
        astralRing = torso.getChild("astral_ring");
        echoBlades = torso.getChild("echo_blades");
        core = torso.getChild("core");
        stoneMantle = torso.getChild("stone_mantle");
        cinderShroud = torso.getChild("cinder_shroud");
        oracleMantle = torso.getChild("oracle_mantle");
        verdantBoughs = torso.getChild("verdant_boughs");
        astralWings = torso.getChild("astral_wings");
        echoPlates = torso.getChild("echo_plates");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6, -1, -3, 12, 15, 6), PartPose.offset(0, 9, 0));
        torso.addOrReplaceChild("core", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-2.5F, 3, -3.5F, 5, 5, 1), PartPose.ZERO);
        torso.addOrReplaceChild("astral_ring", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-8, 2, -1, 16, 1, 2), PartPose.ZERO);
        torso.addOrReplaceChild("echo_blades", CubeListBuilder.create().texOffs(64, 8)
                .addBox(-9, 0, -1, 2, 11, 2).addBox(7, 0, -1, 2, 11, 2), PartPose.ZERO);

        // Each guardian receives a substantially different runtime silhouette, not only a palette.
        torso.addOrReplaceChild("stone_mantle", CubeListBuilder.create().texOffs(80, 0)
                .addBox(-9, -1, -4, 18, 6, 8).addBox(-7, 4, -3, 14, 4, 6), PartPose.ZERO);
        torso.addOrReplaceChild("cinder_shroud", CubeListBuilder.create().texOffs(80, 16)
                .addBox(-7, -2, -3.5F, 14, 4, 7).addBox(-5, 2, -3, 10, 8, 6), PartPose.ZERO);
        torso.addOrReplaceChild("oracle_mantle", CubeListBuilder.create().texOffs(80, 32)
                .addBox(-8, 0, -4, 16, 2, 8).addBox(-6, 2, -3, 12, 11, 6), PartPose.ZERO);
        torso.addOrReplaceChild("verdant_boughs", CubeListBuilder.create().texOffs(80, 52)
                .addBox(-10, -4, -2, 3, 13, 3).addBox(7, -4, -2, 3, 13, 3)
                .addBox(-8, -5, -2, 16, 2, 3), PartPose.ZERO);
        torso.addOrReplaceChild("astral_wings", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-13, -1, 1, 5, 12, 2).addBox(8, -1, 1, 5, 12, 2)
                .addBox(-11, 2, 2, 3, 8, 1).addBox(8, 2, 2, 3, 8, 1), PartPose.ZERO);
        torso.addOrReplaceChild("echo_plates", CubeListBuilder.create().texOffs(96, 24)
                .addBox(-7, -2, -4, 14, 3, 8).addBox(-9, 2, -3, 4, 10, 6)
                .addBox(5, 2, -3, 4, 10, 6), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 24)
                .addBox(-4.5F, -8, -4, 9, 8, 8), PartPose.offset(0, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(36, 24)
                .addBox(-2, -2, -2.5F, 5, 14, 5, new CubeDeformation(0.25F)), PartPose.offset(7, 10, 0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(56, 24)
                .addBox(-3, -2, -2.5F, 5, 14, 5, new CubeDeformation(0.25F)), PartPose.offset(-7, 10, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 42)
                .addBox(-2.5F, 0, -2.5F, 5, 12, 5), PartPose.offset(3, 21, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(20, 42)
                .addBox(-2.5F, 0, -2.5F, 5, 12, 5), PartPose.offset(-3, 21, 0));

        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("stone_crown", CubeListBuilder.create().texOffs(40, 44)
                .addBox(-5.5F, -10, -5, 11, 3, 10), PartPose.ZERO);
        head.addOrReplaceChild("ember_crest", CubeListBuilder.create().texOffs(64, 44)
                .addBox(-1, -14, -1, 2, 7, 2).addBox(-4, -10, -1, 8, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("oracle_halo", CubeListBuilder.create().texOffs(0, 60)
                .addBox(-6, -12, -0.5F, 12, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("warden_horns", CubeListBuilder.create().texOffs(28, 60)
                .addBox(-8, -8, -1, 3, 3, 3).addBox(5, -8, -1, 3, 3, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(AncientSentinelEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float stride = 0.58F;
        leftArm.xRot = Mth.cos(limbSwing * stride) * 0.8F * limbSwingAmount - 0.12F;
        rightArm.xRot = Mth.cos(limbSwing * stride + Mth.PI) * 0.8F * limbSwingAmount - 0.12F;
        leftLeg.xRot = Mth.cos(limbSwing * stride + Mth.PI) * 0.58F * limbSwingAmount;
        rightLeg.xRot = Mth.cos(limbSwing * stride) * 0.58F * limbSwingAmount;
        torso.y = 9.0F + Mth.sin(ageInTicks * 0.055F) * 0.22F;
        core.y = 0.0F;
        core.xScale = 1.0F + Mth.sin(ageInTicks * 0.12F) * 0.08F;
        core.yScale = 1.0F;
        int variant = Math.floorMod(entity.getVariant(), 6);
        stoneCrown.visible = variant == 0;
        emberCrest.visible = variant == 1;
        oracleHalo.visible = variant == 2;
        wardenHorns.visible = variant == 3;
        astralRing.visible = variant == 4;
        echoBlades.visible = variant == 5;
        stoneMantle.visible = variant == 0;
        cinderShroud.visible = variant == 1;
        oracleMantle.visible = variant == 2;
        verdantBoughs.visible = variant == 3;
        astralWings.visible = variant == 4;
        echoPlates.visible = variant == 5;

        // Silhouette and animation language are variant-specific at runtime.
        torso.xScale = variant == 0 ? 1.28F : variant == 1 ? 0.88F : variant == 2 ? 0.92F
                : variant == 3 ? 1.16F : variant == 4 ? 0.78F : 1.02F;
        torso.yScale = variant == 0 ? 1.08F : variant == 2 ? 1.14F : variant == 4 ? 1.24F : 1.0F;
        torso.zScale = variant == 0 ? 1.22F : variant == 4 ? 0.78F : 1.0F;
        head.xScale = variant == 2 ? 1.16F : variant == 4 ? 0.88F : 1.0F;
        leftArm.xScale = rightArm.xScale = variant == 0 ? 1.2F : variant == 4 ? 0.78F : 1.0F;
        leftLeg.xScale = rightLeg.xScale = variant == 3 ? 1.18F : variant == 4 ? 0.82F : 1.0F;
        float gesture = Mth.sin(ageInTicks * (variant == 1 ? 0.11F : 0.035F)) * 0.045F;
        leftArm.zRot = gesture;
        rightArm.zRot = -gesture;
        astralRing.yRot = ageInTicks * 0.012F;
        echoBlades.yRot = -ageInTicks * 0.009F;
        stoneMantle.y = 0.0F;
        cinderShroud.yRot = Mth.sin(ageInTicks * 0.07F) * 0.06F;
        oracleHalo.yRot = -ageInTicks * 0.008F;
        verdantBoughs.zRot = Mth.sin(ageInTicks * 0.025F) * 0.025F;
        astralWings.zRot = Mth.sin(ageInTicks * 0.045F) * 0.09F;
        echoPlates.yRot = Mth.sin(ageInTicks * 0.09F) * 0.035F;
        if (variant == 4) {
            torso.y = 9.0F + Mth.sin(ageInTicks * 0.10F) * 0.9F;
            leftLeg.xRot = rightLeg.xRot = 0.0F;
        } else if (variant == 0) {
            torso.y = 9.0F + Mth.sin(ageInTicks * 0.025F) * 0.12F;
        } else if (variant == 5) {
            leftArm.xRot += Mth.sin(ageInTicks * 0.13F) * 0.12F;
            rightArm.xRot -= Mth.sin(ageInTicks * 0.13F) * 0.12F;
        }

        // Runtime special-attack animation follows the entity's server cooldown. The server
        // remains authoritative for damage; this is strictly a client-side visual timeline.
        var profile = entity.getCombatProfile();
        int cooldown = profile == null ? 160 : Math.max(60, profile.specialCooldownTicks());
        int cycle = Math.floorMod(entity.tickCount, cooldown);
        int windupStart = cooldown - 18;
        float windup = Mth.clamp((cycle - windupStart) / 12.0F, 0.0F, 1.0F);
        float impact = cycle < 5 ? 1.0F - cycle / 5.0F : 0.0F;
        float recovery = cycle >= 5 && cycle < 15 ? 1.0F - (cycle - 5) / 10.0F : 0.0F;
        float intensity = Math.max(windup, impact);
        torso.xRot = 0.0F;
        torso.yRot = 0.0F;
        torso.zRot = 0.0F;
        float phaseBoost = entity.getHealth() <= entity.getMaxHealth() * 0.30F ? 1.18F
                : entity.getHealth() <= entity.getMaxHealth() * 0.65F ? 1.08F : 1.0F;
        intensity *= phaseBoost;
        switch (variant) {
            case 0 -> { // Heavy radial force pulse: both arms rise, then drive down.
                leftArm.xRot += -0.88F * windup + 1.22F * impact - 0.25F * recovery;
                rightArm.xRot += -0.88F * windup + 1.22F * impact - 0.25F * recovery;
                torso.xRot = -0.10F * windup + 0.24F * impact;
            }
            case 1 -> { // Cinder sweep: shoulders draw back before a forward arc.
                rightArm.xRot += -1.05F * windup + 1.48F * impact - 0.20F * recovery;
                leftArm.xRot += -0.30F * windup + 0.30F * impact;
                torso.yRot = -0.16F * windup + 0.30F * impact;
            }
            case 2 -> { // Oracle binding pulse: arms open into a controlled, level stance.
                leftArm.zRot += -0.72F * windup + 0.18F * impact;
                rightArm.zRot += 0.72F * windup - 0.18F * impact;
                leftArm.xRot -= 0.35F * intensity;
                rightArm.xRot -= 0.35F * intensity;
                head.xRot -= 0.08F * intensity;
            }
            case 3 -> { // Verdant disruption: one arm sweeps while the mantle leans.
                leftArm.xRot += -0.72F * windup + 1.18F * impact;
                rightArm.xRot += -0.20F * windup + 0.15F * impact;
                torso.zRot = 0.14F * windup - 0.20F * impact;
            }
            case 4 -> { // Astral recovery pulse: lift and hover, then release a broad wave.
                torso.y -= 0.65F * intensity;
                leftArm.xRot -= 0.52F * intensity;
                rightArm.xRot -= 0.52F * intensity;
                astralWings.zRot += 0.18F * intensity;
                astralRing.yRot += 0.24F * intensity;
            }
            default -> { // Echo stagger: alternating delayed arm strikes.
                leftArm.xRot += -0.82F * windup + 1.30F * impact;
                rightArm.xRot += -0.62F * windup + 1.04F * impact;
                echoBlades.yRot += 0.24F * intensity;
                torso.xRot = 0.12F * windup - 0.22F * impact;
            }
        }
        if (intensity > 0.0F) {
            core.xScale = 1.08F + 0.16F * intensity + Mth.sin(ageInTicks * 0.22F) * 0.04F;
            core.yScale = 1.0F + 0.12F * intensity;
        }

        // Play the actual exported Blockbench clips in addition to the variant-specific Java
        // motion. The server still controls attack timing and damage; this layer is visual only.
        String[] guardianIds = {"stonebound", "cinder", "oracle", "verdant", "astral", "echo"};
        String guardianId = guardianIds[variant];
        int attackTicks = entity.getSpecialAttackTicks();
        String animation;
        float animationTime;
        if (attackTicks > 0) {
            animation = "animation.guardian_" + guardianId + ".strike";
            animationTime = (18 - attackTicks) / 20.0F;
        } else if (limbSwingAmount > 0.12F) {
            animation = "animation.guardian_" + guardianId + ".advance";
            animationTime = ageInTicks / 20.0F;
        } else {
            animation = "animation.guardian_" + guardianId + ".idle";
            animationTime = ageInTicks / 20.0F;
        }
        BlockbenchAnimationPlayer.apply("guardian_" + guardianId, animation, animationTime, Map.of(
                "torso", torso, "head", head, "left_arm", leftArm,
                "right_arm", rightArm, "left_leg", leftLeg, "right_leg", rightLeg, "core", core));
    }
}
