package sh.rsap.aeronauticscompat.mixin.etched;

import dev.ryanhcode.sable.sound.MovingSoundInstanceDelegate;
import dev.ryanhcode.sable.sound.SoundInstanceDelegated;
import gg.moonflower.etched.api.sound.StopListeningSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Fixes the "jukebox music never stops on a Sable/Create: Aeronautics
 * contraption" bug that affects <em>every</em> music disc (vanilla,
 * datapack, Etched YouTube) as long as Etched is installed.
 *
 * <p><strong>Root cause.</strong> When a jukebox sound is played on a
 * block sitting in a Sable sub-level (i.e. a moving contraption), Sable's
 * {@code SoundEngineMixin.sable$play} wraps the sound in a
 * {@link MovingSoundInstanceDelegate} at play-time — OpenAL's channel is
 * keyed by that wrapper. On stop, Sable's {@code sable$stop} unwraps back
 * to the wrapper via {@link SoundInstanceDelegated}, so the lookup hits
 * and the channel is closed.
 *
 * <p>Etched, however, installs its own wrapper over <em>every</em>
 * jukebox sound via {@code LevelRendererMixin.modifySoundInstance}, which
 * rewrites the local variable in {@code LevelRenderer.playRecord} to be a
 * {@link StopListeningSound}. {@code StopListeningSound} does not extend
 * {@code AbstractSoundInstance}, so it doesn't inherit Sable's
 * {@code SoundInstanceDelegated} mixin. Consequence: at stop time,
 * Sable's unwrap check ({@code instance instanceof SoundInstanceDelegated})
 * fails, the {@link StopListeningSound} is passed through to OpenAL, no
 * channel matches it, and the sound plays forever.
 *
 * <p><strong>Fix.</strong> Make {@code StopListeningSound} implement
 * {@link SoundInstanceDelegated}. Sable's constructor sets the back-ref
 * on us at play-time; Sable's stop-time unwrap reads it back. Now both
 * ends of the Sable pipeline see a matched channel key and the sound
 * stops when the disc is ejected.
 *
 * <p>This mixin is conditionally applied (see
 * {@code sh.rsap.etchtube.mixin.EtchtubeMixinPlugin}): if Sable isn't
 * loaded, the mixin isn't applied, and Etchtube runs without it.
 */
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
