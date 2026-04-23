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

/**
 * Citadel-from-contraption OOM guard.
 *
 * <p>When Sable is installed,
 * {@code dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter} causes
 * {@code Level#getEntities(AABB, ...)} to also scan entities living in Sable
 * sub-levels. Those entities' raw positions live in <i>sub-level-local</i>
 * coordinates — often tens of millions of blocks from any world-space mob
 * that sees them.
 *
 * <p>When a Citadel-powered mob (Alex's Mobs, Alex's Caves, Cataclysm, etc.)
 * calls {@link AdvancedPathNavigate#moveToXYZ} with one of these targets,
 * Citadel's {@code AbstractPathJob} allocates a {@code ChunkCache} sized by
 * the bounding box between the mob's <b>world-space</b> start position and
 * the <b>sub-level-space</b> end position:
 *
 * <pre>
 *   final int minX = Math.min(start.getX(), end.getX()) - range/2;
 *   final int maxX = Math.max(start.getX(), end.getX()) + range/2;
 *   // ... same for Z, then a LevelChunk[dx/16 + 1][dz/16 + 1] is allocated.
 * </pre>
 *
 * With one coordinate near origin and the other in the tens of millions, the
 * chunk array is sized in the trillions of entries and the JVM OOMs. This
 * happens on servers too — the path job runs on the server thread.
 *
 * <p><b>The span-based guard.</b> We measure the <i>span</i> between the
 * mob's current position (what {@code AbstractPathJob.prepareStart} will use
 * as {@code start}) and the requested target {@code (x, y, z)} (the
 * {@code end}). If the horizontal span exceeds
 * {@link #AERONAUTICSCOMPAT$MAX_REASONABLE_SPAN} blocks, the resulting
 * {@code ChunkCache} would be too large to allocate safely — this is
 * definitionally the bleed-through pattern, regardless of whether the mob
 * is on a contraption or in world space. We reject the path and return
 * {@code null}; next tick the goal will pick a saner target.
 *
 * <p>Crucially this guard is <i>symmetric</i>: it doesn't matter whether
 * start is tiny and end is huge, or vice-versa — we only care about the
 * span. That means legitimate mob-to-mob paths entirely within a single
 * sub-level (both endpoints at, say, 20000001 and 20000005) are allowed
 * through, because the span is small. And legitimate world-space paths
 * (start and end both near world origin) are also allowed. Only the
 * pathological cross-domain case is rejected.
 */
@Pseudo
@Mixin(value = AdvancedPathNavigate.class, remap = false)
public abstract class CitadelAdvancedPathNavigateMixin {

    /**
     * Maximum horizontal span (blocks, per axis) between a mob's current
     * position and a prospective path target before the call is rejected.
     * Chosen so that {@code (span / 16 + 1)²} stays comfortably below
     * anything that could exhaust a typical server heap — 4096 blocks yields
     * a ~256×256 chunk array (65k entries), still plenty of headroom for
     * any real pathing job while catching anything in the millions.
     */
    @Unique
    private static final double AERONAUTICSCOMPAT$MAX_REASONABLE_SPAN = 4096.0;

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

        final Vec3 pos = m.position();
        final double dx = Math.abs(x - pos.x);
        final double dz = Math.abs(z - pos.z);

        if (Double.isNaN(dx) || Double.isNaN(dz)
            || Double.isInfinite(dx) || Double.isInfinite(dz)
            || dx > AERONAUTICSCOMPAT$MAX_REASONABLE_SPAN
            || dz > AERONAUTICSCOMPAT$MAX_REASONABLE_SPAN) {
            // ChunkCache allocation would explode. This is the bleed-through
            // pattern — reject the path; next tick the goal will pick something
            // more sensible. Silent; this fires frequently.
            cir.setReturnValue(null);
        }
    }
}
