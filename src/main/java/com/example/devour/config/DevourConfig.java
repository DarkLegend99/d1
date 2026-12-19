package com.example.devour.config;

import net.minecraftforge.common.ForgeConfigSpec;
import java.util.List;

public final class DevourConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue SWALLOW_RANGE, CAPACITY, MAX_SINGLE_MASS,
            NUTRITION_PER_MASS, SATURATION, HOSTILE_FACTOR, WEAKENED_THRESHOLD, SMALL_MOB_MASS, BELLY_SCALE, FP_BELLY_EXTRA, ACID_DAMAGE;
    public static final ForgeConfigSpec.IntValue TRANSIT_TICKS, DIGEST_TICKS_PER_MASS, ABSORB_TICKS_PER_MASS,
            COOLDOWN, ESC_GRAB, ESC_MOUTH, ESC_THROAT, ESC_INSIDE, TAP_BURST, ACID_INTERVAL;
    public static final ForgeConfigSpec.BooleanValue REQUIRE_WEAKENED, ALLOW_PLAYERS, PROTECT_TAMED,
            RELEASE_ON_DEATH, LETHAL_DIGESTION;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLIST, CINE_MOBS;
    public static final ForgeConfigSpec.BooleanValue CINE_ENABLED, CINE_CRIES;
    public static final ForgeConfigSpec.IntValue CINE_DURATION;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("swallow");
        SWALLOW_RANGE = b.comment("Reach for swallowing").defineInRange("range", 3.5, 1.0, 8.0);
        MAX_SINGLE_MASS = b.comment("Max mass of a single mob (width^2*height)").defineInRange("maxSingleMass", 2.0, 0.05, 20.0);
        REQUIRE_WEAKENED = b.define("requireWeakened", true);
        WEAKENED_THRESHOLD = b.defineInRange("weakenedHpFraction", 0.5, 0.05, 1.0);
        SMALL_MOB_MASS = b.comment("Mobs below this mass can be swallowed at full HP").defineInRange("smallMobMass", 0.35, 0.0, 5.0);
        ALLOW_PLAYERS = b.define("allowPlayers", false);
        PROTECT_TAMED = b.define("protectTamed", true);
        COOLDOWN = b.defineInRange("cooldownTicks", 20, 0, 200);
        BLACKLIST = b.defineListAllowEmpty("blacklist",
                List.of("minecraft:wither", "minecraft:ender_dragon", "minecraft:warden"), o -> o instanceof String);
        b.pop();

        b.push("stomach");
        CAPACITY = b.defineInRange("capacity", 2.5, 0.5, 64.0);
        TRANSIT_TICKS = b.comment("Base gulp/esophagus time").defineInRange("transitTicks", 20, 5, 200);
        DIGEST_TICKS_PER_MASS = b.defineInRange("stomachTicksPerMass", 300, 20, 6000);
        ABSORB_TICKS_PER_MASS = b.comment("Intestine stage: hunger is restored here").defineInRange("absorbTicksPerMass", 200, 20, 6000);
        NUTRITION_PER_MASS = b.defineInRange("nutritionPerMass", 8.0, 0.5, 40.0);
        SATURATION = b.defineInRange("saturationModifier", 0.35, 0.0, 2.0);
        HOSTILE_FACTOR = b.defineInRange("hostileNutritionFactor", 0.6, 0.0, 2.0);
        RELEASE_ON_DEATH = b.define("releaseOnDeath", true);
        b.pop();

        b.push("prey");
        ESC_GRAB = b.comment("Grab/coil: very easy to break free").defineInRange("escapeGrab", 20, 5, 2000);
        ESC_MOUTH = b.defineInRange("escapeMouth", 45, 5, 2000);
        ESC_THROAT = b.defineInRange("escapeThroat", 80, 5, 2000);
        ESC_INSIDE = b.defineInRange("escapeInside", 150, 20, 4000);
        TAP_BURST = b.comment("Struggle credit per key tap").defineInRange("tapBurst", 8, 1, 100);
        ACID_INTERVAL = b.defineInRange("acidIntervalTicks", 60, 10, 600);
        ACID_DAMAGE = b.defineInRange("acidDamage", 1.0, 0.0, 20.0);
        LETHAL_DIGESTION = b.define("lethalDigestion", true);
        b.pop();

        b.push("visuals");
        BELLY_SCALE = b.defineInRange("bellyScale", 1.0, 0.0, 3.0);
        FP_BELLY_EXTRA = b.comment("Extra forward belly bulge in first person so it enters the frame")
                .defineInRange("firstPersonBellyExtra", 1.0, 0.0, 3.0);
        b.pop();
        b.push("cinematic");
        CINE_ENABLED = b.comment("Letterboxed in-engine cinematic sequence").define("enabled", true);
        CINE_DURATION = b.defineInRange("durationTicks", 240, 60, 1200);
        CINE_CRIES = b.comment("Optional muffled character voice cues").define("muffledCries", true);
        CINE_MOBS = b.defineListAllowEmpty("mobs",
                List.of("devour:lamia", "devour:naga", "devour:gluttoness"), o -> o instanceof String);
        b.pop();

        SPEC = b.build();
    }
}
