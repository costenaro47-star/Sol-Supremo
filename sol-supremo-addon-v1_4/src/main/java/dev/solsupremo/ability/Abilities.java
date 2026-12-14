package dev.solsupremo.ability;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.config.SolConfig;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.solar.SolarApi;
import dev.solsupremo.solar.SolarData;
import dev.solsupremo.solar.SolarLogic;
import dev.solsupremo.solar.SolarTier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * R: Orgulho (acumula ao lutar; libera cura e defesa; nao mexe no Nivel Solar).
 * X: Espada Divina. C: Prominencia. Z: Avanco Solar. V: Sol Cruel (SolarOrb).
 * H: Brasa Interior (bateria solar de 10 min que mantem 30% mesmo de noite).
 * G: ultimate O Unico (unica habilidade que leva o sol a 100%).
 */
@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID)
public final class Abilities {
    public static final int PRIDE = 0;
    public static final int SUN_CRUEL = 1;
    public static final int DIVINE_SWORD = 2;
    public static final int PROMINENCE = 3;
    public static final int DASH = 4;
    public static final int ULTIMATE = 5;
    public static final int INNER_EMBER = 6;

    private static final int ONE_DURATION = 1200;   // 1 min
    private static final int ONE_COOLDOWN = 18000;  // 15 min
    private static final int ONE_FATIGUE = 600;     // 30 s

    private static final class State {
        int oneTicks;
        int swordReady;
        int prominenceReady;
        int dashReady;
        int dashTicks;
        Vec3 dashVelocity;
        final Set<UUID> dashHit = new HashSet<>();
        int prideReady;
        float pride;            // 0 a 100
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Abilities() {}

    public static void onKey(ServerPlayer player, int ability, boolean pressed) {
        if (ability == SUN_CRUEL) {
            SolarOrb.onKey(player, pressed);
            return;
        }
        if (!pressed || !player.isAlive() || player.isSpectator()) {
            return;
        }
        SolarData data = SolarApi.get(player).filter(d -> d.hasQuirk).orElse(null);
        if (data == null) {
            return;
        }
        if (data.fatigueTicks > 0) {
            message(player, "msg.solsupremo.orb_fatigue");
            return;
        }
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        int now = player.server.getTickCount();
        float cd = SolarApi.cooldownMultiplier(player);
        switch (ability) {
            case ULTIMATE -> {
                if (s.oneTicks > 0) {
                    return;
                }
                if (data.ultimateCooldown > 0) {
                    int seconds = (data.ultimateCooldown + 19) / 20;
                    player.displayClientMessage(Component.translatable(
                            "msg.solsupremo.ult_cooldown", seconds / 60, seconds % 60), true);
                    return;
                }
                if (data.level < SolarTier.BLAZING.minLevel) {
                    message(player, "msg.solsupremo.one_weak");
                    return;
                }
                s.oneTicks = ONE_DURATION;
                data.ultimateCooldown = ONE_COOLDOWN;
                SolarApi.grantLevel(player, 100.0f);
                sound(player, SoundEvents.BEACON_ACTIVATE, 0.6f);
                prominence(player);
                message(player, "msg.solsupremo.one_start");
            }
            case PRIDE -> {
                if (waiting(player, s.prideReady)) {
                    return;
                }
                if (s.pride < 25.0f) {
                    player.displayClientMessage(
                            Component.translatable("msg.solsupremo.pride_low", (int) s.pride), true);
                    return;
                }
                s.prideReady = now + 300;
                releasePride(player, s.pride);
                s.pride = 0.0f;
            }
            case DASH -> {
                if (waiting(player, s.dashReady)) {
                    return;
                }
                s.dashReady = now + Math.round(120 * cd);
                Vec3 look = player.getLookAngle();
                s.dashVelocity = new Vec3(look.x * 1.3, Math.max(-0.4, Math.min(0.4, look.y * 0.8)), look.z * 1.3);
                s.dashTicks = 8;
                s.dashHit.clear();
                sound(player, SoundEvents.FIRECHARGE_USE, 0.8f);
            }
            case DIVINE_SWORD -> {
                if (waiting(player, s.swordReady)) {
                    return;
                }
                s.swordReady = now + Math.round(100 * cd);
                sword(player);
            }
            case PROMINENCE -> {
                if (waiting(player, s.prominenceReady)) {
                    return;
                }
                s.prominenceReady = now + Math.round(240 * cd);
                prominence(player);
            }
            case INNER_EMBER -> {
                if (!data.innerEmber && data.emberCharge <= 0) {
                    message(player, "msg.solsupremo.ember_empty");
                    return;
                }
                data.innerEmber = !data.innerEmber;
                if (data.innerEmber) {
                    SolarApi.grantLevel(player, SolarLogic.INNER_EMBER_LEVEL);
                    sound(player, SoundEvents.FIRECHARGE_USE, 0.7f);
                    message(player, "msg.solsupremo.ember_on");
                } else {
                    sound(player, SoundEvents.FIRE_EXTINGUISH, 1.2f);
                    message(player, "msg.solsupremo.ember_off");
                }
                SolarLogic.sync(player, data);
            }
            default -> { }
        }
    }

