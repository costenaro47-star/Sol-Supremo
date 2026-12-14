package dev.solsupremo.ability;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.config.SolConfig;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.solar.SolarApi;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Habilidade R: Orbe Solar. Segure para carregar, solte para lancar. */
@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID)
public final class SolarOrb {
    private static final int FULL_CHARGE = 40;      // 2 s
    private static final int MAX_HOLD = 100;        // lanca sozinho
    private static final int BASE_COOLDOWN = 160;   // 8 s
    private static final int MAX_FLIGHT = 60;       // 3 s
    private static final double SPEED = 1.2;

    private static final class State {
        int charge = -1;            // -1 = nao esta carregando
        int readyAt = 0;            // tick do servidor
        Vec3 pos;                   // != null = orbe voando
        Vec3 velocity;
        ServerLevel level;
        float power;                // 0 a 1
        int flight;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private SolarOrb() {}

    public static void onKey(ServerPlayer player, boolean pressed) {
        if (!SolarApi.hasQuirk(player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        if (!pressed) {
            if (s.charge >= 0) {
                launch(player, s);
            }
            return;
        }
        if (s.charge >= 0 || s.pos != null) {
            return;
        }
        if (SolarApi.get(player).map(d -> d.fatigueTicks > 0).orElse(true)) {
            player.displayClientMessage(Component.translatable("msg.solsupremo.orb_fatigue"), true);
            return;
        }
        int left = s.readyAt - player.server.getTickCount();
        if (left > 0) {
            player.displayClientMessage(
                    Component.translatable("msg.solsupremo.orb_cooldown", (left + 19) / 20), true);
            return;
        }
        s.charge = 0;
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 0.6f);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        State s = STATES.get(player.getUUID());
        if (s == null) {
            return;
        }
        if (!player.isAlive() || !SolarApi.hasQuirk(player)) {
            s.charge = -1;
            s.pos = null;
            return;
        }
        if (s.charge >= 0) {
            charge(player, s);
        }
        if (s.pos != null) {
            fly(player, s);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    private static Vec3 handPosition(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(1.4)).add(0.0, 0.8, 0.0);
    }

    private static void charge(ServerPlayer player, State s) {
        s.charge++;
        float power = Math.min(1.0f, s.charge / (float) FULL_CHARGE);
        sphere(player.serverLevel(), handPosition(player), 0.2 + 0.55 * power, 6 + (int) (14 * power));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 1, true, false, false));
        if (s.charge == FULL_CHARGE) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, 1.0f, 1.4f);
        }
        if (s.charge >= MAX_HOLD) {
            launch(player, s);
        }
    }

    private static void launch(ServerPlayer player, State s) {
        s.power = Math.min(1.0f, s.charge / (float) FULL_CHARGE);
        s.charge = -1;
        s.level = player.serverLevel();
        // sai da altura dos olhos para seguir a mira e nao atravessar paredes
        s.pos = player.getEyePosition();
        s.velocity = player.getLookAngle().scale(SPEED);
        s.flight = 0;
        s.readyAt = player.server.getTickCount()
                + Math.round(BASE_COOLDOWN * SolarApi.cooldownMultiplier(player));
        s.level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.0f, 0.7f);
    }

    private static void fly(ServerPlayer player, State s) {
        Vec3 next = s.pos.add(s.velocity);
        BlockHitResult block = s.level.clip(new ClipContext(s.pos, next,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean hitBlock = block.getType() != HitResult.Type.MISS;
        Vec3 end = hitBlock ? block.getLocation() : next;
        double size = 0.4 + 0.5 * s.power;

        // varre o trecho em passos curtos para nao pular alvos
        for (int i = 1; i <= 4; i++) {
            Vec3 point = s.pos.lerp(end, i / 4.0);
            boolean touched = !s.level.getEntitiesOfClass(LivingEntity.class,
                    new net.minecraft.world.phys.AABB(point, point).inflate(size),
                    e -> isTarget(player, e)).isEmpty();
            if (touched) {
                explode(player, s, point);
                return;
            }
        }
        s.pos = end;
        sphere(s.level, s.pos, size, 8 + (int) (12 * s.power));
        if (hitBlock || ++s.flight >= MAX_FLIGHT) {
            explode(player, s, s.pos);
        }
    }

    private static boolean isTarget(ServerPlayer owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) {
            return false;
        }
        return !owner.isAlliedTo(e);
    }

    /** Nao quebra blocos. O bonus de dano da passiva e aplicado em SolarEvents.onHurt. */
    private static void explode(ServerPlayer player, State s, Vec3 at) {
        double radius = 2.0 + 2.5 * s.power;
        float damage = 6.0f + 8.0f * s.power;
        for (LivingEntity e : s.level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(radius), e -> isTarget(player, e))) {
            if (e.getBoundingBox().getCenter().distanceTo(at) <= radius + 0.5) {
                e.hurt(s.level.damageSources().explosion(null, player), damage);
                e.setSecondsOnFire(4);
            }
        }
        s.level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 40; i++) {
            Vec3 d = direction(i, 40).scale(0.25 + 0.15 * s.power);
            send(s.level, ModParticles.SOLAR_FLAME.get(), at, d);
        }
        s.level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.5f, 0.8f);
        s.pos = null;
    }

    private static Vec3 direction(int i, int n) {
        double y = 1.0 - 2.0 * (i + 0.5) / n;
        double r = Math.sqrt(1.0 - y * y);
        double a = i * 2.399963;    // angulo aureo
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static void sphere(ServerLevel level, Vec3 center, double radius, int points) {
        int n = Math.max(1, (int) Math.round(points * SolConfig.PARTICLE_DENSITY.get()));
        for (int i = 0; i < n; i++) {
            send(level, ModParticles.SOLAR_EMBER.get(), center.add(direction(i, n).scale(radius)), Vec3.ZERO);
        }
        send(level, ModParticles.SOLAR_FLAME.get(), center, Vec3.ZERO);
    }

    private static void send(ServerLevel level, ParticleOptions particle, Vec3 p, Vec3 v) {
        level.sendParticles(particle, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
    }
}
