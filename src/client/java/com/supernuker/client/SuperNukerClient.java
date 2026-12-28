package com.supernuker.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.supernuker.client.command.NukerCommands;
import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.hud.NukerHud;
import com.supernuker.client.nuker.NukerEngine;
import com.supernuker.client.screen.NukerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class SuperNukerClient implements ClientModInitializer {
    public static final String MOD_ID = "supernuker";

    private static final NukerEngine ENGINE = new NukerEngine();

    private static KeyMapping toggleKey;
    private static KeyMapping screenKey;
    private static boolean screenRequested;
    private static boolean toggleKeyWasDown;

    public static NukerEngine engine() {
        return ENGINE;
    }

    public static void requestScreen() {
        screenRequested = true;
    }

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.supernuker.toggle", InputConstants.KEY_M, category));
        screenKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.supernuker.screen", InputConstants.KEY_N, category));
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            ENGINE.disableSilently();
            screenRequested = false;
        });
        NukerCommands.register();
        NukerHud.register();
    }

    private void onTick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        handleToggleKey();
        boolean openScreen = screenRequested;
        screenRequested = false;
        while (screenKey.consumeClick()) {
            openScreen = true;
        }
        if (openScreen) {
            client.gui.setScreen(new NukerScreen());
        }
        ENGINE.tick(client);
    }

    private void handleToggleKey() {
        boolean down = toggleKey.isDown();
        boolean hold = ConfigManager.get().holdToActivate;
        while (toggleKey.consumeClick()) {
            if (!hold) {
                ENGINE.toggle();
            }
        }
        if (hold && down != toggleKeyWasDown) {
            ENGINE.setEnabled(down);
        }
        toggleKeyWasDown = down;
    }
}