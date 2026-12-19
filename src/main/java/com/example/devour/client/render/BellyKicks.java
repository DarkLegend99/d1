package com.example.devour.client.render;

import com.example.devour.stomach.PreyAnim;
import com.example.devour.stomach.StomachContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.util.Mth;
import java.util.List;

/** Small stylized deformations on the front of the belly synced with prey animation. */
public final class BellyKicks {
    private static ModelPart kick;
    private BellyKicks() {}

    private static ModelPart kick() {
        if (kick == null) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("k",
                    CubeListBuilder.create().texOffs(16, 20).addBox(-2f, -2f, -1f, 4f, 4f, 2f), PartPose.ZERO);
            kick = mesh.getRoot().bake(64, 64).getChild("k");
        }
        return kick;
    }

    public static void render(PoseStack pose, VertexConsumer vc, int light, int overlay,
                              List<StomachContent> contents, float full, float time, float bellySz) {
        if (full <= 0.05f || contents == null || contents.isEmpty()) return;
        ModelPart part = kick();
        float rx = 4f * (1f + 0.42f * full);
        float ry = 4f * (1f + 0.34f * full);
        float front = 2f - 4f * bellySz;
        for (StomachContent c : contents) {
            if (c.stage != StomachContent.Stage.STOMACH) continue;
            PreyAnim.State a = PreyAnim.compute(c, time, 0f);
            if (a.kick < 0.06f) continue;
            float x = Mth.cos(a.kickAngle) * rx * 0.62f;
            float y = 7f + Mth.sin(a.kickAngle) * ry * 0.52f;
            float s = (0.55f + 0.75f * Math.min(1.4f, c.mass)) * a.kick * (1f - a.dissolve * 0.5f);
            part.setPos(x, y, front - 0.6f * s);
            part.xScale = s; part.yScale = s; part.zScale = s * 1.3f;
            part.render(pose, vc, light, overlay, 1f, 1f, 1f, 1f);
        }
    }
}
