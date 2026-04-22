package sh.rsap.aeronauticscompat.mixin.citadel;

import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.AbstractAdvancedPathNavigate;
import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.AdvancedPathNavigate;
import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.PathResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SableBridge;

/**
 * Citadel-from-contraption OOM guard.
 *
 * <p>When Sable is installed,
 * {@code dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter} causes
 * {@code Level#getEntities(AABB, ...)} to also scan entities living in Sable
 * sub-levels. Those entities' raw coordinates are in sub-level space — often
 * tens of millions of blocks away from the querying mob's own world position.
 *
 * <p>When a Citadel-powered mob (anything from Alex's Mobs, Alex's Caves,
 * Cataclysm, etc.) sees such an entity and targets it — or picks a random
 * stroll pos near it — its goal code calls
 * {@link AdvancedPathNavigate#moveToXYZ} with sub-level coordinates. Citadel's
 * {@code AbstractPathJob} then sizes a {@code ChunkCache}'s
 * {@code LevelChunk[][]} array by the start-to-end bounding box. With end
 * coords in the tens of millions, the array allocation exhausts the JVM heap
 * and crashes the server.
 *
 * <p><b>The membership-aware check.</b> A naive distance-only reject breaks
 * legitimate AI on contraptions: two mobs both standing on the same Sable
 * ship are both at huge world coordinates by design, so the distance between
 * them looks identical to a sub-level entity bleeding through into a
 * world-space mob's awareness range. We disambiguate by asking Sable whether
 * the path-issuing mob itself is currently inside a sub-level
 * ({@link SableBridge#isInSubLevel}):
 *
 * <ul>
 *   <li><b>Mob in a sub-level</b> → it's standing on a contraption. Allow
 *       any target — the destination is most likely something else on the
 *       same ship, and rejecting would freeze the mob in place.</li>
 *   <li><b>Mob in world space</b> → fall back to the distance check. Any
 *       path target more than {@link #AERONAUTICSCOMPAT$MAX_REASONABLE_DISTANCE_SQ}
 *       blocks² away is the bleed-through pattern; reject and let the goal
 *       pick something else next tick.</li>
 * </ul>
 */
@Pseudo
@Mixin(value = AdvancedPathNavigate.class, remap = false)
public abstract class CitadelAdvancedPathNavigateMixin {

    /**
     * Max square-distance (blocks²) between a (world-space) mob and a
     * prospective path target before AeronauticsCompat rejects the call.
     * 1024 blocks is well beyond any reasonable FOLLOW_RANGE; legitimate
     * world-space pathing is unaffected. Mobs on contraptions skip this
     * check entirely.
     */
    @Unique
    private static final double AERONAUTICSCOMPAT$MAX_REASONABLE_DISTANCE_SQ = 1024.0 * 1024.0;

    @Inject(
        method = "moveToXYZ(DDDD)Lcom/github/alexthe666/citadel/server/entity/pathfinding/raycoms/PathResult;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void aeronauticscompat$rejectSubLevelTargets(
        final double x,
        final double y,
        final double z,
        final double speedFactor,
        final CallbackInfoReturnable<PathResult> cir
    ) {
        // AdvancedPathNavigate extends AbstractAdvancedPathNavigate at runtime,
        // so the cast is safe. We don't have a static type relationship here
        // (the mixin class doesn't extend the target), hence the (Object) bounce.
        final AbstractAdvancedPathNavigate self = (AbstractAdvancedPathNavigate) (Object) this;
        final Mob m = self.getOurEntity();
        if (m == null) {
            return;
        }

        // If the mob is on a contraption, give the AI total freedom — the
        // destination is almost certainly on the same ship and will look
        // far away in world space by design.
        if (SableBridge.isInSubLevel(m)) {
            return;
        }

        final Vec3 pos = m.position();
        final double dx = x - pos.x;
        final double dy = y - pos.y;
        final double dz = z - pos.z;
        final double distSq = dx * dx + dy * dy + dz * dz;

        if (Double.isNaN(distSq) || Double.isInfinite(distSq)
            || distSq > AERONAUTICSCOMPAT$MAX_REASONABLE_DISTANCE_SQ) {
            // Target is almost certainly a sub-level entity bleeding through
            // Sable's SubLevelInclusiveLevelEntityGetter, or a random stroll
            // pos drawn from such an entity's vicinity. Refuse the path —
            // next tick the goal will pick something else.
            cir.setReturnValue(null);
        }
    }
}
