package com.example.devour.client.render;

import com.example.devour.entity.AbstractSwallowerEntity;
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
    @Override public void setupAnim(T entity,float limbSwing,float limbSwingAmount,float age,float netHeadYaw,float headPitch){
        head.yRot=netHeadYaw*Mth.DEG_TO_RAD;head.xRot=headPitch*Mth.DEG_TO_RAD;
        int phase = entity.phase();
        float open = phase == 1 ? 0.35f : phase == 2 ? 1f : phase == 3 ? 0.4f : phase == 5 ? 0.85f : 0f;
        jaw.xRot = open * 0.75f;
        neckBulge.visible = phase == 3;
        if (phase == 3) {
            float t = entity.swallowProgress();
            neckBulge.y = Mth.lerp(t, -1.5f, 6.5f);
            float scale = 0.85f + 0.25f * Mth.sin(t * Mth.PI);
            neckBulge.xScale = scale; neckBulge.yScale = scale; neckBulge.zScale = scale;
        }
        ModelPart hair=root.getChild("hair");hair.yRot=head.yRot;hair.xRot=head.xRot;
        boolean serpentine=entity.isSerpentine();tail1.visible=serpentine;rightLeg.visible=!serpentine;leftLeg.visible=!serpentine;
        rightArm.xRot=Mth.cos(limbSwing*0.6662f+Mth.PI)*limbSwingAmount*0.9f;leftArm.xRot=Mth.cos(limbSwing*0.6662f)*limbSwingAmount*0.9f;
        rightArm.zRot=-0.08f;leftArm.zRot=0.08f;
        if(serpentine){boolean coil=entity.coiling();float sway=coil?0.05f:0.22f;ModelPart[] tail={tail1,tail2,tail3,tail4};
            for(int i=0;i<tail.length;i++){tail[i].xRot=(coil?1.15f:0.5f)+Mth.sin(age*0.08f+i)*0.05f;tail[i].yRot=Mth.sin(limbSwing*0.35f+i*0.9f)*sway+(coil?0.75f:0f);}}
        else{rightLeg.xRot=Mth.cos(limbSwing*0.6662f)*limbSwingAmount*1.2f;leftLeg.xRot=Mth.cos(limbSwing*0.6662f+Mth.PI)*limbSwingAmount*1.2f;}
        float fullness=Math.min(entity.fullness(),1.3f);belly.xScale=1f+0.45f*fullness;belly.yScale=1f+0.35f*fullness;belly.zScale=1f+1.25f*fullness;belly.z=2f-2f*belly.zScale;
    }
}
