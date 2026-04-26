package sh.rsap.aeronauticscompat.mixin.bitsnbobs;

import com.kipti.bnb.content.cogwheel_chain.block.CogwheelChainBlockEntity;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sh.rsap.aeronauticscompat.compat.SableAssemblyFlag;

@Pseudo
@Mixin(value = CogwheelChainBlockEntity.class, remap = false)
public abstract class CogwheelChainBlockEntityMixin {

    private static final Logger AERONAUTICSCOMPAT_LOGGER = LogUtils.getLogger();

    @Inject(method = "destroy", at = @At("HEAD"), cancellable = true, remap = false)
    private void aeronauticscompat$suppressDestroyDuringAssembly(CallbackInfo ci) {
        if (SableAssemblyFlag.isAssembling()) {
            ci.cancel();
            return;
        }
    }
}
