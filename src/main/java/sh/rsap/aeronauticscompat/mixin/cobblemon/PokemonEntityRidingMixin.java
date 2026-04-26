package sh.rsap.aeronauticscompat.mixin.cobblemon;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

@Pseudo
@Mixin(value = PokemonEntity.class, remap = false)
public abstract class PokemonEntityRidingMixin extends LivingEntity {

    private static volatile Method SET_PLOT_POSITION;
    private static volatile boolean SETUP_TRIED = false;

    private PokemonEntityRidingMixin() { super(null, null); }

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void aeronauticscompat$unstickAtTickHead(CallbackInfo ci) {
        aeronauticscompat$clearPlotPositionIfRidden();
    }

    @Inject(method = "travel", at = @At("HEAD"), remap = false)
    private void aeronauticscompat$unstickAtTravelHead(CallbackInfo ci) {
        aeronauticscompat$clearPlotPositionIfRidden();
    }

    private void aeronauticscompat$clearPlotPositionIfRidden() {
        Entity self = (Entity)(Object)this;
        if (self.level().isClientSide) return;
        if (this.getControllingPassenger() == null) return;

        if (!SETUP_TRIED) {
            synchronized (PokemonEntityRidingMixin.class) {
                if (!SETUP_TRIED) {
                    try {
                        Class<?> ext = Class.forName(
                                "dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension");
                        SET_PLOT_POSITION = ext.getMethod("sable$setPlotPosition",
                                net.minecraft.world.phys.Vec3.class);
                    } catch (Throwable ignored) {}
                    SETUP_TRIED = true;
                }
            }
        }

        Method m = SET_PLOT_POSITION;
        if (m == null) return;

        try {
            m.invoke(self, (Object) null);
        } catch (Throwable ignored) {}
    }
}
