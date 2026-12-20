package com.example.devour.client.render;

import com.example.devour.entity.AbstractSwallowerEntity;
import com.example.devour.prey.PreyData;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SwallowerModel<T extends AbstractSwallowerEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(new ResourceLocation("devour","swallower"),"main");
    private final ModelPart root,body,head,jaw,neckBulge,belly,rightArm,leftArm,rightLeg,leftLeg,tail1,tail2,tail3,tail4;
    public SwallowerModel(ModelPart root){this.root=root;body=root.getChild("body");belly=body.getChild("belly");neckBulge=body.getChild("neck_bulge");head=root.getChild("head");jaw=head.getChild("jaw");rightArm=root.getChild("right_arm");leftArm=root.getChild("left_arm");rightLeg=root.getChild("right_leg");leftLeg=root.getChild("left_leg");tail1=root.getChild("tail1");tail2=tail1.getChild("tail2");tail3=tail2.getChild("tail3");tail4=tail3.getChild("tail4");}
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32,32).addBox(-4,0,-2,8,12,4), PartPose.ZERO);
        body.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(32,32).addBox(-4,-4,-2,8,8,4), PartPose.offset(0,8,0));
        body.addOrReplaceChild("neck_bulge", CubeListBuilder.create().texOffs(32,32).addBox(-2.5f,-2.5f,-2.5f,5,5,5), PartPose.offset(0,0,-1.5f));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0,0).addBox(-4,-8,-4,8,8,8), PartPose.ZERO);
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0,48).addBox(-3.5f,0,-5,7,2.5f,6), PartPose.offset(0,-1,1));
        root.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(64,0).addBox(-4.5f,-8.5f,-4.5f,9,9,9), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(80,32).addBox(-3,-2,-2,4,12,4), PartPose.offset(-5,2,0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(64,96).addBox(-1,-2,-2,4,12,4), PartPose.offset(5,2,0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0,32).addBox(-2,0,-2,4,12,4), PartPose.offset(-1.9f,12,0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32,96).addBox(-2,0,-2,4,12,4), PartPose.offset(1.9f,12,0));
        PartDefinition t1 = root.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0,64).addBox(-3.5f,0,-3.5f,7,8,7), PartPose.offset(0,12,0));
        PartDefinition t2 = t1.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(0,64).addBox(-3,0,-3,6,8,6), PartPose.offset(0,8,0));
        PartDefinition t3 = t2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(0,64).addBox(-2.5f,0,-2.5f,5,8,5), PartPose.offset(0,8,0));
        t3.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(0,64).addBox(-1.5f,0,-1.5f,3,7,3), PartPose.offset(0,8,0));
        return LayerDefinition.create(mesh,128,128);
    }
    @Override public ModelPart root(){return root;}
    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        final int phase = entity.phase();
        final float progress = entity.phaseProgress();
        final float breath = Mth.sin(age * 0.075f);
        final float idleSway = Mth.sin(age * 0.045f);
        final float walk = Mth.clamp(limbSwingAmount, 0f, 1f);

        // Reset every animated part first; this keeps transitions clean when phases change.
        body.xRot = 0f;
        body.yRot = 0f;
        body.zRot = 0f;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.zRot = 0f;
        jaw.xRot = 0f;
        jaw.yRot = 0f;
        jaw.zRot = 0f;
        neckBulge.visible = false;
        neckBulge.setPos(0f, 0f, -1.5f);
        neckBulge.xScale = neckBulge.yScale = neckBulge.zScale = 1f;

        rightArm.xRot = Mth.cos(limbSwing * 0.6662f + Mth.PI) * walk * 0.45f;
        leftArm.xRot = Mth.cos(limbSwing * 0.6662f) * walk * 0.45f;
        rightArm.yRot = leftArm.yRot = 0f;
        rightArm.zRot = -0.08f;
        leftArm.zRot = 0.08f;

        rightLeg.xRot = Mth.cos(limbSwing * 0.6662f) * walk * 1.05f;
        leftLeg.xRot = Mth.cos(limbSwing * 0.6662f + Mth.PI) * walk * 1.05f;
        rightLeg.yRot = leftLeg.yRot = 0f;
        rightLeg.zRot = leftLeg.zRot = 0f;

        boolean serpentine = entity.isSerpentine();
        tail1.visible = serpentine;
        rightLeg.visible = !serpentine;
        leftLeg.visible = !serpentine;

        // Calm idle breathing is present during all phases.
        body.yRot = idleSway * 0.018f;
        body.zRot = Mth.sin(age * 0.055f) * 0.012f;
        head.yRot += idleSway * 0.025f;
        head.xRot += breath * 0.018f;
        float jawOpen = 0f;
        float gulpPulse = 0f;
        float swallowAmount = 0f;

        switch (phase) {
            case PreyData.GRAB -> {
                // Reach forward, lean in and form a loose coil around the target.
                float reach = smooth(0.05f, 0.72f, progress);
                float lift = smooth(0.35f, 1f, progress);
                body.xRot = 0.16f * reach * (1f - lift * 0.75f);
                head.xRot += -0.14f * lift;
                jawOpen = 0.18f + 0.17f * reach;
                rightArm.xRot = -1.35f * reach - 0.45f * lift + Mth.sin(age * 0.55f) * 0.035f;
                leftArm.xRot = -1.35f * reach - 0.45f * lift - Mth.sin(age * 0.55f) * 0.035f;
                rightArm.zRot = -0.08f * reach;
                leftArm.zRot = 0.08f * reach;
                if (!serpentine) {
                    rightLeg.xRot += 0.06f * reach;
                    leftLeg.xRot -= 0.06f * reach;
                }
                swallowAmount = reach;
            }
            case PreyData.MOUTH -> {
                // The head and jaw open clearly; both arms move towards the mouth.
                float open = smooth(0f, 0.35f, progress);
                float feed = smooth(0.20f, 1f, progress);
                body.xRot = Mth.lerp(open, 0.04f, -0.06f);
                head.xRot += Mth.lerp(open, -0.14f, -0.22f);
                jawOpen = open;
                rightArm.xRot = Mth.lerp(feed, -1.80f, -1.52f);
                leftArm.xRot = Mth.lerp(feed, -1.80f, -1.52f);
                rightArm.zRot = -0.10f;
                leftArm.zRot = 0.10f;
                swallowAmount = 1f;
            }
            case PreyData.THROAT -> {
                // Three distinct, gently spaced swallowing pulses travel down the neck.
                float p1 = pulse(progress, 0.00f, 0.33f);
                float p2 = pulse(progress, 0.34f, 0.67f);
                float p3 = pulse(progress, 0.68f, 0.96f);
                gulpPulse = Math.max(p1, Math.max(p2, p3));
                float g1 = smooth(0.00f, 0.33f, progress);
                float g2 = smooth(0.34f, 0.67f, progress);
                float g3 = smooth(0.68f, 0.96f, progress);
                float feed = (g1 + g2 + g3) / 3f;
                float closeJaw = smooth(0.90f, 0.99f, progress);
                jawOpen = 1f - closeJaw;
                body.xRot = Mth.lerp(feed, -0.06f, -0.14f);
                head.xRot += -0.22f * jawOpen - gulpPulse * 0.09f;
                neckBulge.visible = gulpPulse > 0.045f;
                neckBulge.setPos(0f, Mth.lerp(feed, -1.5f, 4.5f), -1.5f + gulpPulse * 0.05f);
                float neckScale = 0.75f + gulpPulse * 0.45f;
                neckBulge.xScale = neckScale;
                neckBulge.yScale = neckScale;
                neckBulge.zScale = neckScale;
                float toBelly = smooth(0.84f, 1f, progress);
                float armPose = Mth.lerp(feed, -1.52f, -1.05f) * (1f - toBelly) - 0.68f * toBelly;
                rightArm.xRot = armPose;
                leftArm.xRot = armPose;
                rightArm.zRot = Mth.lerp(toBelly, -0.10f, -0.32f);
                leftArm.zRot = Mth.lerp(toBelly, 0.10f, 0.32f);
                swallowAmount = feed;
            }
            case PreyData.STOMACH -> {
                // Settled pose: hands rest near the abdomen, with soft breathing and weight shifts.
                body.xRot = -0.14f + Mth.sin(age * 0.10f) * 0.02f;
                head.yRot += Mth.sin(age * 0.055f) * 0.10f;
                head.xRot += 0.10f + Mth.sin(age * 0.09f) * 0.03f;
                rightArm.xRot = -0.68f + Mth.sin(age * 0.13f) * 0.10f;
                leftArm.xRot = -0.68f - Mth.sin(age * 0.13f) * 0.10f;
                rightArm.zRot = -0.32f - Mth.cos(age * 0.13f) * 0.06f;
                leftArm.zRot = 0.32f + Mth.cos(age * 0.13f) * 0.06f;
                if (!serpentine) {
                    rightLeg.xRot += Mth.sin(age * 0.07f) * 0.025f;
                    leftLeg.xRot -= Mth.sin(age * 0.07f) * 0.025f;
                }
                swallowAmount = 1f;
            }
            case PreyData.SPIT -> {
                // A short, readable recoil and release pose.
                float release = 1f - progress;
                body.xRot = 0.08f * release;
                head.xRot += -0.08f * release;
                jawOpen = 0.82f * release;
                rightArm.xRot = -0.55f * release;
                leftArm.xRot = -0.55f * release;
                rightArm.zRot = -0.28f * release;
                leftArm.zRot = 0.28f * release;
                swallowAmount = release;
            }
            default -> {
                // Ordinary idle/walk pose.
                body.xRot = breath * 0.012f;
                rightArm.xRot += breath * 0.018f;
                leftArm.xRot -= breath * 0.018f;
            }
        }

        jaw.xRot = jawOpen * 0.75f;

        // Keep the hair cap aligned with the head although it is a separate root part.
        ModelPart hair = root.getChild("hair");
        hair.xRot = head.xRot;
        hair.yRot = head.yRot;
        hair.zRot = head.zRot;
        hair.setPos(head.x, head.y, head.z);

        // The extra belly shell grows with fullness, then gently moves during the long hold.
        float fullness = Mth.clamp(entity.fullness(), 0f, 1.3f);
        float bellyBreath = phase == PreyData.STOMACH ? Mth.sin(age * 0.105f) : breath * 0.25f;
        float bellyPulse = phase == PreyData.STOMACH ? Mth.sin(age * 0.24f) * 0.018f : gulpPulse * 0.025f;
        float sx = 1f + 0.45f * fullness + bellyBreath * 0.018f + bellyPulse;
        float sy = 1f + 0.35f * fullness - bellyBreath * 0.012f - bellyPulse * 0.5f;
        float sz = 1f + 1.25f * fullness + bellyBreath * 0.025f + bellyPulse;
        belly.visible = fullness > 0.015f || phase == PreyData.THROAT || phase == PreyData.STOMACH;
        belly.setPos(0f, 8f, 2f - 2f * sz);
        belly.xScale = sx;
        belly.yScale = sy;
        belly.zScale = sz;

        // Lamia and Naga share a segmented tail but use a flowing, phase-aware wave.
        if (serpentine) {
            ModelPart[] tail = {tail1, tail2, tail3, tail4};
            float tailAmp = phase == PreyData.GRAB ? 0.12f
                    : phase == PreyData.THROAT ? 0.17f
                    : phase == PreyData.STOMACH ? 0.10f : 0.22f;
            float coil = phase == PreyData.GRAB ? 0.62f * swallowAmount
                    : phase == PreyData.THROAT ? 0.18f * gulpPulse : 0f;
            for (int i = 0; i < tail.length; i++) {
                float along = 1f - i * 0.17f;
                float wave = Mth.sin(age * (phase == PreyData.STOMACH ? 0.075f : 0.09f) - i * 0.72f);
                tail[i].xRot = 0.25f + coil * along + wave * tailAmp * 0.45f;
                tail[i].yRot = Mth.sin(age * 0.065f - i * 0.68f) * tailAmp + coil * along * 0.55f;
                tail[i].zRot = Mth.cos(age * 0.055f - i * 0.52f) * tailAmp * 0.25f;
            }
        }

        // Gluttoness keeps a planted stance while leaning into the action.
        if (!serpentine && phase != 0) {
            rightLeg.xRot += Mth.sin(age * 0.08f) * 0.018f;
            leftLeg.xRot -= Mth.sin(age * 0.08f) * 0.018f;
        }
    }

    private static float smooth(float start, float end, float value) {
        float t = Mth.clamp((value - start) / Math.max(0.0001f, end - start), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static float pulse(float progress, float start, float end) {
        float t = Mth.clamp((progress - start) / Math.max(0.0001f, end - start), 0f, 1f);
        return Mth.sin(t * Mth.PI);
    }
}
