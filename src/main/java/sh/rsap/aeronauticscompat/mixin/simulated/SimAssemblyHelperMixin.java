package sh.rsap.aeronauticscompat.mixin.simulated;

import dev.simulated_team.simulated.util.SimAssemblyHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sh.rsap.aeronauticscompat.compat.SableAssemblyFlag;

@Pseudo
@Mixin(value = SimAssemblyHelper.class, remap = false)
public abstract class SimAssemblyHelperMixin {

    @Inject(method = "disassembleSubLevel", at = @At("HEAD"), remap = false)
    private static void aeronauticscompat$enterDisassembly(CallbackInfo ci) {
        SableAssemblyFlag.enter();
    }

    @Inject(method = "disassembleSubLevel", at = @At("RETURN"), remap = false)
    private static void aeronauticscompat$exitDisassembly(CallbackInfo ci) {
        SableAssemblyFlag.exit();
    }

    @Inject(method = "assembleFromSingleBlock", at = @At("HEAD"), remap = false)
    private static void aeronauticscompat$enterAssembleFromBlock(CallbackInfoReturnable<?> cir) {
        SableAssemblyFlag.enter();
    }

    @Inject(method = "assembleFromSingleBlock", at = @At("RETURN"), remap = false)
    private static void aeronauticscompat$exitAssembleFromBlock(CallbackInfoReturnable<?> cir) {
        SableAssemblyFlag.exit();
    }
}
