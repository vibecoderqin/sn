package com.supernuker.client.nuker;

import com.supernuker.client.config.BreakAction;
import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.config.ListMode;
import com.supernuker.client.config.NoSwingMode;
import com.supernuker.client.config.NukeCube;
import com.supernuker.client.config.NukerConfig;
import com.supernuker.client.config.OrderMode;
import com.supernuker.client.screen.NukerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class NukerEngine {
    private static final double RANGE_BUFFER = 1.0;
    private static final int SCAN_BUDGET = 65536;
    private static final int BATCH_SIZE = 4096;
    private static final int REPORT_TIMEOUT = 100;

    private final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    private final CubeCursor cursor = new CubeCursor();
    private final Map<BlockPos, PendingReport> pendingReports = new LinkedHashMap<>();
    private BlockPos progressTarget;
    private BlockState progressState;
    private BlockPos farTarget;
    private BlockState farState;
    private float farProgress;
    private int cooldown;
    private int timerRemainder;
    private long boostElapsedNanos;
    private long boostLastNanos;
    private boolean boostClockRunning;
    private boolean boostActive;
    private boolean enabled;

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isMiningProgressively() {
        return enabled && progressTarget != null;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean value) {
        if (enabled == value) {
            return;
        }
        reset();
        enabled = value;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && ConfigManager.get().chatFeedback) {
            player.sendSystemMessage(Component.translatable(value ? "supernuker.chat.enabled" : "supernuker.chat.disabled"));
        }
    }

    public void disableSilently() {
        enabled = false;
        queue.clear();
        cursor.reset();
        pendingReports.clear();
        progressTarget = null;
        progressState = null;
        farTarget = null;
        farState = null;
        farProgress = 0;
        cooldown = 0;
        timerRemainder = 0;
        boostElapsedNanos = 0;
        boostClockRunning = false;
        boostActive = false;
    }

    public void reset() {
        Minecraft client = Minecraft.getInstance();
        if (enabled && client.gameMode != null && client.player != null && client.level != null) {
            client.gameMode.stopDestroyBlock();
        }
        boolean wasEnabled = enabled;
        disableSilently();
        enabled = wasEnabled;
    }

    public void tick(Minecraft client) {
        if (!enabled || client.player == null || client.level == null || client.gameMode == null || client.isPaused()) {
            boostClockRunning = false;
            return;
        }
        if (client.gui.screen() instanceof NukerScreen) {
            boostClockRunning = false;
            return;
        }
        NukerConfig config = ConfigManager.get();
        updateBoost(config);
        checkReports(client, config);
        timerRemainder += (int) Math.round(config.timer * 10);
        int miningTicks = timerRemainder / 10;
        timerRemainder %= 10;
        for (int i = 0; i < miningTicks; i++) {
            miningTick(client, config);
        }
    }

    private void updateBoost(NukerConfig config) {
        if (!config.boostEnabled) {
            boostElapsedNanos = 0;
            boostClockRunning = false;
            boostActive = false;
            return;
        }
        long now = System.nanoTime();
        if (boostClockRunning) {
            boostElapsedNanos += Math.max(0L, now - boostLastNanos);
        }
        boostLastNanos = now;
        boostClockRunning = true;
        long interval = config.boostIntervalSeconds * 1_000_000_000L;
        long duration = config.boostDurationSeconds * 1_000_000_000L;
        boostActive = boostElapsedNanos >= interval
                && (duration >= interval || (boostElapsedNanos - interval) % interval < duration);
    }

    private void miningTick(Minecraft client, NukerConfig config) {
        if (progressTarget != null) {
            continueProgress(client, config);
            return;
        }
        if (farTarget != null) {
            continueFarProgress(client, config);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        cooldown = config.period - 1;
        Set<BlockPos> used = new HashSet<>();
        int blocksPerPeriod = boostActive ? Math.max(config.blocksPerPeriod, config.boostBlocksPerPeriod) : config.blocksPerPeriod;
        if (ThreadLocalRandom.current().nextInt(100) < config.chancePercent) {
            blocksPerPeriod = config.chanceBlocksPerPeriod;
        }
        for (int i = 0; i < blocksPerPeriod; i++) {
            BlockPos pos = nextTarget(client, config);
            if (pos == null || !used.add(pos)) {
                break;
            }
            attempt(client, config, pos);
            if (progressTarget != null || farTarget != null) {
                break;
            }
        }
    }

    private void continueProgress(Minecraft client, NukerConfig config) {
        BlockPos pos = progressTarget;
        if (config.action != BreakAction.CONTINUE_DESTROY_BLOCK || !isTarget(client, config, pos)
                || !isReachable(client, pos)) {
            client.gameMode.stopDestroyBlock();
            progressTarget = null;
            return;
        }
        boolean accepted = client.gameMode.continueDestroyBlock(pos, directionFor(client.player, config, pos));
        if (accepted) {
            swing(client, config);
        }
        if (client.level.getBlockState(pos).getBlock() != progressState.getBlock()) {
            report(client, config, progressState, pos);
            progressTarget = null;
        } else if (!accepted) {
            progressTarget = null;
        }
    }

    private void attempt(Minecraft client, NukerConfig config, BlockPos pos) {
        BlockState before = client.level.getBlockState(pos);
        Direction direction = directionFor(client.player, config, pos);
        if (!isReachable(client, pos)) {
            attemptFar(client, config, pos, before, direction);
            return;
        }
        boolean accepted = switch (config.action) {
            case START_DESTROY_BLOCK -> client.gameMode.startDestroyBlock(pos, direction);
            case CONTINUE_DESTROY_BLOCK -> client.gameMode.continueDestroyBlock(pos, direction);
            case START_STOP_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, direction)
                    && send(client, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, direction);
            case STOP_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, direction);
            case ABORT_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, pos, direction);
        };
        if (!accepted) {
            return;
        }
        swing(client, config);
        if (client.level.getBlockState(pos).getBlock() != before.getBlock()) {
            report(client, config, before, pos);
        } else if (config.action == BreakAction.CONTINUE_DESTROY_BLOCK && !before.isAir()) {
            progressTarget = pos;
            progressState = before;
        }
    }

    private boolean isReachable(Minecraft client, BlockPos pos) {
        return client.player.isWithinBlockInteractionRange(pos, RANGE_BUFFER);
    }

    private void attemptFar(Minecraft client, NukerConfig config, BlockPos pos, BlockState state, Direction direction) {
        IntegratedServer server = client.getSingleplayerServer();
        if (server == null) {
            sendFar(client, config, pos, state, direction);
            return;
        }
        if (state.isAir() || config.action == BreakAction.STOP_DESTROY_BLOCK
                || config.action == BreakAction.ABORT_DESTROY_BLOCK) {
            return;
        }
        float step = state.getDestroyProgress(client.player, client.level, pos);
        if (client.player.getAbilities().instabuild || step >= 1.0F) {
            destroyThroughServer(client, config, server, pos, state);
            swing(client, config);
        } else if (config.action != BreakAction.START_DESTROY_BLOCK && step > 0) {
            farTarget = pos;
            farState = state;
            farProgress = 0;
        }
    }

    private void continueFarProgress(Minecraft client, NukerConfig config) {
        BlockPos pos = farTarget;
        IntegratedServer server = client.getSingleplayerServer();
        boolean timedAction = config.action == BreakAction.CONTINUE_DESTROY_BLOCK
                || config.action == BreakAction.START_STOP_DESTROY_BLOCK;
        if (server == null || !timedAction || !isTarget(client, config, pos)
                || client.level.getBlockState(pos).getBlock() != farState.getBlock()) {
            farTarget = null;
            return;
        }
        float step = farState.getDestroyProgress(client.player, client.level, pos);
        farProgress += step;
        swing(client, config);
        if (step <= 0) {
            farTarget = null;
        } else if (farProgress >= 1.0F) {
            destroyThroughServer(client, config, server, pos, farState);
            farTarget = null;
        }
    }

    private void destroyThroughServer(Minecraft client, NukerConfig config, IntegratedServer server, BlockPos pos, BlockState state) {
        IntegratedBreaker.destroy(client, server, pos, state, () -> {
            if (client.player != null) {
                report(client, config, state, pos);
            }
        });
    }

    private void sendFar(Minecraft client, NukerConfig config, BlockPos pos, BlockState state, Direction direction) {
        boolean sent = switch (config.action) {
            case START_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, direction);
            case CONTINUE_DESTROY_BLOCK, START_STOP_DESTROY_BLOCK ->
                    send(client, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, direction)
                            && send(client, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, direction);
            case STOP_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, direction);
            case ABORT_DESTROY_BLOCK -> send(client, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, pos, direction);
        };
        if (sent) {
            swing(client, config);
            if (!state.isAir()) {
                pendingReports.put(pos, new PendingReport(state, REPORT_TIMEOUT));
            }
        }
    }

    private void checkReports(Minecraft client, NukerConfig config) {
        pendingReports.entrySet().removeIf(entry -> {
            BlockPos pos = entry.getKey();
            PendingReport pending = entry.getValue();
            if (!client.level.hasChunkAt(pos)) {
                return true;
            }
            if (client.level.getBlockState(pos).getBlock() != pending.state.getBlock()) {
                report(client, config, pending.state, pos);
                return true;
            }
            return --pending.ticksLeft <= 0;
        });
    }

    private void swing(Minecraft client, NukerConfig config) {
        if (!config.noSwingEnabled) {
            client.player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        ClientPacketListener connection = client.getConnection();
        if (config.noSwing == NoSwingMode.CLIENT_SIDE && connection != null) {
            connection.send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
        }
    }

    private boolean send(Minecraft client, ServerboundPlayerActionPacket.Action action, BlockPos pos, Direction direction) {
        ClientPacketListener connection = client.getConnection();
        if (connection == null) {
            return false;
        }
        connection.send(new ServerboundPlayerActionPacket(action, pos, direction));
        return true;
    }

    private void report(Minecraft client, NukerConfig config, BlockState state, BlockPos pos) {
        if (config.brokenBlocksMessage && !state.isAir()) {
            client.player.sendSystemMessage(Component.translatable("supernuker.chat.broken",
                    state.getBlock().getName(), pos.getX(), pos.getY(), pos.getZ()));
        }
    }

    private Direction directionFor(LocalPlayer player, NukerConfig config, BlockPos pos) {
        Direction fixed = config.direction.direction();
        if (fixed != null) {
            return fixed;
        }
        return Direction.getApproximateNearest(player.getEyePosition().subtract(Vec3.atCenterOf(pos)));
    }

    private BlockPos nextTarget(Minecraft client, NukerConfig config) {
        if (queue.isEmpty()) {
            refill(client, config);
        }
        BlockPos pos;
        while ((pos = queue.poll()) != null) {
            if (isTarget(client, config, pos)) {
                return pos;
            }
        }
        return null;
    }

    private void refill(Minecraft client, NukerConfig config) {
        Set<BlockPos> candidates = new LinkedHashSet<>();
        for (int i = 0; i < SCAN_BUDGET && candidates.size() < BATCH_SIZE; i++) {
            BlockPos pos = cursor.next(client, config.cubes);
            if (pos == null) {
                break;
            }
            if (isTarget(client, config, pos)) {
                candidates.add(pos);
            }
        }
        List<BlockPos> ordered = new ArrayList<>(candidates);
        if (config.order == OrderMode.RANDOMISED) {
            Collections.shuffle(ordered);
        }
        queue.addAll(ordered);
    }

    private boolean isInsideCubes(NukerConfig config, BlockPos pos) {
        for (NukeCube cube : config.cubes) {
            if (cube.isComplete()
                    && isBetween(pos.getX(), cube.first.x(), cube.second.x())
                    && isBetween(pos.getY(), cube.first.y(), cube.second.y())
                    && isBetween(pos.getZ(), cube.first.z(), cube.second.z())) {
                return true;
            }
        }
        return false;
    }

    private boolean isBetween(int value, int first, int second) {
        return value >= Math.min(first, second) && value <= Math.max(first, second);
    }

    private boolean isTarget(Minecraft client, NukerConfig config, BlockPos pos) {
        if (client.level.isOutsideBuildHeight(pos) || !client.level.hasChunkAt(pos)
                || !isInsideCubes(config, pos)) {
            return false;
        }
        BlockState state = client.level.getBlockState(pos);
        if (state.isAir()) {
            if (!config.includeAir) {
                return false;
            }
        } else if (state.getBlock() instanceof LiquidBlock
                || !client.player.getAbilities().instabuild && state.getDestroySpeed(client.level, pos) < 0) {
            return false;
        }
        String id = state.isAir() ? "minecraft:air" : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return config.activeList().contains(id) == (config.listMode == ListMode.WHITELIST);
    }

    private static class PendingReport {
        private final BlockState state;
        private int ticksLeft;

        private PendingReport(BlockState state, int ticksLeft) {
            this.state = state;
            this.ticksLeft = ticksLeft;
        }
    }
}