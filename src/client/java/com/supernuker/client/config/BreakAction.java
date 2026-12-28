package com.supernuker.client.config;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum BreakAction {
    START_DESTROY_BLOCK,
    CONTINUE_DESTROY_BLOCK,
    START_STOP_DESTROY_BLOCK,
    STOP_DESTROY_BLOCK,
    ABORT_DESTROY_BLOCK;

    public Component label() {
        return Component.translatable("supernuker.action." + name().toLowerCase(Locale.ROOT));
    }
}