package sh.rsap.aeronauticscompat.etched;

import sh.rsap.aeronauticscompat.AeronauticsCompat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import gg.moonflower.etched.api.record.TrackData;
import gg.moonflower.etched.api.sound.download.SoundDownloadSource;
import gg.moonflower.etched.api.util.DownloadProgressListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Resolves YouTube URLs by delegating to a self-hosted yt-dlp proxy service.
 * <p>
 * Flow: POSTs to {@code <proxy>/api/resolve} with JSON {@code {"url": "..."}}
 * and bearer auth. The service runs yt-dlp, returns metadata plus an
 * {@code audio_url} pointing at {@code <proxy>/api/stream/<sha1>.mp3}. That
 * stream endpoint is unauthenticated — the sha1 id is the capability (like
 * a presigned URL) so the mod's audio pipeline can fetch it without having
 * to attach an Authorization header.
 */
public final class YoutubeSource implements SoundDownloadSource {

    private static final Component BRAND =
            Component.translatable("sound_source.aeronauticscompat.brand")
                    .withStyle(style -> style.withColor(TextColor.fromRgb(0xFF0000)));

    private static final List<String> HOST_SUFFIXES = List.of(
            "youtube.com",
            "youtu.be",
            "youtube-nocookie.com",
            "music.youtube.com"
    );

    private final Map<String, Boolean> validCache = new WeakHashMap<>();

    // Short-lived cache of resolved track info so resolveTracks, resolveUrl,
    // and resolveAlbumCover (all called in close succession when a disc is
    // inserted) share one HTTP call.
    private final Map<String, ResolvedTrack> trackCache =
            Collections.synchronizedMap(new WeakHashMap<>());

    private record ResolvedTrack(String audioUrl, String title, String artist, double duration) {}

    private static String trimEndpoint() {
        String ep = AeronauticsCompat.CONFIG.proxyUrl.get();
        if (ep == null) return "";
        return ep.replaceAll("/+$", "");
    }

    private static String token() {
        String t = AeronauticsCompat.CONFIG.proxyToken.get();
        return t == null ? "" : t;
    }

    private static boolean configured() {
        return !trimEndpoint().isEmpty() && !token().isEmpty();
    }

    private ResolvedTrack resolve(String url,
                                  @Nullable DownloadProgressListener progressListener,
                                  Proxy proxy) throws IOException {
        ResolvedTrack cached = this.trackCache.get(url);
        if (cached != null) return cached;

        if (!configured()) {
            throw new IOException(
                    "AeronauticsCompat YouTube proxy is not configured. " +
                            "Set 'URL' and 'Token' in config/aeronauticscompat-client.toml."
            );
        }

        if (progressListener != null) {
            progressListener.progressStartRequest(Component.translatable(
                    "sound_source.etched.requesting", this.getApiName()));
        }

        String body = "{\"url\":" + jsonString(url) + "}";
        URL endpointUrl;
        try {
            endpointUrl = new URI(trimEndpoint() + "/api/resolve").toURL();
        } catch (URISyntaxException e) {
            throw new IOException("Invalid proxy URL: " + trimEndpoint(), e);
        }

        HttpURLConnection conn = (HttpURLConnection) endpointUrl.openConnection(proxy);
        try {
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(AeronauticsCompat.CONFIG.connectTimeoutSeconds.get() * 1000);
            conn.setReadTimeout(AeronauticsCompat.CONFIG.readTimeoutSeconds.get() * 1000);
            conn.setInstanceFollowRedirects(true);
            for (Map.Entry<String, String> h : SoundDownloadSource.getDownloadHeaders().entrySet()) {
                conn.setRequestProperty(h.getKey(), h.getValue());
            }
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + token());

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                String err = readErrorMessage(conn);
                throw new IOException("proxy returned " + code + (err.isEmpty() ? "" : ": " + err));
            }

