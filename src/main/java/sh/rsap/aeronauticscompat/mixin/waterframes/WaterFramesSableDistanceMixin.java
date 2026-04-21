package sh.rsap.aeronauticscompat.mixin.waterframes;

import me.srrapero720.waterframes.WaterFrames;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SableBridge;

/**
 * Makes WaterFrames' TVs audible when they ride a Sable / Create: Aeronautics
 * contraption.
 *
 * <p><b>Bug.</b> WaterFrames attenuates audio by the distance between the
 * TV's block position and the player. On a Sable contraption the block lives
 * in a sub-level at coordinates around 20 million blocks from the player's
 * world-space position — so the computed distance is astronomical and the
 * TV is silent no matter how close you stand.
 *
 * <p><b>Fix.</b> WaterFrames already has an exact analog for Valkyrien Skies
 * ({@code VSCompat.getSquaredDistance}). This mixin adds the Sable equivalent
 * at HEAD: if Sable is loaded, short-circuit to its
 * {@code distanceSquaredWithSubLevels}, which projects both endpoints out
 * of any enclosing sub-level before measuring.
 *
 * <p>Gated on both WaterFrames and Sable being loaded — see
 * {@code AeronauticsCompatMixinPlugin}.
 */
@Mixin(WaterFrames.class)
public abstract class WaterFramesSableDistanceMixin {

    @Inject(
            method = "getDistance(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Position;)D",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void aeronauticscompat$sableDistance(
            Level level, BlockPos pos, Position position,
            CallbackInfoReturnable<Double> cir
    ) {
        if (!SableBridge.isAvailable()) return;

        double dSq = SableBridge.distanceSquaredWithSubLevels(
                level,
                Vec3.atCenterOf(pos),
                position
        );
        if (Double.isNaN(dSq)) return;
        cir.setReturnValue(Math.sqrt(dSq));
    }
}
