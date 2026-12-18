package com.example.devour.logic;

import com.example.devour.config.DevourConfig;
import com.example.devour.network.DevourNetwork;
import com.example.devour.stomach.StomachContent;
import com.example.devour.stomach.StomachData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodData;
import java.util.Iterator;
import java.util.UUID;

public final class DigestionHandler {
    private static final UUID WEIGHT_ID = UUID.fromString("b1e5a3c8-2f4d-4a7b-9c1e-0d3f5a7b9c11");
    public static int transitLength(float mass) { return Math.max(10, (int) (DevourConfig.TRANSIT_TICKS.get() * (0.6f + mass))); }
    public static int stomachLength(float mass) { return Math.max(40, (int) (DevourConfig.DIGEST_TICKS_PER_MASS.get() * mass)); }
    public static int absorbLength(float mass) { return Math.max(40, (int) (DevourConfig.ABSORB_TICKS_PER_MASS.get() * mass)); }

    public static void tick(ServerPlayer player, StomachData st) {
        if (st.cooldown() > 0) st.setCooldown(st.cooldown() - 1);
        boolean structuralChange = false;
        FoodData food = player.getFoodData();
        Iterator<StomachContent> it = st.contents().iterator();
        while (it.hasNext()) {
            StomachContent c = it.next();
            c.tick++;
            if (c.stage == StomachContent.Stage.ABSORB) {
                st.addBuffer(c.nutrition / (float) Math.max(1, c.length));
                while (st.buffer() >= 1f) {
                    st.subBuffer(1f);
                    food.eat(1, c.saturation);
                }
            }
            if (c.tick >= c.length) {
                switch (c.stage) {
                    case TRANSIT -> { c.stage = StomachContent.Stage.STOMACH; c.tick = 0; c.length = stomachLength(c.mass); }
                    case STOMACH -> { c.stage = StomachContent.Stage.ABSORB; c.tick = 0; c.length = absorbLength(c.mass); }
                    case ABSORB -> {
                        it.remove(); structuralChange = true;
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.7f, 1.0f);
                    }
                }
            }
        }
        if (!st.contents().isEmpty() && player.tickCount % 160 == 0 && player.getRandom().nextFloat() < 0.5f) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.35f, 0.5f);
        }
        applyWeight(player, st);
        if (structuralChange || (!st.contents().isEmpty() && player.tickCount % 10 == 0)) DevourNetwork.syncToTrackers(player);
    }

    private static void applyWeight(ServerPlayer player, StomachData st) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(WEIGHT_ID);
        float f = st.fullness();
        if (f > 0.05f) {
            double penalty = -Math.min(0.6, f * 0.45);
            speed.addTransientModifier(new AttributeModifier(WEIGHT_ID, "devour.belly_weight", penalty, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        if (f > 0.9f && player.isSprinting()) player.setSprinting(false);
    }
}
