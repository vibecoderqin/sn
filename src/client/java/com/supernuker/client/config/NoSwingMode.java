package com.supernuker.client.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum NoSwingMode {
    CLIENT_SIDE,
    SERVER_SIDE;

    public Component label() {
        return Component.translatable("supernuker.noswing." + name().toLowerCase(Locale.ROOT));
    }
}