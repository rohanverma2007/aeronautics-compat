package sh.rsap.aeronauticscompat.mixin.pneumaticcraft;

import me.desht.pneumaticcraft.common.util.PneumaticCraftUtils;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import sh.rsap.aeronauticscompat.compat.SableBridge;

@Pseudo
@Mixin(
        targets = "me.desht.pneumaticcraft.common.block.entity.utility.SentryTurretBlockEntity$SentryTurretEntitySelector",
        remap = false
)
public abstract class SentryTurretEntitySelectorMixin {

    @Redirect(
            method = "inRange",
            at = @At(
                    value = "INVOKE",
                    target = "Lme/desht/pneumaticcraft/common/util/PneumaticCraftUtils;distBetweenSq(Lnet/minecraft/core/Vec3i;DDD)D"
            ),
            remap = false
    )
    private double aeronauticscompat$crossSubLevelDistance(
            Vec3i turretPos,
            double entityX, double entityY, double entityZ,
            Entity entity
    ) {
        if (entity == null || entity.level() == null) {
            return PneumaticCraftUtils.distBetweenSq(turretPos, entityX, entityY, entityZ);
        }

        Level level = entity.level();
        Vec3 turretCenter = new Vec3(turretPos.getX() + 0.5, turretPos.getY() + 0.5, turretPos.getZ() + 0.5);
        Vec3 entityPos = new Vec3(entityX, entityY, entityZ);

        double sableDist = SableBridge.distanceSquaredWithSubLevels(level, turretCenter, entityPos);
        if (Double.isNaN(sableDist)) {
            return PneumaticCraftUtils.distBetweenSq(turretPos, entityX, entityY, entityZ);
        }
        return sableDist;
    }
}
