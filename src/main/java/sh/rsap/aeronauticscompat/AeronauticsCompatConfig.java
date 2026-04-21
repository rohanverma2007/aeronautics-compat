package sh.rsap.aeronauticscompat;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AeronauticsCompatConfig {

    public final ModConfigSpec.ConfigValue<String> proxyUrl;
    public final ModConfigSpec.ConfigValue<String> proxyToken;
    public final ModConfigSpec.IntValue connectTimeoutSeconds;
    public final ModConfigSpec.IntValue readTimeoutSeconds;

    AeronauticsCompatConfig(ModConfigSpec.Builder builder) {
        builder.comment(
                "Etched YouTube proxy settings.",
                "Only used when Etched is installed."
        ).push("YoutubeProxy");

        this.proxyUrl = builder
                .comment(
                        "Base URL of a self-hosted yt-dlp proxy (no trailing slash).",
                        "Leave empty to disable YouTube support.",
                        "Example: https://yt.example.com"
                )
                .define("URL", "");

        this.proxyToken = builder
                .comment(
                        "Bearer token for the YouTube proxy.",
                        "Leave empty to disable YouTube support."
                )
                .define("Token", "");

        this.connectTimeoutSeconds = builder
                .comment("HTTP connect timeout (seconds) when talking to the proxy.")
                .defineInRange("Connect Timeout", 15, 1, 300);

        this.readTimeoutSeconds = builder
                .comment(
                        "HTTP read timeout (seconds). First resolves can take a while."
                )
                .defineInRange("Read Timeout", 120, 10, 600);

        builder.pop();
    }
}
