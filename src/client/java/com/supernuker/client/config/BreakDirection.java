package com.supernuker.client.config;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum BreakDirection {
    AUTO(null),
    DOWN(Direction.DOWN),
    UP(Direction.UP),
    NORTH(Direction.NORTH),
    SOUTH(Direction.SOUTH),
    WEST(Direction.WEST),
    EAST(Direction.EAST);

    private final Direction direction;

    BreakDirection(Direction direction) {
        this.direction = direction;
    }

    public Direction direction() {
        return direction;
    }

    public Component label() {
        return Component.translatable("supernuker.direction." + name().toLowerCase(Locale.ROOT));
    }
}