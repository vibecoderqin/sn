package com.supernuker.client.nuker;

import com.supernuker.client.config.NukeCube;
import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.config.OrderMode;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

class CubeCursor {
    private static final int CHUNK_MARGIN = 3;

    private int cubeIndex;
    private boolean insideCube;
    private int minX;
    private int maxX;
    private int minY;
    private int maxY;
    private int minZ;
    private int maxZ;
    private int x;
    private int y;
    private int z;
    private final List<RandomRegion> randomRegions = new ArrayList<>();
    private boolean randomReady;
    private int originChunkX;
    private int originChunkZ;
    private long randomTotal;
    private long randomIndex;
    private long randomMask;
    private long randomSeed;
    private long randomXor;
    private int randomShift;

    void reset() {
        cubeIndex = 0;
        insideCube = false;
        randomRegions.clear();
        randomReady = false;
        randomTotal = 0;
        randomIndex = 0;
    }

    BlockPos next(Minecraft client, List<NukeCube> cubes) {
        if (ConfigManager.get().order == OrderMode.RANDOMISED) {
            return nextRandom(client, cubes);
        }
        while (!insideCube) {
            if (cubeIndex >= cubes.size()) {
                reset();
                return null;
            }
            insideCube = enter(client, cubes.get(cubeIndex));
            if (!insideCube) {
                cubeIndex++;
            }
        }
        BlockPos pos = new BlockPos(x, y, z);
        advance();
        return pos;
    }

    private BlockPos nextRandom(Minecraft client, List<NukeCube> cubes) {
        BlockPos origin = client.player.blockPosition();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        if (randomReady && (chunkX != originChunkX || chunkZ != originChunkZ)) {
            reset();
        }
        if (!randomReady) {
            prepareRandom(client, cubes, origin, chunkX, chunkZ);
        }
        if (randomIndex >= randomTotal) {
            reset();
            return null;
        }
        long index = randomIndex++;
        do {
            index = permute(index);
        } while (index >= randomTotal);
        int low = 0;
        int high = randomRegions.size() - 1;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (index < randomRegions.get(middle).end()) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        RandomRegion region = randomRegions.get(low);
        long local = index - region.start();
        int blockX = region.minX() + (int) (local % region.width());
        local /= region.width();
        int blockZ = region.minZ() + (int) (local % region.depth());
        int blockY = region.minY() + (int) (local / region.depth());
        return new BlockPos(blockX, blockY, blockZ);
    }

    private void prepareRandom(Minecraft client, List<NukeCube> cubes, BlockPos origin, int chunkX, int chunkZ) {
        originChunkX = chunkX;
        originChunkZ = chunkZ;
        int range = (client.options.getEffectiveRenderDistance() + CHUNK_MARGIN) * 16;
        for (NukeCube cube : cubes) {
            if (!cube.isComplete()) {
                continue;
            }
            int firstX = Math.max(Math.min(cube.first.x(), cube.second.x()), origin.getX() - range);
            int lastX = Math.min(Math.max(cube.first.x(), cube.second.x()), origin.getX() + range);
            int firstY = Math.max(Math.min(cube.first.y(), cube.second.y()), client.level.getMinY());
            int lastY = Math.min(Math.max(cube.first.y(), cube.second.y()), client.level.getMaxY());
            int firstZ = Math.max(Math.min(cube.first.z(), cube.second.z()), origin.getZ() - range);
            int lastZ = Math.min(Math.max(cube.first.z(), cube.second.z()), origin.getZ() + range);
            if (firstX > lastX || firstY > lastY || firstZ > lastZ) {
                continue;
            }
            long width = (long) lastX - firstX + 1;
            long height = (long) lastY - firstY + 1;
            long depth = (long) lastZ - firstZ + 1;
            long volume = width * height * depth;
            long end = randomTotal + Math.min(volume, Long.MAX_VALUE - randomTotal);
            if (end > randomTotal) {
                randomRegions.add(new RandomRegion(firstX, firstY, firstZ, width, depth, randomTotal, end));
                randomTotal = end;
            }
        }
        int bits = randomTotal <= 1 ? 0 : 64 - Long.numberOfLeadingZeros(randomTotal - 1);
        randomMask = bits == 0 ? 0 : -1L >>> (64 - bits);
        randomShift = Math.max(1, (bits + 1) / 2);
        randomSeed = ThreadLocalRandom.current().nextLong();
        randomXor = ThreadLocalRandom.current().nextLong();
        randomReady = true;
    }

    private long permute(long value) {
        value = (value + randomSeed) & randomMask;
        value ^= value >>> randomShift;
        value = (value * 0xbf58476d1ce4e5b9L) & randomMask;
        value ^= value >>> randomShift;
        value = (value * 0x94d049bb133111ebL) & randomMask;
        value ^= value >>> randomShift;
        return (value ^ randomXor) & randomMask;
    }

    private boolean enter(Minecraft client, NukeCube cube) {
        if (!cube.isComplete()) {
            return false;
        }
        int range = (client.options.getEffectiveRenderDistance() + CHUNK_MARGIN) * 16;
        BlockPos origin = client.player.blockPosition();
        minX = Math.max(Math.min(cube.first.x(), cube.second.x()), origin.getX() - range);
        maxX = Math.min(Math.max(cube.first.x(), cube.second.x()), origin.getX() + range);
        minY = Math.max(Math.min(cube.first.y(), cube.second.y()), client.level.getMinY());
        maxY = Math.min(Math.max(cube.first.y(), cube.second.y()), client.level.getMaxY());
        minZ = Math.max(Math.min(cube.first.z(), cube.second.z()), origin.getZ() - range);
        maxZ = Math.min(Math.max(cube.first.z(), cube.second.z()), origin.getZ() + range);
        x = minX;
        y = maxY;
        z = minZ;
        return minX <= maxX && minY <= maxY && minZ <= maxZ;
    }

    private void advance() {
        if (++z <= maxZ) {
            return;
        }
        z = minZ;
        if (++x <= maxX) {
            return;
        }
        x = minX;
        if (--y >= minY) {
            return;
        }
        insideCube = false;
        cubeIndex++;
    }

    private record RandomRegion(int minX, int minY, int minZ, long width, long depth, long start, long end) {
    }
}