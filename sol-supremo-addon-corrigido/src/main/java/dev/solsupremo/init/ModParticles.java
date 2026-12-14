package dev.solsupremo.init;

import dev.solsupremo.SolSupremo;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, SolSupremo.MOD_ID);

    /** Chama dourada grande (aura, anel, coroa). */
    public static final RegistryObject<SimpleParticleType> SOLAR_FLAME =
            PARTICLES.register("solar_flame", () -> new SimpleParticleType(false));

    /** Brasa/faisca dourada pequena (corpo). */
    public static final RegistryObject<SimpleParticleType> SOLAR_EMBER =
            PARTICLES.register("solar_ember", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
