package dev.solsupremo.solar;

import dev.solsupremo.SolSupremo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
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
