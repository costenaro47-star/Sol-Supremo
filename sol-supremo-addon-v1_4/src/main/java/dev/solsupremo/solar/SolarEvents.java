package dev.solsupremo.solar;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.network.SolNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID)
public final class SolarEvents {
    private static final ResourceLocation CAP_ID = new ResourceLocation(SolSupremo.MOD_ID, "solar");

    private SolarEvents() {}

    @Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerCaps(RegisterCapabilitiesEvent event) {
            event.register(SolarData.class);
        }
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            SolarCaps.Provider provider = new SolarCaps.Provider();
            event.addCapability(CAP_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        SolarApi.get(event.getOriginal()).ifPresent(old ->
                SolarApi.get(event.getEntity()).ifPresent(neu -> {
                    neu.copyFrom(old);
                    if (event.isWasDeath()) {
                        // Morrer reinicia a Fadiga e o nivel; a Quirk permanece.
                        neu.level = 0.0f;
                        neu.fatigueTicks = 0;
                        neu.peaked = false;
                        neu.lastTier = 0;
                    }
                }));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        syncPlayer(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        syncPlayer(event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncPlayer(event.getEntity());
    }

    private static void syncPlayer(Player player) {
        if (player instanceof ServerPlayer sp) {
            SolarApi.get(sp).ifPresent(d -> SolarLogic.sync(sp, d));
        }
    }

    // ------------------------------------------------------------ crescimento

    /** Aplica a escala de crescimento na hitbox e na altura dos olhos (servidor e cliente). */
    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player p) {
            float s = SolarGrowth.scaleOf(p.getUUID());
            if (s != 1.0f) {
                event.setNewSize(event.getNewSize().scale(s));
                event.setNewEyeHeight(event.getNewEyeHeight() * s);
            }
        }
    }

    /** Recalcula as dimensoes quando a escala do jogador mudou (roda nos dois lados). */
    @SubscribeEvent
    public static void onGrowthTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SolarGrowth.refreshIfNeeded(event.player);
        }
    }

    /** Quem passa a ver um jogador recebe o tamanho dele. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
            float s = SolarGrowth.scaleOf(target.getUUID());
            if (s != 1.0f) {
                SolNetwork.sendTo(watcher, new SolNetwork.GrowthPacket(target.getUUID(), s));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SolarGrowth.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        SolarApi.get(player).ifPresent(d -> {
            if (d.hasQuirk && player.isAlive()) {
                SolarLogic.playerTick(player, d);
            }
        });
    }

    /** Bonus de dano da passiva em tudo que o usuario causa (golpes, projeteis, moves de outros mods). */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()) {
            if (SolarApi.hasQuirk(attacker)) {
                event.setAmount(event.getAmount() * SolarApi.damageMultiplier(attacker));
            }
        }
    }
}
