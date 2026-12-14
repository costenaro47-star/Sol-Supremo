package dev.solsupremo.solar;

import dev.solsupremo.config.SolConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * API publica (lado servidor) para as proximas habilidades da Quirk usarem a passiva.
 *
 * Exemplo em uma habilidade futura:
 * <pre>
 *   float dano = base * SolarApi.damageMultiplier(player);
 *   int recarga = Math.round(baseTicks * SolarApi.cooldownMultiplier(player));
 *   if (SolarApi.isNoonCrown(player)) { ... Ultimate liberada ... }
 * </pre>
 */
public final class SolarApi {
    private SolarApi() {}

    public static Optional<SolarData> get(Player player) {
        return player.getCapability(SolarCaps.SOLAR).resolve();
    }

    public static boolean hasQuirk(Player player) {
        return get(player).map(d -> d.hasQuirk).orElse(false);
    }

    /** Nivel Solar atual, 0-100. 0 se o jogador nao tem a Quirk. */
    public static float solarLevel(Player player) {
        return get(player).filter(d -> d.hasQuirk).map(d -> d.level).orElse(0.0f);
    }

    /** Limite do Nivel Solar obtido normalmente (padrao 80). */
    public static float naturalCap() {
        return (float) (double) SolConfig.NATURAL_CAP.get();
    }

    /**
     * Para habilidades: eleva o Nivel Solar acima do limite natural (ate 100).
     * O nivel so sobe (nunca reduz). Depois que a habilidade para de chamar, o nivel
     * volta sozinho ao limite natural (cai 5 por segundo).
     */
    public static void grantLevel(ServerPlayer player, float level) {
        get(player).filter(d -> d.hasQuirk).ifPresent(d -> {
            d.level = Math.max(d.level, Mth.clamp(level, 0.0f, 100.0f));
            SolarLogic.sync(player, d);
        });
    }

    /** Tier efetivo (EMBER durante a Fadiga do Crepusculo ou sem a Quirk). */
    public static SolarTier tier(Player player) {
        return get(player).filter(d -> d.hasQuirk).map(SolarData::effectiveTier).orElse(SolarTier.EMBER);
    }

    /** Multiplicador de dano: 1.0 ate 1.6 (no Zenite). */
    public static float damageMultiplier(Player player) {
        return 1.0f + tier(player).damageBonus * (float) (double) SolConfig.DAMAGE_BONUS_SCALE.get();
    }

    /** Multiplicador de recarga: 1.0 ate 0.7 (no Zenite). Multiplique o tempo base da habilidade. */
    public static float cooldownMultiplier(Player player) {
        return 1.0f - tier(player).cooldownReduction;
    }

    /** Janela do Meio-Dia: NS >= 95% e sem Fadiga. Requisito da Ultimate. */
    public static boolean isNoonCrown(Player player) {
        return get(player)
                .filter(d -> d.hasQuirk && d.fatigueTicks <= 0)
                .map(d -> d.level >= SolarTier.NOON_CROWN_LEVEL)
                .orElse(false);
    }
}
