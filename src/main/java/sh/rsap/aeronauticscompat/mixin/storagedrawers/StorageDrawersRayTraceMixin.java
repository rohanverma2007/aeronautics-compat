package sh.rsap.aeronauticscompat.mixin.storagedrawers;

import com.jaquadro.minecraft.storagedrawers.util.WorldUtils;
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
 * Storage Drawers resolves left-clicks (item extraction) by raytracing from
 * the player's eyes toward the block, with the ray length taken from the raw
 * player-to-block distance. On a sub-level the block pos is in plot space, so
 * the ray becomes millions of blocks long and hangs the server. See
 * {@link SubLevelRayTrace}.
 */
@Pseudo
@Mixin(value = WorldUtils.class, remap = false)
public abstract class StorageDrawersRayTraceMixin {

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
