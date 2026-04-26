package sh.rsap.aeronauticscompat.mixin.cobblemon;

import com.cobblemon.mod.common.api.pasture.PastureLink;
import com.cobblemon.mod.common.api.pasture.PastureLinkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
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
import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;

@Pseudo
@Mixin(value = PastureLinkManager.class, remap = false)
public abstract class PastureLinkManagerMixin {

    private static volatile Field LINKS_FIELD;
    private static volatile Method GET_POS_METHOD;
    private static volatile Method GET_DIMENSION_METHOD;

    @Inject(method = "getLinkByPlayer", at = @At("HEAD"), cancellable = true, remap = false)
    private static void aeronauticscompat$crossSubLevelLinkCheck(
            ServerPlayer player, CallbackInfoReturnable<PastureLink> cir) {

        if (!SableBridge.isAvailable()) return;

        try {
            Field linksField = LINKS_FIELD;
            if (linksField == null) {
                linksField = PastureLinkManager.class.getDeclaredField("links");
                linksField.setAccessible(true);
                LINKS_FIELD = linksField;
            }

            @SuppressWarnings("unchecked")
            Map<UUID, PastureLink> links = (Map<UUID, PastureLink>) linksField.get(null);
            PastureLink link = links.get(player.getUUID());
            if (link == null) {
                cir.setReturnValue(null);
                return;
            }

            Method getPos = GET_POS_METHOD;
            if (getPos == null) {
                getPos = link.getClass().getMethod("getPos");
                GET_POS_METHOD = getPos;
            }
            Method getDim = GET_DIMENSION_METHOD;
            if (getDim == null) {
                getDim = link.getClass().getMethod("getDimension");
                GET_DIMENSION_METHOD = getDim;
            }

            BlockPos pos = (BlockPos) getPos.invoke(link);
            ResourceLocation dim = (ResourceLocation) getDim.invoke(link);

            if (pos == null || dim == null) return;

            if (!player.level().dimensionTypeRegistration().is(dim)) {
                links.remove(player.getUUID());
                cir.setReturnValue(null);
                return;
            }

            Level world = player.level();
            Vec3 pastureCenter = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            double distSq = SableBridge.distanceSquaredWithSubLevels(world, player.position(), pastureCenter);
            if (Double.isNaN(distSq)) return;

            if (distSq <= 10.0 * 10.0) {
                cir.setReturnValue(link);
                return;
            }

            links.remove(player.getUUID());
            cir.setReturnValue(null);
        } catch (Throwable ignored) {}
    }
}
