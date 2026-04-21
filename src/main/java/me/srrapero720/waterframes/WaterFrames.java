package me.srrapero720.waterframes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;

/**
 * COMPILE-TIME STUB of
 * {@code me.srrapero720.waterframes.WaterFrames}.
 *
 * <p>Only the method signature that AeronauticsCompat's mixin targets is
 * declared. The real WaterFrames class at runtime provides the full
 * implementation. This stub is built into a separate source set whose
 * output is excluded from the AeronauticsCompat jar (see {@code build.gradle}).
 *
 * <p>Keep the {@code getDistance} signature in sync with upstream. The
 * mixin targets the three-argument {@code (Level, BlockPos, Position)}
 * overload by its full JVM descriptor.
 */
public class WaterFrames {

    public static double getDistance(Level level, BlockPos pos, Position position) {
        return 0.0d;
    }
}
