package com.supernuker.client.hud;

import com.supernuker.client.SuperNukerClient;
import com.supernuker.client.config.ConfigManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class NukerHud {
    private NukerHud() {
    }

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SuperNukerClient.MOD_ID, "indicator"), (graphics, deltaTracker) -> {
            if (SuperNukerClient.engine().isEnabled() && ConfigManager.get().hud) {
                graphics.text(Minecraft.getInstance().font, Component.translatable("supernuker.hud.active"), 4, 4, 0xFFFF5555, true);
            }
        });
    }
}