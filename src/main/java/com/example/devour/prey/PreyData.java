package com.example.devour.prey;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public class PreyData {
    public static final int NONE = 0, GRAB = 1, MOUTH = 2, THROAT = 3, STOMACH = 4, SPIT = 5;

    public int predatorId = -1;
    public int phase, phaseTick, phaseLength = 1;
    public float struggle, digest;
    public boolean held;
    public int acidTimer;

    public boolean active() { return predatorId >= 0 && phase > NONE && phase < SPIT; }
    public float progress() { return phaseLength <= 0 ? 1f : Mth.clamp(phaseTick / (float) phaseLength, 0f, 1f); }

    public void reset() {
        predatorId = -1; phase = NONE; phaseTick = 0; phaseLength = 1;
        struggle = 0f; digest = 0f; held = false; acidTimer = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Pred", predatorId); tag.putInt("Phase", phase);
        tag.putInt("Tick", phaseTick); tag.putInt("Len", phaseLength);
        tag.putFloat("Struggle", struggle); tag.putFloat("Digest", digest);
        tag.putBoolean("Held", held); tag.putInt("AcidTimer", acidTimer);
        return tag;
    }

    public void load(CompoundTag tag) {
        predatorId = tag.getInt("Pred"); phase = Mth.clamp(tag.getInt("Phase"), NONE, SPIT);
        phaseTick = Math.max(0, tag.getInt("Tick")); phaseLength = Math.max(1, tag.getInt("Len"));
        struggle = Math.max(0f, tag.getFloat("Struggle")); digest = Mth.clamp(tag.getFloat("Digest"), 0f, 1f);
        held = tag.getBoolean("Held"); acidTimer = Math.max(0, tag.getInt("AcidTimer"));
    }
}
