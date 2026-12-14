package dev.solsupremo.solar;

import dev.solsupremo.config.SolConfig;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Crescimento: a cada degrau de Nivel Solar (20% por padrao) o corpo cresce um pouco.
 * Escala = 1 + degraus * growthPerStep  (padrao: 100% de sol = 5 degraus = x1.5).
 *
 * O servidor calcula a escala e avisa os clientes; as escalas ficam neste mapa (por UUID)
 * e sao lidas pelo evento de tamanho (hitbox) e pelo render (cliente).
 */
public final class SolarGrowth {
    private static final Map<UUID, Float> SCALES = new ConcurrentHashMap<>();
    /** Escala ja aplicada em cada entidade (para saber quando chamar refreshDimensions). */
    private static final Map<Player, Float> APPLIED = Collections.synchronizedMap(new WeakHashMap<>());

    private SolarGrowth() {}

    /** Escala alvo de um jogador, calculada no servidor a partir do Nivel Solar. */
    public static float targetScale(SolarData data) {
        if (!data.hasQuirk || !SolConfig.GROWTH_ENABLED.get()) {
            return 1.0f;
        }
        int step = Math.max(1, SolConfig.GROWTH_STEP_PERCENT.get());
        int steps = (int) (data.level / step);
        return 1.0f + steps * SolConfig.GROWTH_PER_STEP.get().floatValue();
    }

    public static float scaleOf(UUID id) {
        return SCALES.getOrDefault(id, 1.0f);
    }

    public static void setScale(UUID id, float scale) {
        if (scale == 1.0f) {
            SCALES.remove(id);
        } else {
            SCALES.put(id, scale);
        }
    }

    public static void remove(UUID id) {
        SCALES.remove(id);
    }

    public static void clear() {
        SCALES.clear();
    }

    /** Chama refreshDimensions() quando a escala mudou desde a ultima vez para esta entidade. */
    public static void refreshIfNeeded(Player player) {
        float s = scaleOf(player.getUUID());
        Float prev = APPLIED.get(player);
        float applied = prev == null ? 1.0f : prev;
        if (applied != s) {
            APPLIED.put(player, s);
            player.refreshDimensions();
        }
    }
}
