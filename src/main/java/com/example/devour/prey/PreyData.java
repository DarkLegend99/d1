package com.example.devour.prey;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public class PreyData {
    public int predatorId = -1;
    public int phase;
    public int phaseTick, phaseLength = 1;
    public float struggle, digest;
    public int acidTimer;

    public boolean active() { return predatorId >= 0 && phase > 0; }
    public float progress() { return phaseLength <= 0 ? 1f : Mth.clamp(phaseTick / (float) phaseLength, 0f, 1f); }

    public void reset() {
        predatorId = -1; phase = 0; phaseTick = 0; phaseLength = 1;
        struggle = 0; digest = 0; acidTimer = 0;
    }
    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Pred", predatorId); t.putInt("Phase", phase);
        t.putInt("Tick", phaseTick); t.putInt("Len", phaseLength);
        t.putFloat("Struggle", struggle); t.putFloat("Digest", digest);
        t.putInt("AcidTimer", acidTimer);
        return t;
    }
    public void load(CompoundTag t) {
        predatorId = t.getInt("Pred"); phase = t.getInt("Phase");
        phaseTick = t.getInt("Tick"); phaseLength = Math.max(1, t.getInt("Len"));
        struggle = t.getFloat("Struggle"); digest = t.getFloat("Digest");
        acidTimer = t.getInt("AcidTimer");
    }
}
