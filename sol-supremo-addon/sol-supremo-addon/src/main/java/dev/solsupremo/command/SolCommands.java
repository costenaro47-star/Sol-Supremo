package dev.solsupremo.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.solsupremo.SolSupremo;
import dev.solsupremo.init.ModItems;
import dev.solsupremo.item.RhittaItem;
import net.minecraft.world.item.ItemStack;
import dev.solsupremo.solar.SolarApi;
import dev.solsupremo.solar.SolarData;
import dev.solsupremo.solar.SolarLogic;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.BiConsumer;

/**
 * /solsupremo grant|revoke [jogador]
 * /solsupremo set <0-100> | reset      (debug: fixa o Nivel Solar)
 * /solsupremo info
 */
@Mod.EventBusSubscriber(modid = SolSupremo.MOD_ID)
public final class SolCommands {
    private SolCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("solsupremo")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("grant")
                        .executes(c -> apply(c, self(c), SolCommands::grant))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(c -> apply(c, EntityArgument.getPlayer(c, "target"), SolCommands::grant))))
                .then(Commands.literal("revoke")
                        .executes(c -> apply(c, self(c), SolCommands::revoke))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(c -> apply(c, EntityArgument.getPlayer(c, "target"), SolCommands::revoke))))
                .then(Commands.literal("set")
                        .then(Commands.argument("level", FloatArgumentType.floatArg(0.0f, 100.0f))
                                .executes(c -> {
                                    float v = FloatArgumentType.getFloat(c, "level");
                                    return apply(c, self(c), (p, data) -> {
                                        data.override = v;
                                        data.level = v;
                                        SolarLogic.sync(p, data);
                                    });
                                })))
                .then(Commands.literal("reset")
                        .executes(c -> apply(c, self(c), (p, data) -> data.override = -1.0f)))
                .then(Commands.literal("rhitta")
                        .then(Commands.literal("unbind").executes(c -> {
                            ServerPlayer p = self(c);
                            ItemStack s = p.getMainHandItem();
                            if (!s.is(ModItems.RHITTA.get())) {
                                c.getSource().sendFailure(Component.literal("Segure o Rhitta na mao principal."));
                                return 0;
                            }
                            RhittaItem.unbind(s);
                            c.getSource().sendSuccess(() -> Component.literal("Rhitta sem portador."), true);
                            return 1;
                        }))
                        .then(Commands.literal("bind")
                                .then(Commands.argument("target", EntityArgument.player()).executes(c -> {
                                    ServerPlayer p = self(c);
                                    ServerPlayer t = EntityArgument.getPlayer(c, "target");
                                    ItemStack s = p.getMainHandItem();
                                    if (!s.is(ModItems.RHITTA.get())) {
                                        c.getSource().sendFailure(Component.literal("Segure o Rhitta na mao principal."));
                                        return 0;
                                    }
                                    RhittaItem.bind(s, t);
                                    c.getSource().sendSuccess(() -> Component.literal(
                                            "Portador: " + t.getName().getString()), true);
                                    return 1;
                                }))))
                .then(Commands.literal("info")
                        .executes(SolCommands::info)));
    }

    private static ServerPlayer self(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return c.getSource().getPlayerOrException();
    }

    private static int apply(CommandContext<CommandSourceStack> c, ServerPlayer target,
                             BiConsumer<ServerPlayer, SolarData> action) {
        return SolarApi.get(target).map(data -> {
            action.accept(target, data);
            c.getSource().sendSuccess(() -> Component.literal("OK: " + target.getName().getString()), true);
            return 1;
        }).orElse(0);
    }

    private static void grant(ServerPlayer p, SolarData data) {
        data.hasQuirk = true;
        data.auraEnabled = true;
        SolarLogic.sync(p, data);
    }

    private static void revoke(ServerPlayer p, SolarData data) {
        data.hasQuirk = false;
        data.level = 0.0f;
        data.fatigueTicks = 0;
        data.peaked = false;
        data.lastTier = 0;
        data.override = -1.0f;
        SolarLogic.cleanup(p);
        SolarLogic.sync(p, data);
    }

    private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = self(c);
        return SolarApi.get(p).map(data -> {
            String msg = String.format("Quirk=%s NS=%.1f%% tier=%s fadiga=%ds aura=%s override=%s",
                    data.hasQuirk, data.level, data.effectiveTier().id, data.fatigueTicks / 20,
                    data.auraEnabled, data.override >= 0 ? String.valueOf(data.override) : "off");
            c.getSource().sendSuccess(() -> Component.literal(msg), false);
            return 1;
        }).orElse(0);
    }
}
