package dev.solsupremo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.solsupremo.SolSupremo;
import dev.solsupremo.solar.SolarGrowth;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cliente: escala o modelo do jogador (com transicao suave) conforme o crescimento. */
@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID, value = Dist.CLIENT)
public final class ClientGrowth {
    /** Escala exibida (suavizada) por jogador; so guarda quem esta diferente de 1. */
    private static final Map<UUID, Float> SHOWN = new HashMap<>();
    private static final Deque<Boolean> PUSHED = new ArrayDeque<>();

    private ClientGrowth() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        SHOWN.entrySet().removeIf(e -> {
            float target = SolarGrowth.scaleOf(e.getKey());
            float v = e.getValue();
            v += Mth.clamp(target - v, -0.01f, 0.01f);
            e.setValue(v);
            return target == 1.0f && Math.abs(v - 1.0f) < 0.001f;
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        UUID id = event.getEntity().getUUID();
        float target = SolarGrowth.scaleOf(id);
        Float shown = SHOWN.get(id);
        float s;
        if (shown == null) {
            s = target;
            if (target != 1.0f) {
                SHOWN.put(id, target);
            }
        } else {
            s = shown;
        }
        boolean push = Math.abs(s - 1.0f) > 0.001f;
        PUSHED.push(push);
        if (push) {
            PoseStack ps = event.getPoseStack();
            ps.pushPose();
            ps.scale(s, s, s);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (!PUSHED.isEmpty() && PUSHED.pop()) {
            event.getPoseStack().popPose();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SHOWN.clear();
        PUSHED.clear();
        SolarGrowth.clear();
    }
}
