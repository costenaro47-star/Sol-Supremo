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

    public static final float INNER_EMBER_LEVEL = 30.0f;
    public static final int EMBER_MAX_CHARGE = 12000;   // 10 min

    private SolarLogic() {}

    // ------------------------------------------------------------------ tick

    public static void playerTick(ServerPlayer player, SolarData data) {
        int t = player.tickCount;
        if (t % 20 == 0) {
            secondTick(player, data);
        }
    }

    private static void secondTick(ServerPlayer player, SolarData data) {
        updateBattery(player, data);

        // 1) Nivel Solar: sobe devagar (+1/s), cai rapido (-5/s).
        if (data.override >= 0.0f) {
            data.level = data.override;
        } else {
            float target = SolarCalc.target(player);
            if (data.innerEmber) {
                target = Math.max(target, INNER_EMBER_LEVEL);
            }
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

    /** Chamado 1x por segundo: recarrega com sol de 30%+, gasta quando precisa sustentar. */
    private static void updateBattery(ServerPlayer player, SolarData data) {
        if (SolarCalc.target(player) >= INNER_EMBER_LEVEL) {
            // 2 ticks de carga por tick de sol: cheia em 5 minutos
            data.emberCharge = Math.min(EMBER_MAX_CHARGE, data.emberCharge + 40);
        } else if (data.innerEmber) {
            data.emberCharge = Math.max(0, data.emberCharge - 20);
            if (data.emberCharge == 0) {
                data.innerEmber = false;
                player.displayClientMessage(Component.translatable("msg.solsupremo.ember_empty"), true);
            }
        }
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

    // ------------------------------------------------------------------ util

    public static void toggleAura(ServerPlayer player, SolarData data) {
        data.auraEnabled = !data.auraEnabled;
        player.displayClientMessage(Component.translatable(
                data.auraEnabled ? "msg.solsupremo.aura_on" : "msg.solsupremo.aura_off"), true);
        sync(player, data);
    }

    public static void sync(ServerPlayer player, SolarData data) {
        SolNetwork.sendTo(player, new SolNetwork.SyncPacket(
                data.hasQuirk, data.level, data.auraEnabled, data.fatigueTicks / 20,
                data.emberCharge / 20, data.innerEmber));

        // Crescimento: so envia quando o degrau muda (ou na primeira vez).
        float scale = SolarGrowth.targetScale(data);
        if (scale != data.sentScale) {
            data.sentScale = scale;
            SolarGrowth.setScale(player.getUUID(), scale);
            SolNetwork.sendToTrackingAndSelf(player, new SolNetwork.GrowthPacket(player.getUUID(), scale));
        }
    }
}
