package sh.rsap.aeronauticscompat.mixin.camera;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.Set;

/**
 * Sable's moveOtherStuff only carries HangingEntity subclasses into the
 * sub-level during assembly. Camera Mod's image frame extends Entity
 * directly, so frames placed on an unassembled structure get left behind
 * (and then self-destruct once their wall is gone). This appends the same
 * treatment for frames attached to assembled blocks. Frames are matched by
 * entity-type id so no Camera Mod classes are referenced.
 */
@Pseudo
@Mixin(value = SubLevelAssemblyHelper.class, remap = false)
public abstract class CameraFrameAssemblyMixin {

    @Unique
    private static final ResourceLocation AERONAUTICSCOMPAT$IMAGE_FRAME =
            ResourceLocation.fromNamespaceAndPath("camera", "image_frame");

    @Inject(method = "moveOtherStuff", at = @At("TAIL"), remap = false)
    private static void aeronauticscompat$moveImageFrames(
            ServerLevel level, SubLevelAssemblyHelper.AssemblyTransform transform,
            Iterable<BlockPos> blocks, BoundingBox3ic bounds,
            CallbackInfo ci
    ) {
        Set<BlockPos> assembled = new HashSet<>();
        for (BlockPos pos : blocks) {
            assembled.add(pos.immutable());
        }
        if (assembled.isEmpty()) return;

        for (Entity entity : level.getEntitiesOfClass(Entity.class, bounds.toAABB().inflate(2.0))) {
            if (!AERONAUTICSCOMPAT$IMAGE_FRAME.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))) {
                continue;
            }
            // The frame's box sits flush against its supporting wall; a small
            // inflation reaches the wall blocks, mirroring what Sable checks
            // via HangingEntity.calculateSupportBox for paintings.
            AABB support = entity.getBoundingBox().inflate(2.0 / 16.0);
            boolean attached = BlockPos.betweenClosedStream(support).anyMatch(assembled::contains);
            if (attached) {
                entity.setPos(transform.apply(entity.position()));
            }
        }
    }
}
