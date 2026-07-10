package sh.rsap.aeronauticscompat.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Replacement for eye-to-block raytraces whose ray length is derived from the
 * raw distance between the player and the target block. For a block on a Sable
 * sub-level that distance is measured against the far-away plot coordinates,
 * producing a multi-million-block ray that {@code Level.clip} walks block by
 * block, synchronously loading chunks until the server watchdog kills the
 * process.
 */
public final class SubLevelRayTrace {

    /**
     * Any genuine interaction happens within interaction range; a target
     * further away than this can only be a sub-level plot position.
     */
    private static final double NEAR_DISTANCE_SQ = 64 * 64;

    /** Upper bound on the replacement ray, well above any interaction range. */
    private static final double MAX_RAY_LENGTH = 64;

    private SubLevelRayTrace() {}

    /**
     * Returns a clip result whose ray length is computed through Sable's
     * sub-level aware distance, or null when the target block is nearby and
     * the caller's own raytrace is safe to run unchanged.
     *
     * <p>Sable's {@code BlockGetter.clip} overwrite projects the short ray
     * into any sub-level it crosses and returns the hit in plot coordinates,
     * so callers comparing the hit pos against the plot-space block pos keep
     * working.
     */
    public static BlockHitResult rayTraceEyesBounded(Level level, Player player, BlockPos pos) {
        Vec3 eyes = player.getEyePosition(1F);
        Vec3 center = Vec3.atCenterOf(pos);
        if (eyes.distanceToSqr(center) <= NEAR_DISTANCE_SQ) {
            return null;
        }

        double apparentSq = SableBridge.distanceSquaredWithSubLevels(level, eyes, center);
        double length = Double.isNaN(apparentSq)
                ? MAX_RAY_LENGTH
                : Math.min(Math.sqrt(apparentSq), MAX_RAY_LENGTH);

        Vec3 end = eyes.add(player.getViewVector(1F).scale(length + 1));
        return level.clip(new ClipContext(eyes, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }
}
