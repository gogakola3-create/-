package com.example.watcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

// Высокая худая фигура с очень длинными руками и маленькой головой, наклонённой вперёд
public class WatcherModel extends EntityModel<WatcherEntity> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(Watcher.MODID, "watcher"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public WatcherModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();

        r.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-3.0F, -9.0F, -2.5F, 6.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, -16.0F, 0.0F));

        r.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 16)
                        .addBox(-4.0F, -18.0F, -2.0F, 8.0F, 20.0F, 4.0F),
                PartPose.offset(0.0F, 2.0F, 0.0F));

        r.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 30.0F, 3.0F),
                PartPose.offset(5.0F, -14.0F, 0.0F));

        r.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 30.0F, 3.0F),
                PartPose.offset(-5.0F, -14.0F, 0.0F));

        r.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 22.0F, 3.0F),
                PartPose.offset(2.0F, 2.0F, 0.0F));

        r.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 22.0F, 3.0F),
                PartPose.offset(-2.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(WatcherEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F) + 0.35F;

        float sway = (float) Math.sin(ageInTicks * 0.05F) * 0.06F;
        this.leftArm.xRot = -0.25F + sway;
        this.rightArm.xRot = -0.25F - sway;
        this.leftArm.zRot = 0.08F;
        this.rightArm.zRot = -0.08F;

        this.leftLeg.xRot = (float) Math.cos(limbSwing * 0.6662F) * 0.8F * limbSwingAmount;
        this.rightLeg.xRot = (float) Math.cos(limbSwing * 0.6662F + Math.PI) * 0.8F * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
