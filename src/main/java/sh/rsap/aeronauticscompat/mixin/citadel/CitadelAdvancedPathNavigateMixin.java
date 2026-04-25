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

@Pseudo
@Mixin(value = AdvancedPathNavigate.class, remap = false)
public abstract class CitadelAdvancedPathNavigateMixin {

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
