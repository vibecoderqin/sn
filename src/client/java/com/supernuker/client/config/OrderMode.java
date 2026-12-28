package com.supernuker.client.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum OrderMode {
    NORMAL,
    RANDOMISED;

    public Component label() {
        return Component.translatable("supernuker.order." + name().toLowerCase(Locale.ROOT));
    }
}