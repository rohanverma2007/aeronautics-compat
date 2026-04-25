package sh.rsap.aeronauticscompat.mixin.etched;

import dev.ryanhcode.sable.sound.MovingSoundInstanceDelegate;
import dev.ryanhcode.sable.sound.SoundInstanceDelegated;
import gg.moonflower.etched.api.sound.StopListeningSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(StopListeningSound.class)
public abstract class EtchedStopListeningSoundMixin implements SoundInstanceDelegated {

    @Unique
    private MovingSoundInstanceDelegate etchtube$sableDelegate;

    @Override
    public MovingSoundInstanceDelegate getDelegate() {
        return this.etchtube$sableDelegate;
    }

    @Override
    public void setDelegate(MovingSoundInstanceDelegate delegate) {
        this.etchtube$sableDelegate = delegate;
    }
}
