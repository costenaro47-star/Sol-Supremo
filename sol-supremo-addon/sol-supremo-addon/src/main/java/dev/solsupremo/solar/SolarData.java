package dev.solsupremo.solar;

import net.minecraft.nbt.CompoundTag;

/** Estado da Quirk por jogador (guardado como capability). */
public class SolarData {
    public boolean hasQuirk = false;
    /** Nivel Solar atual, suavizado (0-100). */
    public float level = 0.0f;
    /** Aura ligada/desligada pelo jogador ("Suprimir Aura"). */
    public boolean auraEnabled = true;
    /** Ticks restantes de Fadiga do Crepusculo. */
    public int fatigueTicks = 0;
    /** True se o jogador chegou a Radiante (70%+) e ainda nao "caiu" abaixo de 20%. */
    public boolean peaked = false;
    /** Ultimo tier notificado (para detectar subida/descida). */
    public int lastTier = 0;
    /** Override de debug (/solsupremo set). Negativo = sem override. Nao e salvo. */
    public float override = -1.0f;

    public SolarTier tier() {
        return SolarTier.fromLevel(level);
    }

    /** Tier que realmente vale para bonus/aura: EMBER durante a Fadiga. */
    public SolarTier effectiveTier() {
        return fatigueTicks > 0 ? SolarTier.EMBER : tier();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("hasQuirk", hasQuirk);
        tag.putFloat("level", level);
        tag.putBoolean("auraEnabled", auraEnabled);
        tag.putInt("fatigueTicks", fatigueTicks);
        tag.putBoolean("peaked", peaked);
        tag.putInt("lastTier", lastTier);
        return tag;
    }

    public void load(CompoundTag tag) {
        hasQuirk = tag.getBoolean("hasQuirk");
        level = tag.getFloat("level");
        auraEnabled = !tag.contains("auraEnabled") || tag.getBoolean("auraEnabled");
        fatigueTicks = tag.getInt("fatigueTicks");
        peaked = tag.getBoolean("peaked");
        lastTier = tag.getInt("lastTier");
    }

    public void copyFrom(SolarData other) {
        load(other.save());
    }
}
