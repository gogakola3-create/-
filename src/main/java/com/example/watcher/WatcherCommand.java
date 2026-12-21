package com.example.watcher;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class WatcherCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("watcher")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("summon").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ServerLevel level = p.serverLevel();
                    WatcherEntity w = Watcher.WATCHER.get().create(level);
                    if (w == null) return 0;

                    double rad = Math.toRadians(p.getYRot());
                    double x = p.getX() - Math.sin(rad) * 3.0D;
                    double z = p.getZ() + Math.cos(rad) * 3.0D;
                    w.moveTo(x, p.getY(), z, p.getYRot() + 180.0F, 0F);
                    level.addFreshEntity(w);

                    ctx.getSource().sendSuccess(() -> Component.literal("Наблюдатель призван"), true);
                    return 1;
                })));
    }
}
