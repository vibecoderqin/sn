package com.supernuker.client.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum NukerMode {
    MULTI_CUBE;

    public Component label() {
        return Component.translatable("supernuker.mode." + name().toLowerCase(Locale.ROOT));
    }
}