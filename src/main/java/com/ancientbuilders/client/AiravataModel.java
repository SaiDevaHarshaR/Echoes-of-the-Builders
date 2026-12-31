package com.ancientbuilders.client;

import com.ancientbuilders.entity.AiravataEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Simple custom elephant rig with four separate tusks and animated flight wings. */
public final class AiravataModel extends HierarchicalModel<AiravataEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("ancientbuilders", "airavata"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart trunk;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftBackLeg;
    private final ModelPart rightBackLeg;

    public AiravataModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        trunk = root.getChild("trunk");
        leftWing = root.getChild("left_wing");
        rightWing = root.getChild("right_wing");
        leftFrontLeg = root.getChild("left_front_leg");
        rightFrontLeg = root.getChild("right_front_leg");
        leftBackLeg = root.getChild("left_back_leg");
        rightBackLeg = root.getChild("right_back_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -9.0F, -13.0F, 16.0F, 18.0F, 26.0F), PartPose.offset(0.0F, 13.0F, 1.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-6.0F, -7.0F, -8.0F, 12.0F, 13.0F, 10.0F), PartPose.offset(0.0F, 8.0F, -11.0F));
        root.addOrReplaceChild("trunk", CubeListBuilder.create().texOffs(48, 48)
                .addBox(-2.0F, -1.0F, -2.0F, 4.0F, 13.0F, 4.0F), PartPose.offset(0.0F, 13.0F, -19.0F));
        // Four tusks: left/right upper pair and left/right lower pair.
        root.addOrReplaceChild("tusk_left_upper", CubeListBuilder.create().texOffs(72, 48)
                .addBox(0.0F, -2.0F, -1.0F, 2.0F, 2.0F, 7.0F), PartPose.offset(4.0F, 8.0F, -18.0F));
        root.addOrReplaceChild("tusk_right_upper", CubeListBuilder.create().texOffs(72, 58)
                .addBox(-2.0F, -2.0F, -1.0F, 2.0F, 2.0F, 7.0F), PartPose.offset(-4.0F, 8.0F, -18.0F));
        root.addOrReplaceChild("tusk_left_lower", CubeListBuilder.create().texOffs(72, 68)
                .addBox(0.0F, -1.0F, -1.0F, 2.0F, 2.0F, 6.0F), PartPose.offset(4.0F, 12.0F, -18.0F));
        root.addOrReplaceChild("tusk_right_lower", CubeListBuilder.create().texOffs(72, 78)
                .addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 6.0F), PartPose.offset(-4.0F, 12.0F, -18.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 84)
                .addBox(0.0F, -1.0F, -8.0F, 2.0F, 2.0F, 16.0F), PartPose.offset(8.0F, 6.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(40, 84)
                .addBox(-2.0F, -1.0F, -8.0F, 2.0F, 2.0F, 16.0F), PartPose.offset(-8.0F, 6.0F, 0.0F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 5.0F), PartPose.offset(5.0F, 18.0F, -7.0F));
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(96, 16)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 5.0F), PartPose.offset(-5.0F, 18.0F, -7.0F));
        root.addOrReplaceChild("left_back_leg", CubeListBuilder.create().texOffs(96, 32)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 5.0F), PartPose.offset(5.0F, 18.0F, 8.0F));
        root.addOrReplaceChild("right_back_leg", CubeListBuilder.create().texOffs(96, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 5.0F), PartPose.offset(-5.0F, 18.0F, 8.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(AiravataEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.35F;
        trunk.xRot = -0.12F + Mth.sin(ageInTicks * 0.045F) * 0.08F;
        float flap = Mth.sin(ageInTicks * 0.19F) * 0.30F;
        leftWing.zRot = flap;
        rightWing.zRot = -flap;
        float stride = Mth.cos(limbSwing * 0.55F) * limbSwingAmount * 0.28F;
        leftFrontLeg.xRot = stride;
        rightFrontLeg.xRot = -stride;
        leftBackLeg.xRot = -stride;
        rightBackLeg.xRot = stride;
    }
}
