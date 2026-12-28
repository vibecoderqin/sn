package com.supernuker.client.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum ListMode {
    WHITELIST,
    BLACKLIST;

    public Component label() {
        return Component.translatable("supernuker.list." + name().toLowerCase(Locale.ROOT));
    }
}