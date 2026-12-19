package com.example.devour.stomach;

import com.example.devour.config.DevourConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import java.util.ArrayList;
import java.util.List;

public class StomachData {
    private final List<StomachContent> contents = new ArrayList<>();
    private float nutritionBuffer;
    private int cooldown;

    public List<StomachContent> contents() { return contents; }
    public float capacity() { return (float) (double) DevourConfig.CAPACITY.get(); }
    public float volume() {
        float v = 0f;
        for (StomachContent c : contents) v += c.currentMass();
        return v;
    }
    public float fullness() {
        float cap = capacity();
        return cap <= 0 ? 0f : volume() / cap;
    }
    public boolean canFit(float mass) { return volume() + mass <= capacity() + 1e-4f; }
    public int cooldown() { return cooldown; }
    public void setCooldown(int v) { cooldown = Math.max(0, v); }
    public float buffer() { return nutritionBuffer; }
    public void addBuffer(float v) { nutritionBuffer += v; }
    public void subBuffer(float v) { nutritionBuffer = Math.max(0f, nutritionBuffer - v); }

    public int pendingNutrition() {
        int n = 0;
        for (StomachContent c : contents) {
            float left = switch (c.stage) {
                case TRANSIT, STOMACH -> 1f;
                case ABSORB -> 1f - c.progress();
            };
            n += Math.round(c.nutrition * left);
        }
        return n;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        ListTag list = new ListTag();
        for (StomachContent c : contents) list.add(c.save());
        t.put("Contents", list);
        t.putFloat("Buffer", nutritionBuffer);
        t.putInt("Cooldown", cooldown);
        return t;
    }

    public void load(CompoundTag t) {
        contents.clear();
        ListTag list = t.getList("Contents", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) contents.add(StomachContent.load(list.getCompound(i)));
        nutritionBuffer = t.getFloat("Buffer");
        cooldown = t.getInt("Cooldown");
    }
}
