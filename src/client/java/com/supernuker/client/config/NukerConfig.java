package com.supernuker.client.config;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class NukerConfig {
    public static final int MAX_PERIOD = 200;
    public static final int MAX_BLOCKS_PER_PERIOD = 64;
    public static final int MAX_BOOST_SECONDS = 3600;

    public List<NukeCube> cubes = new ArrayList<>();
    public NukerMode mode = NukerMode.MULTI_CUBE;
    public OrderMode order = OrderMode.NORMAL;
    public ListMode listMode = ListMode.BLACKLIST;
    public Set<String> whitelist = new LinkedHashSet<>();
    public Set<String> blacklist = new LinkedHashSet<>();
    public BreakAction action = BreakAction.START_DESTROY_BLOCK;
    public BreakDirection direction = BreakDirection.AUTO;
    public NoSwingMode noSwing = NoSwingMode.CLIENT_SIDE;
    public boolean noSwingEnabled = true;
    public int period = 1;
    public int blocksPerPeriod = 1;
    public double timer = 1.0;
    public boolean boostEnabled;
    public int boostIntervalSeconds = 60;
    public int boostDurationSeconds = 5;
    public int boostBlocksPerPeriod = 4;
    public int chancePercent;
    public int chanceBlocksPerPeriod = 3;
    public boolean includeAir;
    public boolean holdToActivate;
    public boolean brokenBlocksMessage;
    public boolean chatFeedback = true;
    public boolean hud = true;

    public Set<String> activeList() {
        return listMode == ListMode.WHITELIST ? whitelist : blacklist;
    }

    public void setPeriod(int value) {
        period = Math.clamp(value, 1, MAX_PERIOD);
    }

    public void setBlocksPerPeriod(int value) {
        blocksPerPeriod = Math.clamp(value, 1, MAX_BLOCKS_PER_PERIOD);
    }

    public void setTimer(double value) {
        timer = Double.isFinite(value) ? Math.clamp(Math.round(value * 10), 10, 20) / 10.0 : 1.0;
    }

    public void setBoostIntervalSeconds(int value) {
        boostIntervalSeconds = Math.clamp(value, 1, MAX_BOOST_SECONDS);
    }

    public void setBoostDurationSeconds(int value) {
        boostDurationSeconds = Math.clamp(value, 1, MAX_BOOST_SECONDS);
    }

    public void setBoostBlocksPerPeriod(int value) {
        boostBlocksPerPeriod = Math.clamp(value, 1, MAX_BLOCKS_PER_PERIOD);
    }

    public void setChancePercent(int value) {
        chancePercent = Math.clamp(value, 0, 100);
    }

    public void setChanceBlocksPerPeriod(int value) {
        chanceBlocksPerPeriod = Math.clamp(value, 1, MAX_BLOCKS_PER_PERIOD);
    }

    void sanitize() {
        if (cubes == null) {
            cubes = new ArrayList<>();
        }
        cubes.removeIf(Objects::isNull);
        mode = Objects.requireNonNullElse(mode, NukerMode.MULTI_CUBE);
        order = Objects.requireNonNullElse(order, OrderMode.NORMAL);
        listMode = Objects.requireNonNullElse(listMode, ListMode.BLACKLIST);
        action = Objects.requireNonNullElse(action, BreakAction.START_DESTROY_BLOCK);
        direction = Objects.requireNonNullElse(direction, BreakDirection.AUTO);
        noSwing = Objects.requireNonNullElse(noSwing, NoSwingMode.CLIENT_SIDE);
        if (whitelist == null) {
            whitelist = new LinkedHashSet<>();
        }
        if (blacklist == null) {
            blacklist = new LinkedHashSet<>();
        }
        setPeriod(period);
        setBlocksPerPeriod(blocksPerPeriod);
        setTimer(timer);
        setBoostIntervalSeconds(boostIntervalSeconds);
        setBoostDurationSeconds(boostDurationSeconds);
        setBoostBlocksPerPeriod(boostBlocksPerPeriod);
        setChancePercent(chancePercent);
        setChanceBlocksPerPeriod(chanceBlocksPerPeriod);
    }
}