package dev.ryanhcode.sable.api;

import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class SubLevelAssemblyHelper {
    private SubLevelAssemblyHelper() {}

    public static void moveBlocks() {}

    public static void moveOtherStuff(ServerLevel level, AssemblyTransform transform,
                                      Iterable<BlockPos> blocks, BoundingBox3ic bounds) {}

    public static class AssemblyTransform {
        public Vec3 apply(Vec3 pos) {
            return pos;
        }
    }
}
