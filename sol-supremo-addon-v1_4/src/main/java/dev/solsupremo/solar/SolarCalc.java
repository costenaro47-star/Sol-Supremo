package dev.solsupremo.solar;

import dev.solsupremo.config.SolConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Calcula o Nivel Solar ALVO (0-100) de um jogador.
 * O valor real do jogador (SolarData.level) se aproxima deste alvo de forma suavizada.
 */
public final class SolarCalc {
    private static final int DAY_LENGTH = 24000;
    private static final int NOON = 6000;
    private static final int HALF_DAYLIGHT = 6000;

    private SolarCalc() {}

    /** Curva diurna pura: 0 no nascer/por do sol, 100 ao meio-dia. */
    public static float dayCurve(long dayTime) {
        long t = Math.floorMod(dayTime, (long) DAY_LENGTH);
        long d = Math.abs(t - NOON);
        d = Math.min(d, DAY_LENGTH - d); // distancia circular ao meio-dia
        if (d >= HALF_DAYLIGHT) {
            return 0.0f;
        }
        double c = Math.cos(Math.PI * d / (2.0 * HALF_DAYLIGHT));
        return (float) (Math.pow(c, 1.5) * 100.0);
    }

    /** Nivel Solar alvo natural: nunca passa de naturalCap (padrao 80%). Acima disso so por habilidades. */
    public static float target(Player player) {
        float cap = (float) (double) SolConfig.NATURAL_CAP.get();
        return Math.min(rawTarget(player), cap);
    }

    private static float rawTarget(Player player) {
        Level level = player.level();

        if (level.dimension() == Level.NETHER) {
            return (float) (double) SolConfig.NETHER_LEVEL.get();
        }
        if (level.dimension() == Level.END) {
            return (float) (double) SolConfig.END_LEVEL.get();
        }
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasFixedTime()) {
            return 0.0f;
        }

        float base = dayCurve(level.getDayTime());

        BlockPos head = BlockPos.containing(player.getEyePosition());
        if (!level.canSeeSky(head)) {
            base = Math.min(base, (float) (double) SolConfig.UNDERGROUND_CAP.get());
        } else if (level.isThundering() && level.isRainingAt(head)) {
            base *= (float) (double) SolConfig.THUNDER_MULTIPLIER.get();
        } else if (level.isRainingAt(head)) {
            base *= (float) (double) SolConfig.RAIN_MULTIPLIER.get();
        }
        return Mth.clamp(base, 0.0f, 100.0f);
    }
}
