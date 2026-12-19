package com.example.devour.client.render;

import com.example.devour.client.DevourTextures;
import com.example.devour.stomach.PreyAnim;
import com.example.devour.stomach.StomachContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Floating motes and a soft puddle-like highlight used by the dissolve transition. */
public final class DissolveMotes {
    private DissolveMotes() {}

    public static void render(PoseStack pose, MultiBufferSource.BufferSource buffers,
                              float[] q, PreyAnim.State a, StomachContent c, float time, int light) {
        if (a.dissolve < 0.04f) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentCull(DevourTextures.white()));
        float seed = (c.id.hashCode() & 0xFFFF) / 65535f * 97f;
        int count = 4 + (int) (a.dissolve * 20f);
        float spread = 0.9f + 1.6f * a.dissolve;

        for (int i = 0; i < count; i++) {
            float ph = (time * 0.45f + i * 0.137f + seed) % 1f;
            float ang = seed + i * 2.399f;
            float r = spread * (0.35f + 0.65f * ph);
            float x = q[0] + Mth.cos(ang) * r;
            float z = q[2] + Mth.sin(ang) * r * 0.7f;
            float y = q[1] + 0.6f - ph * 3.2f + Mth.sin(time * 2f + i) * 0.15f;
            float size = (0.16f * (1f - ph) + 0.05f) * (0.6f + 0.4f * a.dissolve);
            int alpha = (int) (Mth.clamp(a.dissolve * (1f - ph) * 1.4f, 0f, 1f) * 210f);
            if (alpha <= 4) continue;
            MeshDraw.ellipsoid(pose, vc, x, y, z, size, size, size,
                    (alpha << 24) | 0xD8C070, light, 0f, 0f, time);
        }

        // A soft flattened highlight appears during the latter half of the dissolve.
        if (a.dissolve > 0.45f) {
            float k = (a.dissolve - 0.45f) / 0.55f;
            int alpha = (int) (k * 150f);
            MeshDraw.ellipsoid(pose, vc, q[0], q[1] + 1.7f, q[2],
                    1.2f + 1.4f * k, 0.18f, 1.0f + 1.1f * k,
                    (alpha << 24) | 0xC0A858, light, 0.05f, 0f, time * 2f);
        }
    }
}
