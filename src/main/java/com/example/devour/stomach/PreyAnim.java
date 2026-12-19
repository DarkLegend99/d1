package com.example.devour.stomach;

import net.minecraft.util.Mth;

public final class PreyAnim {
    public static final class State {
        public float limbSwing, limbAmount, ageTicks, headYaw, headPitch;
        public float yaw, roll, pitch;
        public float jx, jy, jz;
        public float sx = 1f, sy = 1f, sz = 1f;
        public float intensity, kick, kickAngle;
        public float alpha = 1f, dissolve, tintR = 1f, tintG = 1f, tintB = 1f;
    }

    private static final State REUSE = new State();

    public static State compute(StomachContent c, float time, float peristalsis) {
        return computeInto(c, time, peristalsis, REUSE);
    }

    /** Independent state for render paths that can overlap the shared preview animation. */
    public static State computeFresh(StomachContent c, float time, float peristalsis) {
        return computeInto(c, time, peristalsis, new State());
    }

    private static State computeInto(StomachContent c, float time, float peristalsis, State s) {
        float seed = (c.id.hashCode() & 0xFFFF) / 65535f * 97f;
        float prog = c.progress();
        float cycle = 4.2f;
        float ph = ((time * 0.62f + seed) % cycle) / cycle;
        float burst = ph < 0.38f ? Mth.sin(ph / 0.38f * Mth.PI) : 0f;
        burst *= burst;
        float struggle = switch (c.stage) {
            case TRANSIT -> 0.30f * (1f - prog);
            case STOMACH -> (1f - prog) * (0.15f + burst);
            case ABSORB -> 0.12f * (1f - prog) * burst;
        };
        float twitch = (float) Math.pow(Math.max(0f, Mth.sin(time * 6.7f + seed * 2.3f)), 40);
        struggle = Mth.clamp(struggle + twitch * 0.3f * (1f - prog), 0f, 1.4f);
        float dissolve = switch (c.stage) {
            case TRANSIT -> 0f;
            case STOMACH -> prog * 0.55f;
            case ABSORB -> 0.55f + prog * 0.45f;
        };
        s.intensity = struggle;
        s.dissolve = dissolve;
        s.alpha = 1f - dissolve * 0.85f;
        s.tintR = 1f;
        s.tintG = 1f - dissolve * 0.25f;
        s.tintB = 1f - dissolve * 0.45f;
        s.limbSwing = time * (4f + 7f * struggle) + seed;
        s.limbAmount = 0.15f + 0.95f * struggle;
        s.ageTicks = time * 20f + seed * 13f;
        s.headYaw = Mth.sin(time * (2.5f + 4f * struggle) + seed) * (5f + 22f * struggle);
        s.headPitch = 8f + 22f * dissolve + Mth.sin(time * 2f + seed) * 5f * struggle;
        s.yaw = seed * 30f + Mth.sin(time * 0.25f + seed) * 6f;
        s.roll = Mth.sin(time * 1.1f + seed) * (3f + 12f * struggle);
        s.pitch = 8f * dissolve + Mth.sin(time * 0.9f + seed) * (2f + 8f * struggle);
        float jit = 0.15f + 0.65f * struggle;
        s.jx = Mth.sin(time * 8.3f + seed) * jit;
        s.jy = Mth.sin(time * 7.1f + seed * 1.3f) * jit * 0.7f + dissolve * 0.8f;
        s.jz = Mth.sin(time * 9.7f + seed * 0.7f) * jit * 0.6f;
        float squeeze = peristalsis * 0.18f;
        s.sx = 1f + 0.12f * dissolve + squeeze;
        s.sy = 1f - 0.25f * dissolve - squeeze * 0.8f;
        s.sz = 1f + 0.08f * dissolve + squeeze * 0.5f;
        s.kick = struggle * (c.stage == StomachContent.Stage.STOMACH ? 1f : 0.3f);
        s.kickAngle = seed * 3f + time * 0.8f;
        return s;
    }
}
