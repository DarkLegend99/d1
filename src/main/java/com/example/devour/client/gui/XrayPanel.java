package com.example.devour.client.gui;

import com.example.devour.capability.DevourCapabilities;
import com.example.devour.client.BellyVisuals;
import com.example.devour.client.DevourTextures;
import com.example.devour.client.render.MeshDraw;
import com.example.devour.stomach.StomachContent;
import com.example.devour.stomach.StomachData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import java.util.List;

public class XrayPanel implements IGuiOverlay {
    public enum Mode { AUTO, ALWAYS, OFF }
    public static Mode mode=Mode.AUTO;
    private static final int WIDTH=118, HEIGHT=226;
    private PlayerModel<AbstractClientPlayer> model;
    private ModelPart belly;

    @Override public void render(ForgeGui gui,GuiGraphics graphics,float partialTick,int screenWidth,int screenHeight){
        Minecraft mc=Minecraft.getInstance(); if(mc.options.hideGui||mc.player==null||mc.level==null||mode==Mode.OFF)return;
        StomachData stomach=mc.player.getCapability(DevourCapabilities.STOMACH).resolve().orElse(null);
        if(stomach==null||(mode==Mode.AUTO&&stomach.contents().isEmpty()))return;
        Font font=mc.font;int x=8,y=(screenHeight-HEIGHT)/2;
        graphics.fill(x,y,x+WIDTH,y+HEIGHT,0xC80B0B12);graphics.fill(x,y,x+WIDTH,y+1,0xFF3A4A63);graphics.fill(x,y+HEIGHT-1,x+WIDTH,y+HEIGHT,0xFF3A4A63);
        graphics.drawString(font,Component.translatable("gui.devour.xray"),x+6,y+5,0x9FD8FF,false);
        float fullness=Mth.clamp(BellyVisuals.get(mc.player,partialTick),0f,1.35f),time=(mc.player.tickCount+partialTick)*0.05f;
        graphics.flush();render3d(graphics,mc,x+WIDTH/2f,y+96,3.35f,time,fullness,stomach.contents());graphics.flush();
        int barY=y+176;graphics.fill(x+6,barY,x+WIDTH-6,barY+6,0xFF202028);float fraction=Math.min(1f,fullness);
        graphics.fill(x+6,barY,x+6+Math.round((WIDTH-12)*fraction),barY+6,fraction<0.6f?0xFF6FCF6F:fraction<0.9f?0xFFE0B040:0xFFE06040);
        graphics.drawString(font,Component.translatable("gui.devour.fullness",Math.round(fullness*100)),x+6,barY+9,0xAAAAAA,false);
        List<StomachContent> list=stomach.contents();
        for(int i=0;i<Math.min(3,list.size());i++){StomachContent c=list.get(list.size()-1-i);String stage=Component.translatable("gui.devour.stage."+c.stage.name().toLowerCase()).getString();
            graphics.drawString(font,font.plainSubstrByWidth(c.name,52),x+6,y+196+i*10,0xDDDDDD,false);graphics.drawString(font,stage+" "+Math.round(c.progress()*100)+"%",x+62,y+196+i*10,0x88CCEE,false);}
        if(list.isEmpty())graphics.drawString(font,Component.translatable("gui.devour.empty"),x+6,y+196,0x777777,false);
    }

