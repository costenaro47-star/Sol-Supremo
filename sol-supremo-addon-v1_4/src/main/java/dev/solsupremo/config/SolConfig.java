package dev.solsupremo.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class SolConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue FATIGUE_ENABLED;
    public static final ForgeConfigSpec.IntValue FATIGUE_SECONDS;
    public static final ForgeConfigSpec.BooleanValue AURA_DAMAGE_ENABLED;
    public static final ForgeConfigSpec.DoubleValue AURA_DAMAGE_SCALE;
    public static final ForgeConfigSpec.BooleanValue AURA_HITS_PLAYERS;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_BONUS_SCALE;
    public static final ForgeConfigSpec.DoubleValue UNDERGROUND_CAP;
    public static final ForgeConfigSpec.DoubleValue NATURAL_CAP;
    public static final ForgeConfigSpec.DoubleValue NETHER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue END_LEVEL;
    public static final ForgeConfigSpec.DoubleValue RAIN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue THUNDER_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue PARTICLE_DENSITY;
    public static final ForgeConfigSpec.BooleanValue GROWTH_ENABLED;
    public static final ForgeConfigSpec.IntValue GROWTH_STEP_PERCENT;
    public static final ForgeConfigSpec.DoubleValue GROWTH_PER_STEP;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("fatigue");
        FATIGUE_ENABLED = b.comment("Fadiga do Crepusculo: penalidade apos o sol cair de Radiante (70%+) para menos de 20%.")
                .define("enabled", true);
        FATIGUE_SECONDS = b.comment("Duracao da Fadiga do Crepusculo, em segundos.")
                .defineInRange("seconds", 60, 5, 600);
        b.pop();

        b.push("aura");
        AURA_DAMAGE_ENABLED = b.comment("Se a aura de calor causa dano. Falso = so visual.")
                .define("damageEnabled", true);
        AURA_DAMAGE_SCALE = b.comment("Multiplicador do dano da aura (1.0 = valores do design).")
                .defineInRange("damageScale", 1.0, 0.0, 10.0);
        AURA_HITS_PLAYERS = b.comment("Se a aura tambem queima outros jogadores (nao aliados).")
                .define("hitsPlayers", true);
        PARTICLE_DENSITY = b.comment("Densidade das particulas da aura (0 a 1). Reduza se houver lag.")
                .defineInRange("particleDensity", 1.0, 0.0, 1.0);
        b.pop();

        b.push("power");
        DAMAGE_BONUS_SCALE = b.comment("Multiplicador do bonus de dano por tier (1.0 = valores do design).")
                .defineInRange("damageBonusScale", 1.0, 0.0, 5.0);
        b.pop();

        b.push("sun");
        NATURAL_CAP = b.comment("Limite do Nivel Solar obtido NORMALMENTE (pelo sol). Acima disso so por habilidades.")
                .defineInRange("naturalCap", 80.0, 0.0, 100.0);
        UNDERGROUND_CAP = b.comment("Nivel Solar maximo sem visao do ceu (cavernas, interiores).")
                .defineInRange("undergroundCap", 25.0, 0.0, 100.0);
        NETHER_LEVEL = b.comment("Nivel Solar fixo no Nether.")
                .defineInRange("netherLevel", 35.0, 0.0, 100.0);
        END_LEVEL = b.comment("Nivel Solar fixo no End.")
                .defineInRange("endLevel", 20.0, 0.0, 100.0);
        RAIN_MULTIPLIER = b.comment("Multiplicador do sol sob chuva.")
                .defineInRange("rainMultiplier", 0.6, 0.0, 1.0);
        THUNDER_MULTIPLIER = b.comment("Multiplicador do sol sob tempestade.")
                .defineInRange("thunderMultiplier", 0.4, 0.0, 1.0);
        b.pop();

        b.push("growth");
        GROWTH_ENABLED = b.comment("Crescimento: o corpo cresce conforme o Nivel Solar armazenado.")
                .define("enabled", true);
        GROWTH_STEP_PERCENT = b.comment("A cada quantos % de Nivel Solar o corpo cresce um degrau.")
                .defineInRange("stepPercent", 20, 5, 50);
        GROWTH_PER_STEP = b.comment("Quanto cresce por degrau (0.10 = +10% de tamanho). Com 20% por degrau, 100% de sol = 5 degraus.")
                .defineInRange("growthPerStep", 0.10, 0.0, 0.5);
        b.pop();

        SPEC = b.build();
    }

    private SolConfig() {}
}
