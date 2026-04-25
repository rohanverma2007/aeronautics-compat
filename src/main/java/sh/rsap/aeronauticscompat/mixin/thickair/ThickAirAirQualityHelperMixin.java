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

    @Inject(
            method = "getAirQualityAtLocation(Lnet/minecraft/world/entity/LivingEntity;)Lcom/leclowndu93150/thick_air/api/AirQualityLevel;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void aeronauticscompat$searchContraptionPlotChunks(
            LivingEntity entity,
            CallbackInfoReturnable<AirQualityLevel> cir) {

        if (entity.level().isClientSide) return;

        // Only intervene when the entity is actually tied to a contraption.
        // Off-contraption players see vanilla Thick Air behavior unchanged.
        List<ChunkPos> plotChunks = SableBridge.getTrackingPlotChunks(entity);
        if (plotChunks.isEmpty()) return;

        Level level = entity.level();
        Vec3 eyePos = entity.getEyePosition();

        // Compute the world-space result first by recursing into the
        // (Level, Vec3) overload. This handles "is the player's eye block
        // itself a fluid / bubble column" plus the world-space chunk scan.
        AirQualityLevel worldResult = AirQualityHelper.getAirQualityAtLocation(level, eyePos);

        // GREEN is the best possible — short-circuit, no need to scan plot chunks.
        if (worldResult == AirQualityLevel.GREEN) return;

        AirQualityLevel best = worldResult;

        for (ChunkPos cp : plotChunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk == null) continue;

            AirBubblePositions caps = chunk.getData(ModRegistry.AIR_BUBBLE_POSITIONS);
            Map<BlockPos, AirQualityLevel> bubbles = caps.getAirBubblePositionsView();
            if (bubbles.isEmpty()) continue;

            for (Map.Entry<BlockPos, AirQualityLevel> entry : bubbles.entrySet()) {
                BlockPos pos = entry.getKey();
                AirQualityLevel quality = entry.getValue();
                if (quality == null) continue;

                // Skip if not better than what we already have.
                if (best != null && !quality.isBetterThan(best)) continue;

                double radius = quality.getAirProviderRadius();
                double radiusSq = radius * radius;

                // distanceSquaredWithSubLevels projects both endpoints out of
                // their respective sub-levels before measuring — gives the
                // correct visual world-space distance even though `pos` is
                // in plot-space coords (~20M out) and `eyePos` is in
                // world-space.
                Vec3 bubbleVec = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                double distSq = SableBridge.distanceSquaredWithSubLevels(level, eyePos, bubbleVec);

                if (Double.isNaN(distSq)) continue; // bridge unavailable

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
        // else fall through — original method will run, return worldResult-equivalent.
        // (Note: HEAD inject without setReturnValue means the original body executes.)
    }
}
