package dev.solsupremo.solar;

import dev.solsupremo.config.SolConfig;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.network.SolNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/** Logica servidor da passiva Zenite Solar. */
public final class SolarLogic {
    private static final UUID KNOCKBACK_UUID = UUID.fromString("5d2c9c7e-6b1f-4c0a-9a47-3f1a7e0c51aa");
    private static final String KNOCKBACK_NAME = "solsupremo.zenith_knockback";

    private SolarLogic() {}

    // ------------------------------------------------------------------ tick

    public static void playerTick(ServerPlayer player, SolarData data) {
        int t = player.tickCount;
        if (t % 20 == 0) {
            secondTick(player, data);
        }
        if (t % 4 == 0) {
            spawnVisuals(player, data);
        }
    }

    private static void secondTick(ServerPlayer player, SolarData data) {
        // 1) Nivel Solar: sobe devagar (+1/s), cai rapido (-5/s).
        if (data.override >= 0.0f) {
            data.level = data.override;
        } else {
            float target = SolarCalc.target(player);
            float delta = Mth.clamp(target - data.level, -5.0f, 1.0f);
            data.level = Mth.clamp(data.level + delta, 0.0f, 100.0f);
        }

        // 2) Fadiga do Crepusculo.
        if (data.fatigueTicks > 0) {
            data.fatigueTicks = Math.max(0, data.fatigueTicks - 20);
            if (data.fatigueTicks == 0) {
                player.displayClientMessage(Component.translatable("msg.solsupremo.fatigue_end"), true);
            }
        } else {
            if (data.level >= SolarTier.RADIANT.minLevel) {
                data.peaked = true;
            }
            if (data.peaked && data.level < SolarTier.DAWN.minLevel) {
                data.peaked = false;
                if (SolConfig.FATIGUE_ENABLED.get()) {
                    data.fatigueTicks = SolConfig.FATIGUE_SECONDS.get() * 20;
                    player.displayClientMessage(Component.translatable("msg.solsupremo.fatigue_start"), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                            SoundSource.PLAYERS, 0.8f, 0.7f);
                }
            }
        }

        // 3) Mudanca de tier (som + aviso).
        SolarTier now = data.effectiveTier();
        SolarTier before = SolarTier.byOrdinal(data.lastTier);
        if (now != before) {
            data.lastTier = now.ordinal();
            if (now.ordinal() > before.ordinal()) {
                onTierUp(player, now);
            }
        }

        // 4) Beneficios passivos.
        applyBenefits(player, now);

        // 5) Aura de calor.
        if (data.auraEnabled && now.auraRadius > 0.0f && SolConfig.AURA_DAMAGE_ENABLED.get()) {
            burnAround(player, now);
        }

        sync(player, data);
    }

