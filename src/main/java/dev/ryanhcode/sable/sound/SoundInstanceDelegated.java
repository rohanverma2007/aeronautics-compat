package dev.ryanhcode.sable.sound;

/**
 * COMPILE-TIME STUB of Sable's {@code dev.ryanhcode.sable.sound.SoundInstanceDelegated}.
 *
 * <p>This file exists purely so Etchtube's mixin can reference this interface at
 * compile time. It is built into a separate {@code sableStubs} source set whose
 * output is explicitly excluded from the Etchtube jar (see {@code build.gradle}).
 * At runtime, Sable itself provides the real interface; if Sable isn't loaded,
 * the mixin that depends on it is disabled by {@code EtchtubeMixinPlugin}.
 *
 * <p>Keep this shape in sync with upstream Sable. If the upstream interface
 * changes its method signatures, this stub must be updated to match.
 */
public interface SoundInstanceDelegated {
    MovingSoundInstanceDelegate getDelegate();

    void setDelegate(MovingSoundInstanceDelegate delegate);
}
