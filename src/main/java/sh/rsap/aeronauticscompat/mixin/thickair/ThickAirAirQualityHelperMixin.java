package sh.rsap.aeronauticscompat.mixin.thickair;

import com.leclowndu93150.thick_air.ModRegistry;
import com.leclowndu93150.thick_air.api.AirQualityHelper;
import com.leclowndu93150.thick_air.api.AirQualityLevel;
import com.leclowndu93150.thick_air.capability.AirBubblePositions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SableBridge;

import java.util.List;
import java.util.Map;

@Pseudo
@Mixin(value = AirQualityHelper.class, remap = false)
public abstract class ThickAirAirQualityHelperMixin {
    private static final double SUB_LEVEL_SEARCH_RADIUS = 64.0;

    @Inject(
            method = "getAirQualityAtLocation(Lnet/minecraft/world/entity/LivingEntity;)Lcom/leclowndu93150/thick_air/api/AirQualityLevel;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void aeronauticscompat$searchNearbyPlotChunks(
            LivingEntity entity,
            CallbackInfoReturnable<AirQualityLevel> cir) {

        if (entity.level().isClientSide) return;

        Level level = entity.level();
        Vec3 eyePos = entity.getEyePosition();

        // Find every sub-level near the player (not just the one they're on).
        // Empty when no contraptions are within range — common case, fast path.
        List<ChunkPos> nearbyPlotChunks =
                SableBridge.getNearbyPlotChunks(level, eyePos, SUB_LEVEL_SEARCH_RADIUS);

        if (nearbyPlotChunks.isEmpty()) return; // no contraptions nearby; vanilla path is correct

        // Compute the world-space (vanilla Thick Air) result first so we can
        // merge with sub-level results.
        AirQualityLevel worldResult = AirQualityHelper.getAirQualityAtLocation(level, eyePos);
        if (worldResult == AirQualityLevel.GREEN) return; // can't be improved upon

        AirQualityLevel best = worldResult;

        for (ChunkPos cp : nearbyPlotChunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk == null) continue;

            AirBubblePositions caps = chunk.getData(ModRegistry.AIR_BUBBLE_POSITIONS);
            Map<BlockPos, AirQualityLevel> bubbles = caps.getAirBubblePositionsView();
            if (bubbles.isEmpty()) continue;

            for (Map.Entry<BlockPos, AirQualityLevel> entry : bubbles.entrySet()) {
                BlockPos pos = entry.getKey();
                AirQualityLevel quality = entry.getValue();
                if (quality == null) continue;
                if (best != null && !quality.isBetterThan(best)) continue;

                double radius = quality.getAirProviderRadius();
                double radiusSq = radius * radius;

                Vec3 bubbleVec = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                double distSq = SableBridge.distanceSquaredWithSubLevels(level, eyePos, bubbleVec);
                if (Double.isNaN(distSq)) continue;

                if (distSq < radiusSq) {
                    best = quality;
                    if (best == AirQualityLevel.GREEN) {
                        cir.setReturnValue(AirQualityLevel.GREEN);
                        return;
                    }
                }
            }
        }

        if (best != null && best != worldResult) {
            cir.setReturnValue(best);
        }
        // Otherwise fall through and let original method run — it will return
        // worldResult-equivalent (we computed it above just to compare).
    }
}
