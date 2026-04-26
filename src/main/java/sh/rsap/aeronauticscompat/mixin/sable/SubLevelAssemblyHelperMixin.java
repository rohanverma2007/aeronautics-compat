package sh.rsap.aeronauticscompat.mixin.sable;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sh.rsap.aeronauticscompat.compat.SableAssemblyFlag;

@Pseudo
@Mixin(value = SubLevelAssemblyHelper.class, remap = false)
public abstract class SubLevelAssemblyHelperMixin {

    @Inject(method = "moveBlocks", at = @At("HEAD"), remap = false)
    private static void aeronauticscompat$enterAssembly(CallbackInfo ci) {
        SableAssemblyFlag.enter();
    }

    @Inject(method = "moveBlocks", at = @At("RETURN"), remap = false)
    private static void aeronauticscompat$exitAssembly(CallbackInfo ci) {
        SableAssemblyFlag.exit();
    }
}
