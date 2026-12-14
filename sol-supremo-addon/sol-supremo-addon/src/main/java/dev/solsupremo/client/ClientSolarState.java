package dev.solsupremo.client;

import dev.solsupremo.solar.SolarTier;

/** Copia local (cliente) do estado solar do proprio jogador, para o HUD. Sem imports de classes so-cliente. */
public final class ClientSolarState {
    public static volatile boolean hasQuirk;
    public static volatile float level;
    public static volatile boolean aura = true;
    public static volatile int fatigueSeconds;

    private ClientSolarState() {}

    public static void update(boolean hasQuirk, float level, boolean aura, int fatigueSeconds) {
        ClientSolarState.hasQuirk = hasQuirk;
        ClientSolarState.level = level;
        ClientSolarState.aura = aura;
        ClientSolarState.fatigueSeconds = fatigueSeconds;
    }

    public static SolarTier tier() {
        return fatigueSeconds > 0 ? SolarTier.EMBER : SolarTier.fromLevel(level);
    }
}
