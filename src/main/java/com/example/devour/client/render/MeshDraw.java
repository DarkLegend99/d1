package com.example.devour.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class MeshDraw {
    public static void sphere(PoseStack pose, VertexConsumer consumer, float cx, float cy, float cz,
                              float rx, float ry, float rz, int argb, int light, float wobble, float time) {
        int lat = 10, lon = 14;
        for (int i = 0; i < lat; i++) {
            float t0 = (float)Math.PI * i / lat, t1 = (float)Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = 2f * (float)Math.PI * j / lon, p1 = 2f * (float)Math.PI * (j + 1) / lon;
                quad(pose, consumer, point(cx,cy,cz,rx,ry,rz,t0,p0,wobble,time), point(cx,cy,cz,rx,ry,rz,t0,p1,wobble,time),
                        point(cx,cy,cz,rx,ry,rz,t1,p1,wobble,time), point(cx,cy,cz,rx,ry,rz,t1,p0,wobble,time), argb, light);
            }
        }
    }
    private static float[] point(float cx,float cy,float cz,float rx,float ry,float rz,float t,float p,float w,float time) {
        float k = 1f + w * Mth.sin(3f*p + 2f*t + time);
        return new float[]{cx+rx*k*Mth.sin(t)*Mth.cos(p), cy+ry*k*Mth.cos(t), cz+rz*k*Mth.sin(t)*Mth.sin(p)};
    }
    public static void tube(PoseStack pose, VertexConsumer consumer, float[][] points, float radius, int argb, int light) {
        if (points.length < 2) return;
        int sides = 10; float[][] previous = null;
        for (int i = 0; i < points.length; i++) {
            float[] direction = i == 0 ? sub(points[1], points[0]) : i == points.length-1 ? sub(points[i], points[i-1]) : sub(points[i+1], points[i-1]);
            float[] up = Math.abs(direction[1]) > 0.95f ? new float[]{1,0,0} : new float[]{0,1,0};
            float[] a = norm(cross(direction, up)), b = norm(cross(direction, a));
            float[][] ring = new float[sides][3];
            for (int s=0; s<sides; s++) {
                float angle = 2f*(float)Math.PI*s/sides, ca=Mth.cos(angle)*radius, sa=Mth.sin(angle)*radius;
                ring[s] = new float[]{points[i][0]+a[0]*ca+b[0]*sa, points[i][1]+a[1]*ca+b[1]*sa, points[i][2]+a[2]*ca+b[2]*sa};
            }
            if (previous != null) for (int s=0; s<sides; s++) { int next=(s+1)%sides; quad(pose,consumer,previous[s],previous[next],ring[next],ring[s],argb,light); }
            previous = ring;
        }
    }
    public static void torus(PoseStack pose, VertexConsumer consumer, float cy, float majorRadius, float minorRadius, int argb, int light) {
        int major=22, minor=7;
        for (int i=0;i<major;i++) { float u0=2f*(float)Math.PI*i/major,u1=2f*(float)Math.PI*(i+1)/major;
            for (int j=0;j<minor;j++) { float v0=2f*(float)Math.PI*j/minor,v1=2f*(float)Math.PI*(j+1)/minor;
                quad(pose,consumer,torusPoint(cy,majorRadius,minorRadius,u0,v0),torusPoint(cy,majorRadius,minorRadius,u0,v1),torusPoint(cy,majorRadius,minorRadius,u1,v1),torusPoint(cy,majorRadius,minorRadius,u1,v0),argb,light);
            }
        }
    }
    private static float[] torusPoint(float cy,float R,float r,float u,float v) { float rr=R+r*Mth.cos(v); return new float[]{rr*Mth.cos(u),cy+r*Mth.sin(v),rr*Mth.sin(u)}; }
    public static void disc(PoseStack pose, VertexConsumer consumer, float cy, float radius, int argb, int light, float ripple, float time) {
        int segments=26;
        for (int i=0;i<segments;i++) {
            float a0=2f*(float)Math.PI*i/segments,a1=2f*(float)Math.PI*(i+1)/segments;
            float w0=ripple*Mth.sin(time+i*0.7f),w1=ripple*Mth.sin(time+(i+1)*0.7f);
            quad(pose,consumer,new float[]{0,cy,0},new float[]{radius*Mth.cos(a0),cy+w0,radius*Mth.sin(a0)},new float[]{radius*Mth.cos(a1),cy+w1,radius*Mth.sin(a1)},new float[]{radius*Mth.cos(a1),cy+w1,radius*Mth.sin(a1)},argb,light);
        }
    }
    private static void quad(PoseStack pose, VertexConsumer consumer, float[] a,float[] b,float[] c,float[] d,int argb,int light) {
        Matrix4f matrix=pose.last().pose(); Matrix3f normalMatrix=pose.last().normal();
        float[] normal=norm(cross(sub(b,a),sub(d,a)));
        float alpha=((argb>>>24)&255)/255f, red=((argb>>>16)&255)/255f, green=((argb>>>8)&255)/255f, blue=(argb&255)/255f;
        for(float[] p:new float[][]{a,b,c,d}) consumer.vertex(matrix,p[0],p[1],p[2]).color(red,green,blue,alpha).uv(0.5f,0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(normalMatrix,normal[0],normal[1],normal[2]).endVertex();
    }
    private static float[] sub(float[] a,float[] b) { return new float[]{a[0]-b[0],a[1]-b[1],a[2]-b[2]}; }
    private static float[] cross(float[] a,float[] b) { return new float[]{a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]}; }
    private static float[] norm(float[] v) { float length=Mth.sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]); return length<1e-5f?new float[]{0,1,0}:new float[]{v[0]/length,v[1]/length,v[2]/length}; }
}
