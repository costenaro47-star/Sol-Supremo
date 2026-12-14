package dev.solsupremo.item;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.config.SolConfig;
import dev.solsupremo.init.ModItems;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.solar.SolarApi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraft.util.RandomSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Passivas do Rhitta enquanto empunhado na mao principal. */
@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID)
public final class RhittaEvents {
    private RhittaEvents() {}

    /** True se o jogador tem o Rhitta na mao principal E e o portador (ou ele ainda nao tem dono). */
    public static boolean isHolding(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        return stack.is(ModItems.RHITTA.get()) && RhittaItem.canWield(stack, player);
    }

    /** Quem nao e o portador nao consegue atacar com o Rhitta. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();
        if (stack.is(ModItems.RHITTA.get()) && !RhittaItem.canWield(stack, player)) {
            event.setCanceled(true);
            if (!player.level().isClientSide) {
                player.displayClientMessage(Component.translatable("msg.solsupremo.rhitta_denied"), true);
            }
        }
    }

    /**
     * Com o Rhitta na mao principal:
     *  - TODO ataque do usuario (item, punho, projetil, moves de outros mods) fica mais forte;
     *  - TODO alvo atingido pega fogo.
     */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == attacker || !isHolding(attacker)) {
            return;
        }

        event.setAmount(event.getAmount() * (1.0f + (float) (double) SolConfig.RHITTA_DAMAGE_BONUS.get()));

        // Fogo: base + 1s por tier solar (se o usuario tiver a Quirk). Funciona sem a Quirk.
        int seconds = SolConfig.RHITTA_FIRE_SECONDS.get() + SolarApi.tier(attacker).ordinal();
        target.setSecondsOnFire(seconds);

        if (attacker.level() instanceof ServerLevel level) {
            RandomSource rnd = attacker.getRandom();
            for (int i = 0; i < 10; i++) {
                level.sendParticles(ModParticles.SOLAR_FLAME.get(),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        0, (rnd.nextDouble() - 0.5) * 0.25, 0.08 + rnd.nextDouble() * 0.1,
                        (rnd.nextDouble() - 0.5) * 0.25, 1.0);
            }
        }
    }

    /** Brasas saindo da lamina enquanto empunhado. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 4 != 0 || !isHolding(player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        double density = SolConfig.PARTICLE_DENSITY.get();
        RandomSource rnd = player.getRandom();
        if (rnd.nextDouble() > density) {
            return;
        }
        // Posicao aproximada da mao principal (a direita do jogador).
        double yaw = Math.toRadians(player.getYRot());
        double hx = player.getX() + Math.cos(yaw) * -0.45 + -Math.sin(yaw) * 0.35;
        double hz = player.getZ() + Math.sin(yaw) * -0.45 + Math.cos(yaw) * 0.35;
        double hy = player.getY() + 1.1;
        level.sendParticles(ModParticles.SOLAR_EMBER.get(), hx, hy + rnd.nextDouble() * 0.6, hz,
                0, (rnd.nextDouble() - 0.5) * 0.03, 0.05, (rnd.nextDouble() - 0.5) * 0.03, 1.0);
        level.sendParticles(ModParticles.SOLAR_FLAME.get(), hx, hy + 0.3 + rnd.nextDouble() * 0.5, hz,
                0, 0.0, 0.04, 0.0, 1.0);
    }
}
