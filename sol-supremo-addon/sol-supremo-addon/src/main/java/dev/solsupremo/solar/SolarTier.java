package dev.solsupremo.solar;

import net.minecraft.network.chat.Component;

/**
 * Tiers do Nivel Solar (NS, 0-100%). Valores definidos no design da passiva Zenite Solar.
 */
public enum SolarTier {
    //          id          min   dano   recarga raio   dps    cor
    EMBER   ("ember",    0,  0.00f, 0.00f, 0.0f, 0.0f, 0xB0603A),
    DAWN    ("dawn",    20,  0.10f, 0.05f, 2.0f, 0.5f, 0xFFC24A),
    BLAZING ("blazing", 45,  0.25f, 0.12f, 3.5f, 1.0f, 0xFFB000),
    RADIANT ("radiant", 70,  0.40f, 0.20f, 5.0f, 1.5f, 0xFFD84A),
    ZENITH  ("zenith",  90,  0.60f, 0.30f, 7.0f, 2.0f, 0xFFF2A8);

    /** Limiar da "Janela do Meio-Dia" (Coroa do Meio-Dia). Usado pela Ultimate. */
    public static final float NOON_CROWN_LEVEL = 95.0f;

    public final String id;
    public final int minLevel;
    /** Bonus de dano (0.60 = +60%). */
    public final float damageBonus;
    /** Reducao de recarga (0.30 = -30%). */
    public final float cooldownReduction;
    /** Raio da aura de calor, em blocos. */
    public final float auraRadius;
    /** Dano da aura em hp por segundo. */
    public final float auraDps;
    public final int color;

    SolarTier(String id, int minLevel, float damageBonus, float cooldownReduction,
              float auraRadius, float auraDps, int color) {
        this.id = id;
        this.minLevel = minLevel;
        this.damageBonus = damageBonus;
        this.cooldownReduction = cooldownReduction;
        this.auraRadius = auraRadius;
        this.auraDps = auraDps;
        this.color = color;
    }

    public static SolarTier fromLevel(float level) {
        SolarTier[] all = values();
        for (int i = all.length - 1; i >= 0; i--) {
            if (level >= all[i].minLevel) {
                return all[i];
            }
        }
        return EMBER;
    }

    public static SolarTier byOrdinal(int ordinal) {
        SolarTier[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, ordinal))];
    }

    public Component displayName() {
        return Component.translatable("tier.solsupremo." + id);
    }
}
