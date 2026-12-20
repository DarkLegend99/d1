package com.example.devour.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Small immediate-mode helpers for the translucent anatomy meshes. */
public final class MeshDraw {
    private MeshDraw() {}

    public static void ellipsoid(PoseStack pose, VertexConsumer vc, float cx, float cy, float cz,
                                 float rx, float ry, float rz, int argb, int light,
                                 float ridge, float wave, float time) {
        int lat = 9, lon = 14;
        for (int i = 0; i < lat; i++) {
            float t0 = (float) Math.PI * i / lat, t1 = (float) Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = 2f * (float) Math.PI * j / lon, p1 = 2f * (float) Math.PI * (j + 1) / lon;
                quad(pose, vc,
                        sp(cx, cy, cz, rx, ry, rz, t0, p0, ridge, wave, time),
                        sp(cx, cy, cz, rx, ry, rz, t0, p1, ridge, wave, time),
                        sp(cx, cy, cz, rx, ry, rz, t1, p1, ridge, wave, time),
                        sp(cx, cy, cz, rx, ry, rz, t1, p0, ridge, wave, time), argb, light);
            }
        }
    }

    /** Mucosa with longitudinal folds, transverse folds and two travelling peristaltic waves. */
    public static void membrane(PoseStack pose, VertexConsumer vc, float cx, float cy, float cz,
                                float rx, float ry, float rz, int argb, int light,
                                float rugae, float waveAmp, float wavePos, int lat, int lon) {
        if (lat < 2 || lon < 3) return;
        for (int i = 0; i < lat; i++) {
            float t0 = (float) Math.PI * i / lat, t1 = (float) Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                float p0 = 2f * (float) Math.PI * j / lon, p1 = 2f * (float) Math.PI * (j + 1) / lon;
                quad(pose, vc,
                        mp(cx, cy, cz, rx, ry, rz, t0, p0, rugae, waveAmp, wavePos),
                        mp(cx, cy, cz, rx, ry, rz, t0, p1, rugae, waveAmp, wavePos),
                        mp(cx, cy, cz, rx, ry, rz, t1, p1, rugae, waveAmp, wavePos),
                        mp(cx, cy, cz, rx, ry, rz, t1, p0, rugae, waveAmp, wavePos), argb, light);
            }
        }
    }

    private static float[] mp(float cx, float cy, float cz, float rx, float ry, float rz,
                              float t, float p, float rugae, float amp, float wavePos) {
        float folds = 0.62f * Mth.sin(p * 9f + 0.7f * Mth.sin(t * 2.4f))
                + 0.38f * Mth.sin(t * 7f + 0.4f * Mth.cos(p * 3f));
        float w1 = (float) Math.exp(-Math.pow(t - wavePos, 2) / 0.055f);
        float w2 = (float) Math.exp(-Math.pow(t - wavePos + 1.15f, 2) / 0.085f);
        float k = 1f + rugae * folds - amp * w1 - amp * 0.65f * w2;
        return new float[]{cx + rx * k * Mth.sin(t) * Mth.cos(p),
                cy + ry * k * Mth.cos(t),
                cz + rz * k * Mth.sin(t) * Mth.sin(p)};
    }

    /** Backwards-compatible alias used by older render helpers. */
    public static void sphere(PoseStack pose, VertexConsumer vc, float cx, float cy, float cz,
                              float rx, float ry, float rz, int argb, int light, float wobble, float time) {
        ellipsoid(pose, vc, cx, cy, cz, rx, ry, rz, argb, light, wobble, 0f, time);
    }

    private static float[] sp(float cx, float cy, float cz, float rx, float ry, float rz,
                              float t, float p, float ridge, float wave, float time) {
        float k = 1f + ridge * Mth.sin(p * 7f + Mth.sin(t * 3f) * 0.8f)
                - wave * (float) Math.exp(-Math.pow(t - ((time * 0.35f) % 3.14f), 2) / 0.06f);
        return new float[]{cx + rx * k * Mth.sin(t) * Mth.cos(p),
                cy + ry * k * Mth.cos(t), cz + rz * k * Mth.sin(t) * Mth.sin(p)};
    }

    /** Variable-radius swept tube along a polyline. */
    public static void swept(PoseStack pose, VertexConsumer vc, float[][] pts, float[] radii,
                             int argb, int light, int sides) {
        if (pts == null || pts.length < 2 || radii == null || radii.length == 0 || sides < 3) return;
        float[][] prev = null;
        for (int i = 0; i < pts.length; i++) {
            float[] dir = i == 0 ? sub(pts[1], pts[0])
                    : i == pts.length - 1 ? sub(pts[i], pts[i - 1]) : sub(pts[i + 1], pts[i - 1]);
            float[] up = Math.abs(dir[1]) > 0.95f ? new float[]{1, 0, 0} : new float[]{0, 1, 0};
            float[] a = norm(cross(dir, up)), b = norm(cross(dir, a));
            float r = radii[Math.min(i, radii.length - 1)];
            float[][] ring = new float[sides][3];
            for (int s = 0; s < sides; s++) {
                float ang = 2f * (float) Math.PI * s / sides;
                float ca = Mth.cos(ang) * r, sa = Mth.sin(ang) * r;
                ring[s] = new float[]{pts[i][0] + a[0] * ca + b[0] * sa,
                        pts[i][1] + a[1] * ca + b[1] * sa,
                        pts[i][2] + a[2] * ca + b[2] * sa};
            }
            if (prev != null) for (int s = 0; s < sides; s++) {
                int n = (s + 1) % sides;
                quad(pose, vc, prev[s], prev[n], ring[n], ring[s], argb, light);
            }
            prev = ring;
        }
    }

    public static void tube(PoseStack pose, VertexConsumer vc, float[][] pts, float r, int argb, int light) {
        if (pts == null || pts.length < 2) return;
        float[] rr = new float[pts.length];
        java.util.Arrays.fill(rr, r);
        swept(pose, vc, pts, rr, argb, light, 8);
    }

    public static void torusArc(PoseStack pose, VertexConsumer vc, float cy, float R, float r,
                                float u0, float u1, int argb, int light) {
        int major = Math.max(4, (int) (Math.abs(u1 - u0) * 5)), minor = 6;
        for (int i = 0; i < major; i++) {
            float a0 = Mth.lerp(i / (float) major, u0, u1), a1 = Mth.lerp((i + 1) / (float) major, u0, u1);
            for (int j = 0; j < minor; j++) {
                float v0 = 2f * (float) Math.PI * j / minor, v1 = 2f * (float) Math.PI * (j + 1) / minor;
                quad(pose, vc, tp(cy, R, r, a0, v0), tp(cy, R, r, a0, v1),
                        tp(cy, R, r, a1, v1), tp(cy, R, r, a1, v0), argb, light);
            }
        }
    }

    public static void torus(PoseStack pose, VertexConsumer vc, float cy, float R, float r, int argb, int light) {
        torusArc(pose, vc, cy, R, r, 0f, 2f * (float) Math.PI, argb, light);
    }

    private static float[] tp(float cy, float R, float r, float u, float v) {
        float rr = R + r * Mth.cos(v);
        return new float[]{rr * Mth.cos(u), cy + r * Mth.sin(v), rr * Mth.sin(u)};
    }

    public static void disc(PoseStack pose, VertexConsumer vc, float cy, float R, int argb, int light,
                            float ripple, float time) {
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            float a0 = 2f * (float) Math.PI * i / seg, a1 = 2f * (float) Math.PI * (i + 1) / seg;
            float w0 = ripple * Mth.sin(time + i * 0.7f), w1 = ripple * Mth.sin(time + (i + 1) * 0.7f);
            quad(pose, vc, new float[]{0, cy, 0},
                    new float[]{R * Mth.cos(a0), cy + w0, R * Mth.sin(a0)},
                    new float[]{R * Mth.cos(a1), cy + w1, R * Mth.sin(a1)},
                    new float[]{R * Mth.cos(a1), cy + w1, R * Mth.sin(a1)}, argb, light);
        }
    }

    public static void box(PoseStack pose, VertexConsumer vc, float cx, float cy, float cz,
                           float hx, float hy, float hz, int argb, int light) {
        float[][] v = {
                {cx - hx, cy - hy, cz - hz}, {cx + hx, cy - hy, cz - hz}, {cx + hx, cy + hy, cz - hz}, {cx - hx, cy + hy, cz - hz},
                {cx - hx, cy - hy, cz + hz}, {cx + hx, cy - hy, cz + hz}, {cx + hx, cy + hy, cz + hz}, {cx - hx, cy + hy, cz + hz}};
        int[][] f = {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}, {4, 5, 1, 0}, {3, 2, 6, 7}};
        for (int[] q : f) quad(pose, vc, v[q[0]], v[q[1]], v[q[2]], v[q[3]], argb, light);
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float[] a, float[] b, float[] c, float[] d,
                             int argb, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[] nr = norm(cross(sub(b, a), sub(d, a)));
        float al = ((argb >>> 24) & 255) / 255f;
        float rr = ((argb >> 16) & 255) / 255f, gg = ((argb >> 8) & 255) / 255f, bb = (argb & 255) / 255f;
        for (float[] p : new float[][]{a, b, c, d})
            vc.vertex(m, p[0], p[1], p[2]).color(rr, gg, bb, al).uv(0.5f, 0.5f)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(n, nr[0], nr[1], nr[2]).endVertex();
    }

    private static float[] sub(float[] a, float[] b) { return new float[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    private static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
    private static float[] norm(float[] v) {
        float l = Mth.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return l < 1e-5f ? new float[]{0, 1, 0} : new float[]{v[0] / l, v[1] / l, v[2] / l};
    }
}
