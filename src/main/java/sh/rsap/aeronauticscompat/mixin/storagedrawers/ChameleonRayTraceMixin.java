package sh.rsap.aeronauticscompat.mixin.storagedrawers;

import com.texelsaurus.minecraft.chameleon.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SubLevelRayTrace;

/**
 * The Chameleon library bundles an identical copy of Storage Drawers'
 * WorldUtils.rayTraceEyes; the creative-mode left-click handler on NeoForge
 * goes through this copy. Same unbounded-ray hang as
 * {@link StorageDrawersRayTraceMixin}.
 */
@Pseudo
@Mixin(value = WorldUtils.class, remap = false)
public abstract class ChameleonRayTraceMixin {

    @Inject(method = "rayTraceEyes", at = @At("HEAD"), cancellable = true, remap = false)
    private static void aeronauticscompat$boundedRayTrace(
            Level level, Player player, BlockPos blockPos,
            CallbackInfoReturnable<BlockHitResult> cir
    ) {
        BlockHitResult hit = SubLevelRayTrace.rayTraceEyesBounded(level, player, blockPos);
        if (hit != null) {
            cir.setReturnValue(hit);
        }
    }
}
