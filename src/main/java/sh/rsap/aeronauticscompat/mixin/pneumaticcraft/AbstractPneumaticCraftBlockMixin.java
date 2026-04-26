package sh.rsap.aeronauticscompat.mixin.pneumaticcraft;

import me.desht.pneumaticcraft.common.block.AbstractPneumaticCraftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sh.rsap.aeronauticscompat.compat.SableAssemblyFlag;

@Pseudo
@Mixin(value = AbstractPneumaticCraftBlock.class, remap = false)
public abstract class AbstractPneumaticCraftBlockMixin {

    @Inject(
            method = "onRemove",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void aeronauticscompat$skipDropsDuringAssembly(
            BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving,
            CallbackInfo ci
    ) {
        if (SableAssemblyFlag.isAssembling()) {
            ci.cancel();
        }
    }
}
