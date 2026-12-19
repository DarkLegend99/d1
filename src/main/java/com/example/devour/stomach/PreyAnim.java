package com.example.devour.stomach;

import net.minecraft.util.Mth;

/** Deterministic idle/struggle animation shared by the x-ray preview and belly deformation. */
public final class PreyAnim {
    private PreyAnim() {}

    public static final class State {
        public float limbSwing, limbAmount, ageTicks, headYaw, headPitch;
        public float yaw, roll, pitch;
        public float jx, jy, jz;
        public float sx = 1f, sy = 1f, sz = 1f;
        public float intensity, kick, kickAngle;
    }

    private static final State REUSE = new State();

    public static State compute(StomachContent c, float time, float peristalsis) {
        State s = REUSE;
        float seed = (c.id.hashCode() & 0xFFFF) / 65535f * 97f;
        float cycle = 4.2f;
        float ph = ((time * 0.62f + seed) % cycle) / cycle;
        float burst = ph < 0.38f ? Mth.sin(ph / 0.38f * Mth.PI) : 0f;
        burst *= burst;
        float prog = c.progress();
        float base = switch (c.stage) {
            case TRANSIT -> 0.22f + 0.28f * burst;
            case STOMACH -> (0.14f + 1.16f * burst) * (1f - 0.30f * prog);
            case ABSORB -> 0.55f * (1f - prog) + 0.18f * burst * (1f - prog);
        };
        float twitch = (float) Math.pow(Math.max(0f, Mth.sin(time * 6.7f + seed * 2.3f)), 40);
        float flail = Mth.clamp(base + twitch * 0.5f, 0f, 1.6f);
        s.intensity = flail;
        s.limbSwing = time * (6f + 11f * flail) + seed;
        s.limbAmount = 0.22f + 1.30f * flail;
        s.ageTicks = time * 20f + seed * 13f;
        s.headYaw = Mth.sin(time * (3f + 6f * flail) + seed) * (12f + 40f * flail);
        s.headPitch = Mth.sin(time * (2.3f + 5f * flail) + seed * 1.7f) * (8f + 24f * flail);
        s.yaw = time * (7f + 58f * flail) + seed * 30f;
        s.roll = Mth.sin(time * 1.9f + seed) * (10f + 78f * flail);
        s.pitch = Mth.sin(time * 1.3f + seed * 2.1f) * (8f + 58f * flail);
        float jit = 0.22f + 1.05f * flail;
        s.jx = Mth.sin(time * 8.3f + seed) * jit;
        s.jy = Mth.sin(time * 7.1f + seed * 1.3f) * jit * 0.7f;
        s.jz = Mth.sin(time * 9.7f + seed * 0.7f) * jit * 0.6f;
        float squeeze = peristalsis * 0.18f;
        s.sx = 1f + squeeze + 0.06f * Mth.sin(time * 11f + seed);
        s.sy = 1f - squeeze * 0.8f;
        s.sz = 1f + squeeze * 0.5f;
        s.kick = burst * (c.stage == StomachContent.Stage.STOMACH ? 1f : 0.25f);
        s.kickAngle = seed * 3f + time * 0.8f;
        return s;
    }
}
