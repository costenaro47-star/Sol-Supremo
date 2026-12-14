package dev.solsupremo.network;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.client.ClientSolarState;
import dev.solsupremo.solar.SolarApi;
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
import java.util.function.Supplier;

public final class SolNetwork {
    private static final String PROTOCOL = "1";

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

        public SyncPacket(boolean hasQuirk, float level, boolean aura, int fatigueSeconds) {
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
        }

        static SyncPacket decode(FriendlyByteBuf buf) {
            return new SyncPacket(buf.readBoolean(), buf.readFloat(), buf.readBoolean(), buf.readVarInt());
        }

        static void handle(SyncPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    ClientSolarState.update(p.hasQuirk, p.level, p.aura, p.fatigueSeconds));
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
