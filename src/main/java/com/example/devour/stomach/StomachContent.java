package com.example.devour.stomach;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.UUID;

/** One entity currently stored by the stomach system. */
public class StomachContent {
    public enum Stage { TRANSIT, STOMACH, ABSORB }

    public UUID id = UUID.randomUUID();
    public ResourceLocation type = new ResourceLocation("minecraft", "pig");
    public String name = "";
    public CompoundTag snapshot = new CompoundTag();
    public float mass = 1f;
    public int nutrition = 4;
    public float saturation = 0.35f;
    public Stage stage = Stage.TRANSIT;
    public int tick = 0;
    public int length = 20;

    public float progress() {
        return length <= 0 ? 1f : Mth.clamp(tick / (float) length, 0f, 1f);
    }

    public float currentMass() {
        return switch (stage) {
            case TRANSIT -> mass * progress();
            case STOMACH -> mass * (1f - 0.55f * progress());
            case ABSORB -> mass * 0.45f * (1f - progress());
        };
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id);
        t.putString("Type", type.toString());
        t.putString("Name", name);
        t.put("Snapshot", snapshot.copy());
        t.putFloat("Mass", mass);
        t.putInt("Nutrition", nutrition);
        t.putFloat("Saturation", saturation);
        t.putString("Stage", stage.name());
        t.putInt("Tick", tick);
        t.putInt("Length", length);
        return t;
    }

    public static StomachContent load(CompoundTag t) {
        StomachContent c = new StomachContent();
        if (t.hasUUID("Id")) c.id = t.getUUID("Id");
        ResourceLocation parsedType = ResourceLocation.tryParse(t.getString("Type"));
        if (parsedType != null) c.type = parsedType;
        c.name = t.getString("Name");
        c.snapshot = t.getCompound("Snapshot").copy();
        c.mass = t.getFloat("Mass");
        c.nutrition = t.getInt("Nutrition");
        c.saturation = t.getFloat("Saturation");
        try { c.stage = Stage.valueOf(t.getString("Stage")); } catch (IllegalArgumentException ignored) {}
        c.tick = t.getInt("Tick");
        c.length = Math.max(1, t.getInt("Length"));
        return c;
    }
}
