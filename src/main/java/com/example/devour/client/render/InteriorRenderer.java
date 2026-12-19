package com.example.devour.client.render;

import com.example.devour.client.DevourTextures;
import com.example.devour.prey.PreyData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class InteriorRenderer {
    private static final int WALL=0xE0A03A4C, WALL_DARK=0xE070202E, ACID=0x9070C060, COIL=0xFF3E7F63;
    public static void render(PoseStack pose, MultiBufferSource buffer, Player player, PreyData data, float partialTick) {
        float time=(player.tickCount+partialTick)*0.05f, progress=data.progress();
        VertexConsumer consumer=buffer.getBuffer(RenderType.entityTranslucent(DevourTextures.white())); int light=LightTexture.FULL_BRIGHT;
        pose.pushPose();
        switch(data.phase) {
            case 1 -> { float tight=Mth.lerp(progress,1.15f,0.55f); for(int i=0;i<3;i++){float y=-0.55f+i*0.42f+Mth.sin(time+i)*0.03f; MeshDraw.torus(pose,consumer,y,tight-i*0.06f,0.11f,COIL,light);} }
            case 2 -> {
                float slide=Mth.lerp(progress,0f,2.2f); float[][] spine=new float[9][3];
                for(int i=0;i<9;i++){float z=0.6f-i*0.42f+slide; spine[i]=new float[]{Mth.sin(i*0.6f+time)*0.05f,Mth.cos(i*0.5f+time)*0.04f,z};}
                MeshDraw.tube(pose,consumer,spine,Mth.lerp(progress,0.42f,0.30f),WALL,light);
                MeshDraw.torus(pose,consumer,0f,Mth.lerp(progress,0.34f,0.05f),0.07f,WALL_DARK,light);
            }
            case 3 -> {
                float pulse=1f+0.045f*Mth.sin(time*2.4f), shrink=Mth.lerp(data.digest,0.78f,0.58f);
                MeshDraw.sphere(pose,consumer,0f,-0.05f,0f,shrink*pulse,shrink*0.85f*pulse,shrink*pulse,WALL,light,0.07f,time*1.6f);
                MeshDraw.sphere(pose,consumer,0f,-0.05f,0f,shrink*1.06f,shrink*0.92f,shrink*1.06f,WALL_DARK,light,0.10f,time*1.1f+2f);
                MeshDraw.disc(pose,consumer,-shrink*0.55f+0.05f*Mth.sin(time),shrink*0.85f,ACID,light,0.02f,time*3f);
                for(int i=0;i<7;i++){float phase=(time*0.5f+i*0.37f)%1f, angle=i*2.1f, radius=0.18f+0.12f*Mth.sin(i+time);
                    MeshDraw.sphere(pose,consumer,Mth.cos(angle)*radius,-shrink*0.5f+phase*shrink,Mth.sin(angle)*radius,0.022f,0.022f,0.022f,0x80E0F0D0,light,0f,time);}
                MeshDraw.torus(pose,consumer,shrink*0.72f,0.10f,0.035f,0xFFE0C0A0,light);
            }
            case 4 -> { float open=Mth.lerp(progress,0.08f,0.6f); MeshDraw.tube(pose,consumer,new float[][]{{0,0,0.5f},{0,0,-0.6f},{0,0,-1.6f}},Mth.lerp(progress,0.3f,0.55f),WALL,light); MeshDraw.sphere(pose,consumer,0,0,-1.8f,open,open,open*0.3f,0xC0FFF0D0,light,0f,time); }
            default -> { }
        }
        pose.popPose();
    }
}
