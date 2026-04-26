package sh.rsap.aeronauticscompat.mixin.pneumaticcraft;

import me.desht.pneumaticcraft.client.sound.MovingSoundMinigun;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import sh.rsap.aeronauticscompat.compat.DeferredSoundQueue;

@Pseudo
@Mixin(value = MovingSoundMinigun.class, remap = false)
public abstract class MovingSoundMinigunMixin {

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"
            ),
            remap = true
    )
    private void aeronauticscompat$deferStopSound(
            Level level,
            Player ignoredPlayer,
            double x, double y, double z,
            SoundEvent sound, SoundSource source,
            float volume, float pitch
    ) {
        DeferredSoundQueue.enqueue(x, y, z, sound, source, volume, pitch);
    }
}
