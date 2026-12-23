package com.itercio.event;

import java.util.Optional;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class WaystoneTeleportInterceptor {
    private static final double CHANCE = 0.05D;
    private static final String[] MESSAGES = {
            "The waystone shudders... something is wrong with it.",
            "The runes go dark. The waystone was never a waystone.",
            "The stone groans and rises on legs of its own.",
            "Nani ??!?"
    };

    public static void register() {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystoneTeleportInterceptor::onTeleport);
    }

    private static void onTeleport(WaystoneTeleportEvent.Pre event) {
    IWaystoneTeleportContext context = event.getContext();
    if (!(context.getEntity() instanceof ServerPlayer player)) {
        return;
    }

    IWaystone source = context.getFromWaystone();
    if (source == null) {
        return; // warp scrolls / warp stones have no source waystone
    }

    ServerLevel level = player.serverLevel();
    if (!source.getDimension().equals(level.dimension())) {
        return;
    }

    if (level.getRandom().nextDouble() >= CHANCE) {
        return;
    }

    if (MimicSpawner.spawn(level, source.getPos())) {
        event.setCanceled(true);
        player.closeContainer();
        String msg = MESSAGES[level.getRandom().nextInt(MESSAGES.length)];
        player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
}