    private void render3d(GuiGraphics graphics,Minecraft mc,float centerX,float centerY,float scale,float time,float fullness,List<StomachContent> contents){
        if(model==null)model=new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER),false);
        AbstractClientPlayer player=mc.player;model.young=false;model.crouching=false;model.swimAmount=0f;model.attackTime=0f;
        model.setupAnim(player,0f,0f,0f,0f,0f);model.head.xRot=0;model.head.yRot=0;model.leftArm.xRot=0;model.rightArm.xRot=0;
        model.leftArm.zRot=0.06f;model.rightArm.zRot=-0.06f;model.leftLeg.xRot=0;model.rightLeg.xRot=0;model.body.xRot=0;model.body.yRot=0;
        PoseStack pose=graphics.pose();MultiBufferSource.BufferSource buffer=mc.renderBuffers().bufferSource();int light=LightTexture.FULL_BRIGHT;
        RenderSystem.enableDepthTest();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(1f,1f,1f,1f);
        pose.pushPose();pose.translate(centerX,centerY,300f);pose.scale(scale,-scale,scale);pose.mulPose(Axis.YP.rotationDegrees(25f+Mth.sin(time*0.35f)*35f));pose.translate(0f,-8f,0f);
        VertexConsumer organs=buffer.getBuffer(RenderType.entityTranslucent(DevourTextures.white()));float pulse=0.5f+0.5f*Mth.sin(time*2.2f);
        MeshDraw.sphere(pose,organs,-2.6f,3.6f,-0.4f,1.9f,3.0f,1.5f,0x5060A0D0,light,0.03f,time);
        MeshDraw.sphere(pose,organs,2.6f,3.6f,-0.4f,1.9f,3.0f,1.5f,0x5060A0D0,light,0.03f,time+1f);
        MeshDraw.sphere(pose,organs,0.7f,4.2f,-1.2f,1.1f,1.2f,1.0f,0xA0D04050,light,0.08f,time*3f);
        MeshDraw.tube(pose,organs,new float[][]{{0,-3.5f,-1.2f},{0,0.5f,-1.1f},{0,4f,-1.3f},{-1f,6f,-1.6f}},0.85f,0xC0E0A0B0,light);
        float stomachX=-1f,stomachY=8f,stomachZ=-1f-1.6f*fullness;
        float rx=3f+2.2f*fullness,ry=3.2f+1.7f*fullness,rz=2f+2.4f*fullness;
        MeshDraw.sphere(pose,organs,stomachX,stomachY,stomachZ,rx,ry,rz,0xB0C05060,light,0.05f+0.03f*pulse,time);
        MeshDraw.tube(pose,organs,new float[][]{{stomachX+1f,stomachY+ry*0.8f,stomachZ},{2.4f,11f,-1f},{-2.4f,11.8f,-1f},{2.4f,12.6f,-1f},{-2.4f,13.4f,-1f},{1.6f,14.2f,-1f},{0f,15f,-0.6f}},0.95f,0xC0C08060,light);
        buffer.endBatch();
        VertexConsumer prey=buffer.getBuffer(RenderType.entityTranslucent(DevourTextures.white()));
        for(StomachContent content:contents){float[] position=preyPosition(content,stomachX,stomachY,stomachZ,rx,ry,time);float relative=content.mass<=0?0:content.currentMass()/content.mass;float radius=0.9f+1.5f*relative*Math.min(1.4f,content.mass);
            MeshDraw.sphere(pose,prey,position[0],position[1],position[2],radius,radius,radius,mobColor(content),light,0.06f,time*2f);}
        buffer.endBatch();
        VertexConsumer skin=buffer.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        model.renderToBuffer(pose,skin,light,OverlayTexture.NO_OVERLAY,0.75f,0.85f,1f,0.30f);
        float sx=1f+0.42f*fullness,sy=1f+0.34f*fullness,sz=1f+1.20f*fullness;
        if(belly==null){MeshDefinition mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("belly",CubeListBuilder.create().texOffs(16,16).addBox(-4f,-4f,-2f,8f,8f,4f),PartPose.ZERO);belly=mesh.getRoot().bake(64,64).getChild("belly");}
        pose.pushPose();model.body.translateAndRotate(pose);belly.setPos(0f,8f,2f-2f*sz);belly.xScale=sx;belly.yScale=sy;belly.zScale=sz;
        belly.render(pose,skin,light,OverlayTexture.NO_OVERLAY,0.75f,0.85f,1f,0.30f);pose.popPose();
        buffer.endBatch();pose.popPose();RenderSystem.disableDepthTest();
    }
    private static float[] preyPosition(StomachContent c,float sx,float sy,float sz,float rx,float ry,float time){float progress=c.progress();return switch(c.stage){
        case TRANSIT->new float[]{Mth.lerp(progress,0f,sx),Mth.lerp(progress,-3.5f,sy-ry*0.5f),Mth.lerp(progress,-1.2f,sz)};
        case STOMACH->{float angle=-1.57f+progress*9.4f+time;yield new float[]{sx+Mth.cos(angle)*rx*0.45f,sy+Mth.sin(angle)*ry*0.4f,sz+Mth.cos(angle*0.7f)*0.8f};}
        case ABSORB->new float[]{2.4f*Mth.sin(progress*12f),11f+progress*4f,-1f};};}
    private static int mobColor(StomachContent content){EntityType<?> type=BuiltInRegistries.ENTITY_TYPE.get(content.type);SpawnEggItem egg=ForgeSpawnEggItem.fromEntityType(type);int base=egg==null?0x80C080:egg.getColor(0);return 0xC0000000|(base&0xFFFFFF);}
}