            JsonObject json;
            try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                json = JsonParser.parseReader(reader).getAsJsonObject();
            }

            String audioUrl = GsonHelper.getAsString(json, "audio_url");
            String title = GsonHelper.getAsString(json, "title", "");
            String artist = GsonHelper.getAsString(json, "artist", "");
            double duration = 0.0;
            if (json.has("duration") && !json.get("duration").isJsonNull()) {
                duration = json.get("duration").getAsDouble();
            }

            ResolvedTrack t = new ResolvedTrack(audioUrl, title, artist, duration);
            this.trackCache.put(url, t);
            return t;
        } finally {
            conn.disconnect();
        }
    }

    @Override
    public Collection<URL> resolveUrl(String url,
                                      @Nullable DownloadProgressListener progressListener,
                                      Proxy proxy) throws IOException, URISyntaxException, JsonParseException {
        ResolvedTrack t = this.resolve(url, progressListener, proxy);
        return Collections.singletonList(new URI(t.audioUrl()).toURL());
    }

    @Override
    public Collection<TrackData> resolveTracks(String url,
                                               @Nullable DownloadProgressListener progressListener,
                                               Proxy proxy) throws IOException, URISyntaxException, JsonParseException {
        ResolvedTrack t = this.resolve(url, progressListener, proxy);
        String title = t.title().isEmpty() ? url : t.title();
        String artist = t.artist().isEmpty() ? "YouTube" : t.artist();
        return Collections.singletonList(new TrackData(url, artist, Component.literal(title)));
    }

    @Override
    public Optional<String> resolveAlbumCover(String url,
                                              @Nullable DownloadProgressListener progressListener,
                                              Proxy proxy,
                                              ResourceManager resourceManager) {
        String videoId = extractVideoId(url);
        if (videoId == null) return Optional.empty();
        return Optional.of("https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg");
    }

    @Override
    public boolean isValidUrl(String url) {
        return this.validCache.computeIfAbsent(url, key -> {
            try {
                String host = new URI(key).getHost();
                if (host == null) return false;
                String lower = host.toLowerCase();
                for (String suffix : HOST_SUFFIXES) {
                    if (lower.equals(suffix) || lower.endsWith("." + suffix)) return true;
                }
                return false;
            } catch (URISyntaxException e) {
                return false;
            }
        });
    }

    @Override
    public boolean isTemporary(String url) {
        return true;
    }

    @Override
    public String getApiName() {
        return "YouTube";
    }

    @Override
    public Optional<Component> getBrandText(String url) {
        return Optional.of(BRAND);
    }

    // --- helpers ---

    private static @Nullable String extractVideoId(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null) return null;
            String lowerHost = host.toLowerCase();
            String path = uri.getPath() == null ? "" : uri.getPath();

            if (lowerHost.equals("youtu.be") || lowerHost.endsWith(".youtu.be")) {
                if (path.length() > 1) {
                    return path.substring(1).split("/")[0];
                }
                return null;
            }

            for (String prefix : new String[]{"/shorts/", "/embed/", "/v/"}) {
                if (path.startsWith(prefix)) {
                    String rest = path.substring(prefix.length());
                    int slash = rest.indexOf('/');
                    return slash >= 0 ? rest.substring(0, slash) : rest;
                }
            }

            String query = uri.getQuery();
            if (query == null) return null;
            for (String part : query.split("&")) {
                int eq = part.indexOf('=');
                if (eq <= 0) continue;
                if (part.substring(0, eq).equals("v")) {
                    return part.substring(eq + 1);
                }
            }
            return null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static String readErrorMessage(HttpURLConnection conn) {
        try (InputStream es = conn.getErrorStream()) {
            if (es == null) {
                String msg = conn.getResponseMessage();
                return msg == null ? "" : msg;
            }
            String text = new String(es.readAllBytes(), StandardCharsets.UTF_8);
            try {
                JsonObject json = JsonParser.parseString(text).getAsJsonObject();
                if (json.has("error")) return GsonHelper.getAsString(json, "error");
            } catch (Throwable ignored) {
            }
            return text;
        } catch (IOException e) {
            return "";
        }
    }

    private static String jsonString(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
