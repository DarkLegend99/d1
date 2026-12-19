package com.example.devour.network;

import com.example.devour.DevourMod;
import com.example.devour.capability.DevourCapabilities;
import com.example.devour.logic.SwallowHandler;
import com.example.devour.prey.PreyData;
import com.example.devour.stomach.StomachData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class DevourNetwork {
    private static final String PROTOCOL = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DevourMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int i = 0;
        CHANNEL.registerMessage(i++, SwallowPacket.class, SwallowPacket::encode, SwallowPacket::decode, SwallowPacket::handle);
        CHANNEL.registerMessage(i++, SpitPacket.class, SpitPacket::encode, SpitPacket::decode, SpitPacket::handle);
        CHANNEL.registerMessage(i++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CHANNEL.registerMessage(i++, SyncPreyPacket.class, SyncPreyPacket::encode, SyncPreyPacket::decode, SyncPreyPacket::handle);
        CHANNEL.registerMessage(i++, StrugglePacket.class, StrugglePacket::encode, StrugglePacket::decode, StrugglePacket::handle);
        CHANNEL.registerMessage(i++, StartCinePacket.class, StartCinePacket::encode, StartCinePacket::decode, StartCinePacket::handle);
    }
    public static void syncToTrackers(ServerPlayer subject) {
        CompoundTag tag = subject.getCapability(DevourCapabilities.STOMACH).map(StomachData::save).orElseGet(CompoundTag::new);
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> subject), new SyncPacket(subject.getId(), tag));
    }
    public static void syncSelf(ServerPlayer subject) {
        CompoundTag tag = subject.getCapability(DevourCapabilities.STOMACH).map(StomachData::save).orElseGet(CompoundTag::new);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> subject), new SyncPacket(subject.getId(), tag));
    }
    public static void syncPrey(ServerPlayer player) {
        CompoundTag tag = player.getCapability(DevourCapabilities.PREY).map(PreyData::save).orElseGet(CompoundTag::new);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncPreyPacket(player.getId(), tag));
    }

    public static class SwallowPacket {
        private final int targetId;
        public SwallowPacket(int targetId) { this.targetId = targetId; }
        static void encode(SwallowPacket m, FriendlyByteBuf b) { b.writeVarInt(m.targetId); }
        static SwallowPacket decode(FriendlyByteBuf b) { return new SwallowPacket(b.readVarInt()); }
        static void handle(SwallowPacket m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> { ServerPlayer p = ctx.getSender(); if (p != null) SwallowHandler.trySwallow(p, m.targetId); });
            ctx.setPacketHandled(true);
        }
    }
    public static class SpitPacket {
        static void encode(SpitPacket m, FriendlyByteBuf b) { }
        static SpitPacket decode(FriendlyByteBuf b) { return new SpitPacket(); }
        static void handle(SpitPacket m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> { ServerPlayer p = ctx.getSender(); if (p != null) SwallowHandler.spitLast(p); });
            ctx.setPacketHandled(true);
        }
    }
    public static class SyncPacket {
        final int entityId; final CompoundTag tag;
        public SyncPacket(int entityId, CompoundTag tag) { this.entityId = entityId; this.tag = tag; }
        static void encode(SyncPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeNbt(m.tag); }
        static SyncPacket decode(FriendlyByteBuf b) { return new SyncPacket(b.readVarInt(), b.readNbt()); }
        static void handle(SyncPacket m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.applySync(m.entityId, m.tag)));
            ctx.setPacketHandled(true);
        }
    }
    public static class StrugglePacket {
        final boolean held;
        final int taps;
        public StrugglePacket(boolean held, int taps) { this.held = held; this.taps = taps; }
        static void encode(StrugglePacket message, FriendlyByteBuf buffer) {
            buffer.writeBoolean(message.held);
            buffer.writeVarInt(message.taps);
        }
        static StrugglePacket decode(FriendlyByteBuf buffer) {
            return new StrugglePacket(buffer.readBoolean(), buffer.readVarInt());
        }
        static void handle(StrugglePacket message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) com.example.devour.prey.PreyHandler.struggleInput(player, message.held, message.taps);
            });
            context.setPacketHandled(true);
        }
    }

    public static class SyncPreyPacket {
        final int entityId; final CompoundTag tag;
        public SyncPreyPacket(int entityId, CompoundTag tag) { this.entityId = entityId; this.tag = tag; }
        static void encode(SyncPreyPacket m, FriendlyByteBuf b) { b.writeVarInt(m.entityId); b.writeNbt(m.tag); }
        static SyncPreyPacket decode(FriendlyByteBuf b) { return new SyncPreyPacket(b.readVarInt(), b.readNbt()); }
        static void handle(SyncPreyPacket m, Supplier<NetworkEvent.Context> sup) {
            NetworkEvent.Context ctx = sup.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.applyPreySync(m.entityId, m.tag)));
            ctx.setPacketHandled(true);
        }
    }
    public static class StartCinePacket {
        final ResourceLocation type;
        final String name;

        public StartCinePacket(ResourceLocation type, String name) {
            this.type = type;
            this.name = name;
        }

        static void encode(StartCinePacket message, FriendlyByteBuf buffer) {
            buffer.writeResourceLocation(message.type);
            buffer.writeUtf(message.name, 128);
        }

        static StartCinePacket decode(FriendlyByteBuf buffer) {
            return new StartCinePacket(buffer.readResourceLocation(), buffer.readUtf(128));
        }

        static void handle(StartCinePacket message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientPacketHandler.startCinematic(message.type, message.name)));
            context.setPacketHandled(true);
        }
    }

}
