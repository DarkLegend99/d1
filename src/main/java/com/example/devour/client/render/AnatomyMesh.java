package com.example.devour.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/** Stylized, non-photorealistic anatomy in player-model pixel units (Y down, front = -Z). */
public final class AnatomyMesh {
    private AnatomyMesh() {}

    public static float[][] stomachSpine(float full) {
        float k = 1f + 0.55f * full;
        return new float[][]{
                {-0.9f, 5.9f, -0.7f}, {-2.0f * k, 6.7f, -0.6f - 0.5f * full},
                {-2.1f * k, 8.0f, -0.7f - 0.9f * full}, {-1.2f * k, 9.2f, -0.6f - 0.7f * full},
                {0.4f, 9.6f, -0.5f}, {1.5f, 9.2f, -0.4f}};
    }

    public static float[] stomachRadii(float full) {
        float k = 1f + 0.75f * full;
        return new float[]{0.55f, 1.7f * k, 2.0f * k, 1.4f * k, 0.75f, 0.5f};
    }

    public static float[][] smallIntestine() {
        int n = 34;
        float[][] p = new float[n][3];
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            p[i] = new float[]{2.3f * Mth.sin(t * 11.5f), 10.3f + t * 3.4f, -0.5f + 0.45f * Mth.cos(t * 9f)};
        }
        return p;
    }

    public static float[][] colon() {
        return new float[][]{{2.9f, 14.0f, -0.3f}, {3.0f, 11.6f, -0.3f}, {2.9f, 9.9f, -0.3f},
                {1.0f, 9.5f, -0.4f}, {-1.2f, 9.6f, -0.4f}, {-2.9f, 10.1f, -0.3f},
                {-3.0f, 12.0f, -0.3f}, {-2.8f, 13.9f, -0.2f}, {-1.2f, 14.6f, -0.2f}, {0f, 15.1f, 0f}};
    }

    public static void drawOrgans(PoseStack pose, VertexConsumer vc, int light, float full, float time) {
        float beat = 1f + 0.09f * (float) Math.pow(Math.max(0, Mth.sin(time * 3.4f)), 6);
        float breath = 1f + 0.05f * Mth.sin(time * 0.9f);
        for (int i = 0; i < 12; i++)
            MeshDraw.box(pose, vc, 0f, 0.6f + i * 1.05f, 1.45f, 0.75f, 0.35f, 0.5f, 0x60E8E4D8, light);
        for (int i = 0; i < 6; i++)
            MeshDraw.torusArc(pose, vc, 1.4f + i * 0.95f, 3.3f - i * 0.12f, 0.22f,
                    (float) Math.PI * 0.15f, (float) Math.PI * 0.85f, 0x50E8E4D8, light);
        MeshDraw.ellipsoid(pose, vc, -2.0f, 3.6f, -0.2f, 1.7f * breath, 2.9f * breath, 1.4f, 0x8C6E8FA8, light, 0.03f, 0f, time);
        MeshDraw.ellipsoid(pose, vc, 2.0f, 3.6f, -0.2f, 1.7f * breath, 2.9f * breath, 1.4f, 0x8C6E8FA8, light, 0.03f, 0f, time + 1f);
        MeshDraw.ellipsoid(pose, vc, 0.9f, 4.1f, -1.0f, 1.05f * beat, 1.35f * beat, 0.95f * beat, 0xE0A8323C, light, 0.04f, 0f, time);
        MeshDraw.ellipsoid(pose, vc, -1.5f, 6.3f, -0.5f, 2.3f, 1.25f, 1.35f, 0xC0662A2E, light, 0.02f, 0f, time);
        MeshDraw.ellipsoid(pose, vc, -2.3f, 8.3f, 0.9f, 0.65f, 1.05f, 0.6f, 0xC07A3A34, light, 0.05f, 0f, time);
        MeshDraw.ellipsoid(pose, vc, 2.3f, 8.3f, 0.9f, 0.65f, 1.05f, 0.6f, 0xC07A3A34, light, 0.05f, 0f, time);
        MeshDraw.tube(pose, vc, new float[][]{{0f, -3.2f, -0.9f}, {0f, 0.4f, -0.8f}, {0.1f, 3.2f, -0.7f},
                {-0.4f, 5.2f, -0.7f}, {-0.9f, 5.9f, -0.7f}}, 0.5f, 0xD0C88C96, light);
        MeshDraw.swept(pose, vc, stomachSpine(full), stomachRadii(full), 0xD8B4515E, light, 12);
        MeshDraw.tube(pose, vc, smallIntestine(), 0.52f, 0xD0C08A72, light);
        MeshDraw.tube(pose, vc, colon(), 0.82f, 0xD09A6A56, light);
    }

    public static float[] preyPoint(float t, int stage, float full, float time) {
        if (stage == 0) return new float[]{Mth.lerp(t, 0f, -0.9f), Mth.lerp(t, -3.2f, 5.9f), Mth.lerp(t, -0.9f, -0.7f)};
        if (stage == 1) {
            float[][] sp = stomachSpine(full);
            float ang = t * 8.5f + time;
            float[] c = sp[2];
            return new float[]{c[0] + Mth.cos(ang), c[1] + Mth.sin(ang) * 0.9f, c[2] + Mth.cos(ang * 0.6f) * 0.5f};
        }
        float[][] gut = smallIntestine();
        float idx = Mth.clamp(t, 0f, 1f) * (gut.length - 1);
        int i = Math.min(gut.length - 2, (int) idx);
        float k = idx - i;
        return new float[]{Mth.lerp(k, gut[i][0], gut[i + 1][0]),
                Mth.lerp(k, gut[i][1], gut[i + 1][1]), Mth.lerp(k, gut[i][2], gut[i + 1][2])};
    }
}
