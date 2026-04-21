package sh.rsap.aeronauticscompat.etched;

import gg.moonflower.etched.api.sound.download.SoundSourceManager;
import sh.rsap.aeronauticscompat.AeronauticsCompat;

/**
 * Isolated registrar for the Etched YouTube source.
 *
 * <p>Lives in its own class so {@link SoundSourceManager} is only class-
 * loaded when Etched is installed. {@link AeronauticsCompat} calls
 * {@link #register()} reflectively after checking {@code ModList.isLoaded("etched")}.
 */
public final class YoutubeSourceRegistrar {

    private YoutubeSourceRegistrar() {}

    public static void register() {
        SoundSourceManager.registerSource(new YoutubeSource());
        AeronauticsCompat.LOGGER.info("[AeronauticsCompat] Etched YouTube source registered.");
    }
}
