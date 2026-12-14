package dev.solsupremo.network;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.ability.Abilities;
import dev.solsupremo.client.ClientSolarState;
import dev.solsupremo.solar.SolarApi;
import dev.solsupremo.solar.SolarGrowth;
import dev.solsupremo.solar.SolarLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class SolNetwork {
    private static final String PROTOCOL = "4";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SolSupremo.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private SolNetwork() {}

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode,
                SyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ToggleAuraPacket.class, ToggleAuraPacket::encode, ToggleAuraPacket::decode,
                ToggleAuraPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, GrowthPacket.class, GrowthPacket::encode, GrowthPacket::decode,
                GrowthPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, AbilityPacket.class, AbilityPacket::encode, AbilityPacket::decode,
                AbilityPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToTrackingAndSelf(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }

    public static void sendTo(ServerPlayer player, Object msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    /** Servidor -> cliente: estado solar do proprio jogador (HUD). */
    public static class SyncPacket {
        final boolean hasQuirk;
        final float level;
        final boolean aura;
        final int fatigueSeconds;
        final int batterySeconds;
        final boolean batteryOn;

        public SyncPacket(boolean hasQuirk, float level, boolean aura, int fatigueSeconds,
                          int batterySeconds, boolean batteryOn) {
            this.batterySeconds = batterySeconds;
            this.batteryOn = batteryOn;
            this.hasQuirk = hasQuirk;
            this.level = level;
            this.aura = aura;
            this.fatigueSeconds = fatigueSeconds;
        }

        static void encode(SyncPacket p, FriendlyByteBuf buf) {
            buf.writeBoolean(p.hasQuirk);
            buf.writeFloat(p.level);
            buf.writeBoolean(p.aura);
            buf.writeVarInt(p.fatigueSeconds);
            buf.writeVarInt(p.batterySeconds);
            buf.writeBoolean(p.batteryOn);
        }

        static SyncPacket decode(FriendlyByteBuf buf) {
            return new SyncPacket(buf.readBoolean(), buf.readFloat(), buf.readBoolean(), buf.readVarInt(),
                    buf.readVarInt(), buf.readBoolean());
        }

        static void handle(SyncPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    ClientSolarState.update(p.hasQuirk, p.level, p.aura, p.fatigueSeconds,
                            p.batterySeconds, p.batteryOn));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> clientes: escala de crescimento de um jogador (visivel para quem o ve). */
    public static class GrowthPacket {
        final UUID player;
        final float scale;

        public GrowthPacket(UUID player, float scale) {
            this.player = player;
            this.scale = scale;
        }

        static void encode(GrowthPacket p, FriendlyByteBuf buf) {
            buf.writeUUID(p.player);
            buf.writeFloat(p.scale);
        }

        static GrowthPacket decode(FriendlyByteBuf buf) {
            return new GrowthPacket(buf.readUUID(), buf.readFloat());
        }

        static void handle(GrowthPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> SolarGrowth.setScale(p.player, p.scale));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: tecla de habilidade pressionada / solta. */
    public static class AbilityPacket {
        final int ability;
        final boolean pressed;

        public AbilityPacket(int ability, boolean pressed) {
            this.ability = ability;
            this.pressed = pressed;
        }

        static void encode(AbilityPacket p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.ability);
            buf.writeBoolean(p.pressed);
        }

        static AbilityPacket decode(FriendlyByteBuf buf) {
            return new AbilityPacket(buf.readVarInt(), buf.readBoolean());
        }

        static void handle(AbilityPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    Abilities.onKey(player, p.ability, p.pressed);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: alternar "Suprimir Aura". */
    public static class ToggleAuraPacket {
        public ToggleAuraPacket() {}

        static void encode(ToggleAuraPacket p, FriendlyByteBuf buf) {}

        static ToggleAuraPacket decode(FriendlyByteBuf buf) {
            return new ToggleAuraPacket();
        }

        static void handle(ToggleAuraPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    SolarApi.get(player).ifPresent(d -> {
                        if (d.hasQuirk) {
                            SolarLogic.toggleAura(player, d);
                        }
                    });
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
