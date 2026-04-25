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