    private static boolean waiting(ServerPlayer player, int readyAt) {
        int left = readyAt - player.server.getTickCount();
        if (left <= 0) {
            return false;
        }
        player.displayClientMessage(
                Component.translatable("msg.solsupremo.cooldown", (left + 19) / 20), true);
        return true;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        // a recarga da ultimate fica salva no jogador: sair do mundo nao zera
        SolarApi.get(player).ifPresent(d -> {
            if (d.ultimateCooldown > 0) {
                d.ultimateCooldown--;
            }
        });
        State s = STATES.get(player.getUUID());
        if (s == null || !player.isAlive()) {
            return;
        }
        if (s.dashTicks > 0) {
            dashTick(player, s);
        }
        if (s.oneTicks <= 0) {
            return;
        }
        if (!SolarApi.hasQuirk(player)) {
            s.oneTicks = 0;
            return;
        }
        s.oneTicks--;
        if (s.oneTicks % 10 == 0 && s.oneTicks > 0) {
            SolarApi.grantLevel(player, 100.0f);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 1, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false, true));
        }
        if (s.oneTicks == 0) {
            endTheOne(player);
        }
    }

    private static void endTheOne(ServerPlayer player) {
        SolarApi.get(player).ifPresent(d -> {
            d.peaked = false;
            if (SolConfig.FATIGUE_ENABLED.get()) {
                d.fatigueTicks = ONE_FATIGUE;
            }
            SolarLogic.sync(player, d);
        });
        sound(player, SoundEvents.FIRE_EXTINGUISH, 0.7f);
        message(player, "msg.solsupremo.one_end");
    }

    /** Morrer encerra a transformacao. */
    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        State s = STATES.get(event.getEntity().getUUID());
        if (s != null) {
            s.oneTicks = 0;
            s.dashTicks = 0;
            s.pride = 0.0f;
        }
    }

    /** Orgulho: cresce ao levar dano (x4) e ao causar dano (x1). */
    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer hurt) {
            addPride(hurt, event.getAmount() * 4.0f);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != event.getEntity()) {
            addPride(attacker, event.getAmount());
        }
    }

    private static void addPride(ServerPlayer player, float amount) {
        if (!SolarApi.hasQuirk(player) || amount <= 0.0f) {
            return;
        }
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        int before = (int) (s.pride / 25.0f);
        s.pride = Math.min(100.0f, s.pride + amount);
        if ((int) (s.pride / 25.0f) > before) {
            player.displayClientMessage(
                    Component.translatable("msg.solsupremo.pride", (int) s.pride), true);
        }
    }

    private static void releasePride(ServerPlayer player, float pride) {
        player.heal(pride * 0.1f);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, pride >= 75.0f ? 1 : 0));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, pride >= 50.0f ? 1 : 0));
        for (LivingEntity e : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(3.0), e -> isTarget(player, e))) {
            e.knockback(1.2, player.getX() - e.getX(), player.getZ() - e.getZ());
            e.hurtMarked = true;
        }
        ring(player, 1.0, 24, 0.3);
        sound(player, SoundEvents.ANVIL_LAND, 0.6f);
    }

    private static void dashTick(ServerPlayer player, State s) {
        s.dashTicks--;
        player.setDeltaMovement(s.dashVelocity);
        player.hurtMarked = true;
        player.fallDistance = 0.0f;
        for (LivingEntity e : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(1.5), e -> isTarget(player, e))) {
            if (s.dashHit.add(e.getUUID())) {
                hit(player, e, 7.0f, 0.8);
            }
        }
        player.serverLevel().sendParticles(ModParticles.SOLAR_FLAME.get(),
                player.getX(), player.getY() + 0.8, player.getZ(), 4, 0.3, 0.4, 0.3, 0.0);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    private static void sword(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(6.0), e -> isTarget(player, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= 6.0 && to.normalize().dot(look) > 0.5 && player.hasLineOfSight(e)) {
                hit(player, e, 12.0f, 1.0);
            }
        }
        double yaw = Math.atan2(look.z, look.x);
        for (int i = -12; i <= 12; i++) {
            double a = yaw + i * 0.08;
            for (double r = 2.5; r <= 4.5; r += 1.0) {
                level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                        eye.x + Math.cos(a) * r, eye.y - 0.4 + look.y * r, eye.z + Math.sin(a) * r,
                        0, 0.0, 0.0, 0.0, 1.0);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, eye.x + look.x * 2, eye.y + look.y * 2,
                eye.z + look.z * 2, 1, 0.0, 0.0, 0.0, 0.0);
        sound(player, SoundEvents.BLAZE_SHOOT, 1.4f);
    }

    private static void prominence(ServerPlayer player) {
        for (LivingEntity e : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(7.0), e -> isTarget(player, e))) {
            if (player.distanceTo(e) <= 7.0f && player.hasLineOfSight(e)) {
                hit(player, e, 8.0f, 1.6);
            }
        }
        ring(player, 0.2, 48, 0.7);
        ring(player, 1.0, 36, 0.5);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.1f);
    }

    private static boolean isTarget(ServerPlayer owner, LivingEntity e) {
        return e != owner && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                && !owner.isAlliedTo(e);
    }

    /** O bonus de dano da passiva e aplicado em SolarEvents.onHurt. */
    private static void hit(ServerPlayer player, LivingEntity e, float damage, double push) {
        if (e.hurt(player.serverLevel().damageSources().explosion(null, player), damage)) {
            e.setSecondsOnFire(4);
            e.knockback(push, player.getX() - e.getX(), player.getZ() - e.getZ());
            e.hurtMarked = true;
        }
    }

    /** Anel de chamas que se expande uma unica vez. */
    private static void ring(ServerPlayer player, double height, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points;
            player.serverLevel().sendParticles(ModParticles.SOLAR_FLAME.get(),
                    player.getX(), player.getY() + height, player.getZ(),
                    0, Math.cos(a) * speed, 0.0, Math.sin(a) * speed, 1.0);
        }
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0f, pitch);
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}
