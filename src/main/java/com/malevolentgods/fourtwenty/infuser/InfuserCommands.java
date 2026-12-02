package com.malevolentgods.fourtwenty.infuser;

import com.malevolentgods.fourtwenty.domain.Tint;
import com.malevolentgods.fourtwenty.terpene.TerpeneDiscovery;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /fourtwenty colours catchall [player]} for operators: every colour counts as caught at the Infuser (the plainer grade, as a study
 * gives) and every terpene as discovered. For test servers and do-overs.
 */
@EventBusSubscriber(modid = "fourtwenty")
public final class InfuserCommands {
    private InfuserCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("fourtwenty").requires(s -> s.hasPermission(2))
                .then(Commands.literal("colours").then(Commands.literal("catchall")
                        .executes(c -> catchAll(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> catchAll(c.getSource(), EntityArgument.getPlayer(c, "player")))))));
    }

    private static int catchAll(CommandSourceStack src, ServerPlayer player) {
        InfuserState s = Infuser.get(player);
        List<String> keys = new ArrayList<>();
        for (Tint.Target t : Tint.get().targets()) {
            s.caught.merge(t.id(), 1, Math::max);
            keys.add(t.minecraft() ? "mc_" + t.id() : t.id());
        }
        Infuser.put(player, s);
        TerpeneDiscovery.learn(player, keys);
        int n = keys.size();
        src.sendSuccess(() -> Component.literal("Caught all " + n + " colours for " + player.getName().getString()), true);
        return n;
    }
}
