package dev.solsupremo.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.solsupremo.SolSupremo;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.network.SolNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientSetup {
    public static final KeyMapping TOGGLE_AURA = new KeyMapping(
            "key.solsupremo.toggle_aura", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.solsupremo");

    private ClientSetup() {}

    @Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void particles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ModParticles.SOLAR_FLAME.get(), set -> new SolarParticle.Provider(set, 0.55f, 22));
            event.registerSpriteSet(ModParticles.SOLAR_EMBER.get(), set -> new SolarParticle.Provider(set, 0.16f, 26));
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_AURA);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("solar_level", (gui, g, partialTick, width, height) ->
                    renderHud(gui.getFont(), g, width, height));
        }
    }

    @Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void clientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            while (TOGGLE_AURA.consumeClick()) {
                if (ClientSolarState.hasQuirk) {
                    SolNetwork.CHANNEL.sendToServer(new SolNetwork.ToggleAuraPacket());
                }
            }
        }
    }

    private static void renderHud(net.minecraft.client.gui.Font font, GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientSolarState.hasQuirk || mc.options.hideGui || mc.player == null) {
            return;
        }
        var tier = ClientSolarState.tier();
        float level = ClientSolarState.level;

        Component label = ClientSolarState.fatigueSeconds > 0
                ? Component.translatable("hud.solsupremo.fatigue", ClientSolarState.fatigueSeconds)
                : Component.translatable("hud.solsupremo.level", Math.round(level), tier.displayName());

        int barW = 81;
        int x = width / 2 - barW / 2;
        int y = height - 66;

        g.drawCenteredString(font, label, width / 2, y - 11, 0xFF000000 | tier.color);

        g.fill(x - 1, y - 1, x + barW + 1, y + 4, 0xAA000000);
        int fill = Mth.floor((barW) * Mth.clamp(level, 0.0f, 100.0f) / 100.0f);
        g.fill(x, y, x + fill, y + 3, 0xFF000000 | tier.color);
        // marcador da Janela do Meio-Dia (95%)
        int mark = x + Mth.floor(barW * 0.95f);
        g.fill(mark, y - 2, mark + 1, y + 5, 0xFFFFFFFF);
        if (!ClientSolarState.aura) {
            g.drawString(font, Component.translatable("hud.solsupremo.aura_off"), x + barW + 6, y - 2, 0xFF888888, false);
        }
    }
}