    private static void onTierUp(ServerPlayer player, SolarTier tier) {
        ServerLevel level = player.serverLevel();
        SoundEvent sound;
        float volume = 0.7f;
        float pitch = 1.0f;
        switch (tier) {
            case DAWN -> { sound = SoundEvents.FIRECHARGE_USE; pitch = 1.3f; }
            case BLAZING -> { sound = SoundEvents.BLAZE_SHOOT; pitch = 0.9f; }
            case RADIANT -> { sound = SoundEvents.DRAGON_FIREBALL_EXPLODE; volume = 0.6f; pitch = 1.1f; }
            case ZENITH -> { sound = SoundEvents.BEACON_ACTIVATE; volume = 1.0f; pitch = 0.7f; }
            default -> { return; }
        }
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
        if (tier == SolarTier.ZENITH) {
            level.playSound(null, player.blockPosition(), SoundEvents.DRAGON_FIREBALL_EXPLODE,
                    SoundSource.PLAYERS, 1.0f, 0.6f);
        }
        player.displayClientMessage(
                Component.translatable("msg.solsupremo.tier_up", tier.displayName())
                        .withStyle(s -> s.withColor(tier.color)), true);

        // Explosao de brasas ao subir de tier (efeito visual de "ignicao").
        int n = 10 + tier.ordinal() * 8;
        for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2.0) * i / n;
            double sp = 0.12 + 0.03 * tier.ordinal();
            level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                    player.getX(), player.getY() + 0.2, player.getZ(),
                    0, Math.cos(a) * sp, 0.04, Math.sin(a) * sp, 1.0);
        }
    }

    // ------------------------------------------------------------------ beneficios

    private static void applyBenefits(ServerPlayer player, SolarTier tier) {
        if (tier.ordinal() >= SolarTier.BLAZING.ordinal()) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
        }
        if (tier.ordinal() >= SolarTier.RADIANT.ordinal()) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
        }
        setZenithKnockback(player, tier == SolarTier.ZENITH);

        SolarData data = SolarApi.get(player).orElse(null);
        if (data != null && data.fatigueTicks > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false, true));
        }
    }

    private static void setZenithKnockback(ServerPlayer player, boolean on) {
        AttributeInstance attr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attr == null) {
            return;
        }
        boolean has = attr.getModifier(KNOCKBACK_UUID) != null;
        if (on && !has) {
            attr.addTransientModifier(new AttributeModifier(KNOCKBACK_UUID, KNOCKBACK_NAME, 1.0,
                    AttributeModifier.Operation.ADDITION));
        } else if (!on && has) {
            attr.removeModifier(KNOCKBACK_UUID);
        }
    }

    /** Remove tudo que a passiva aplicou (ao revogar a Quirk). */
    public static void cleanup(ServerPlayer player) {
        setZenithKnockback(player, false);
    }

    // ------------------------------------------------------------------ aura

    private static void burnAround(ServerPlayer player, SolarTier tier) {
        double r = tier.auraRadius;
        float dmg = (float) (tier.auraDps * SolConfig.AURA_DAMAGE_SCALE.get());
        if (dmg <= 0.0f) {
            return;
        }
        AABB box = player.getBoundingBox().inflate(r);
        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> isValidTarget(player, e, r));
        for (LivingEntity e : targets) {
            e.hurt(player.level().damageSources().inFire(), dmg);
            if (tier == SolarTier.ZENITH) {
                e.setSecondsOnFire(4);
            }
        }
    }

    private static boolean isValidTarget(ServerPlayer owner, LivingEntity e, double radius) {
        if (e == owner || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) {
            return false;
        }
        if (owner.distanceToSqr(e) > radius * radius) {
            return false;
        }
        if (e.isAlliedTo(owner) || owner.isAlliedTo(e)) {
            return false;
        }
        if (e instanceof TamableAnimal pet && pet.isOwnedBy(owner)) {
            return false;
        }
        if (e instanceof Player && !SolConfig.AURA_HITS_PLAYERS.get()) {
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ visuais

    private static void spawnVisuals(ServerPlayer player, SolarData data) {
        SolarTier tier = data.effectiveTier();
        if (tier == SolarTier.EMBER || !data.auraEnabled || player.isSpectator()) {
            return;
        }
        double density = SolConfig.PARTICLE_DENSITY.get();
        if (density <= 0.0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        RandomSource rnd = player.getRandom();
        int o = tier.ordinal(); // 1..4
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        // Brasas no corpo.
        int embers = scaled(o + 1, density, rnd);
        for (int i = 0; i < embers; i++) {
            level.sendParticles(ModParticles.SOLAR_EMBER.get(),
                    x + rnd.nextGaussian() * 0.3, y + rnd.nextDouble() * 1.9, z + rnd.nextGaussian() * 0.3,
                    0, (rnd.nextDouble() - 0.5) * 0.04, 0.04 + rnd.nextDouble() * 0.05,
                    (rnd.nextDouble() - 0.5) * 0.04, 1.0);
        }

        // Chamas subindo do corpo (Flamejante+).
        if (o >= SolarTier.BLAZING.ordinal()) {
            int flames = scaled(o - 1, density, rnd);
            for (int i = 0; i < flames; i++) {
                level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                        x + rnd.nextGaussian() * 0.25, y + 0.2 + rnd.nextDouble() * 1.2, z + rnd.nextGaussian() * 0.25,
                        0, 0.0, 0.05 + rnd.nextDouble() * 0.03, 0.0, 1.0);
            }
        }

        // Anel de calor no chao, proporcional ao raio da aura.
        double ringRadius = tier.auraRadius * 0.55;
        int points = scaled(3 + o * 2, density, rnd);
        double offset = player.tickCount * 0.12;
        for (int i = 0; i < points; i++) {
            double a = offset + (Math.PI * 2.0) * i / Math.max(1, points);
            level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                    x + Math.cos(a) * ringRadius, y + 0.1, z + Math.sin(a) * ringRadius,
                    0, 0.0, 0.03 + 0.01 * o, 0.0, 1.0);
        }

        // Coroa do Zenite: coluna de chama acima da cabeca.
        if (tier == SolarTier.ZENITH) {
            int crown = scaled(3, density, rnd);
            for (int i = 0; i < crown; i++) {
                level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                        x + rnd.nextGaussian() * 0.15, y + 2.2 + rnd.nextDouble() * 0.6, z + rnd.nextGaussian() * 0.15,
                        0, 0.0, 0.12, 0.0, 1.0);
            }
        }
    }

    private static int scaled(int base, double density, RandomSource rnd) {
        double v = base * density;
        int whole = (int) v;
        return whole + (rnd.nextDouble() < (v - whole) ? 1 : 0);
    }

    // ------------------------------------------------------------------ util

    public static void toggleAura(ServerPlayer player, SolarData data) {
        data.auraEnabled = !data.auraEnabled;
        player.displayClientMessage(Component.translatable(
                data.auraEnabled ? "msg.solsupremo.aura_on" : "msg.solsupremo.aura_off"), true);
        sync(player, data);
    }

    public static void sync(ServerPlayer player, SolarData data) {
        SolNetwork.sendTo(player, new SolNetwork.SyncPacket(
                data.hasQuirk, data.level, data.auraEnabled, data.fatigueTicks / 20));
    }
}
