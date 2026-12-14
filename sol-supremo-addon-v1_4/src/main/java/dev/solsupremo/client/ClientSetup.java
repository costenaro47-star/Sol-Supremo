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
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.solsupremo");

    /** Na ordem dos ids de Abilities: R, V, X, C, Z, G, H. */
    private static final KeyMapping[] ABILITY_KEYS = {
            key("pride", GLFW.GLFW_KEY_R), key("solar_orb", GLFW.GLFW_KEY_V),
            key("divine_sword", GLFW.GLFW_KEY_X), key("prominence", GLFW.GLFW_KEY_C),
            key("solar_dash", GLFW.GLFW_KEY_Z), key("the_one", GLFW.GLFW_KEY_G),
            key("inner_ember", GLFW.GLFW_KEY_H)};

    private static final boolean[] wasDown = new boolean[ABILITY_KEYS.length];

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.solsupremo." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, code, "key.categories.solsupremo");
    }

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
            for (KeyMapping k : ABILITY_KEYS) {
                event.register(k);
            }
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
            for (int id = 0; id < ABILITY_KEYS.length; id++) {
                boolean down = ABILITY_KEYS[id].isDown();
                if (down != wasDown[id]) {
                    wasDown[id] = down;
                    if (ClientSolarState.hasQuirk && Minecraft.getInstance().player != null) {
                        SolNetwork.CHANNEL.sendToServer(new SolNetwork.AbilityPacket(id, down));
                    }
                }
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
        int battery = ClientSolarState.batterySeconds;
        Component charge = Component.translatable("hud.solsupremo.battery",
                String.format("%d:%02d", battery / 60, battery % 60));
        g.drawString(font, charge, x - 6 - font.width(charge), y - 2,
                ClientSolarState.batteryOn ? 0xFFFFB000 : 0xFF888888, false);
        if (!ClientSolarState.aura) {
            g.drawString(font, Component.translatable("hud.solsupremo.aura_off"), x + barW + 6, y - 2, 0xFF888888, false);
        }
    }
}
