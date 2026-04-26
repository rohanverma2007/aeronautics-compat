package sh.rsap.aeronauticscompat.mixin.cobblemon;

import com.cobblemon.mod.common.api.storage.pc.link.ProximityPCLink;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SableBridge;

import java.lang.reflect.Field;

@Pseudo
@Mixin(value = ProximityPCLink.class, remap = false)
public abstract class ProximityPCLinkMixin {

    private static volatile Field WORLD_FIELD;
    private static volatile Field POS_FIELD;
    private static volatile Field MAX_DISTANCE_FIELD;

    @Inject(method = "isPermitted", at = @At("HEAD"), cancellable = true, remap = false)
    private void aeronauticscompat$crossSubLevelRangeCheck(
            ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {

        if (!SableBridge.isAvailable()) return;

        try {
            Field worldField = WORLD_FIELD;
            if (worldField == null) {
                worldField = this.getClass().getDeclaredField("world");
                worldField.setAccessible(true);
                WORLD_FIELD = worldField;
            }
            Field posField = POS_FIELD;
            if (posField == null) {
                posField = this.getClass().getDeclaredField("pos");
                posField.setAccessible(true);
                POS_FIELD = posField;
            }
            Field maxDistField = MAX_DISTANCE_FIELD;
            if (maxDistField == null) {
                maxDistField = this.getClass().getDeclaredField("maxDistance");
                maxDistField.setAccessible(true);
                MAX_DISTANCE_FIELD = maxDistField;
            }

            Level world = (Level) worldField.get(this);
            BlockPos pos = (BlockPos) posField.get(this);
            double maxDistance = (Double) maxDistField.get(this);

            if (world == null || pos == null) return;
            if (player.level() != world) return;

            Vec3 pcCenter = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            double distSq = SableBridge.distanceSquaredWithSubLevels(world, player.position(), pcCenter);
            if (Double.isNaN(distSq)) return;

            if (distSq <= maxDistance * maxDistance) {
                Object be = world.getBlockEntity(pos);
                if (be != null && "PCBlockEntity".equals(be.getClass().getSimpleName())) {
                    cir.setReturnValue(true);
                }
            }
        } catch (Throwable ignored) {}
    }
}
