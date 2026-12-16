package es.araujo.checktrans.service;

import es.araujo.checktrans.config.ChecktransProperties;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

@Component
public class MapTileClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(4);

    private static final Duration CACHE_TIME = Duration.ofDays(7);

    private static final int CACHED_TILES = 200;

    private final ChecktransProperties.Map settings;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    private final Map<String, CachedTile> cache = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CachedTile> eldest) {
            return size() > CACHED_TILES;
        }
    };

    public MapTileClient(ChecktransProperties properties) {
        this.settings = properties.getMap();
    }

    public boolean isEnabled() {
        return settings.getTileUrl() != null && !settings.getTileUrl().isBlank();
    }

    public BufferedImage tile(int zoom, int x, int y) throws IOException {
        String url = settings.getTileUrl()
                .replace("{z}", String.valueOf(zoom))
                .replace("{x}", String.valueOf(x))
                .replace("{y}", String.valueOf(y));
        byte[] content = cached(url);
        if (content == null) {
            content = download(url);
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
        if (image == null) {
            throw new IOException("El servidor de mapas no ha devuelto una imagen");
        }
        synchronized (cache) {
            cache.putIfAbsent(url, new CachedTile(content, Instant.now().plus(CACHE_TIME)));
        }
        return image;
    }

    private byte[] cached(String url) {
        synchronized (cache) {
            CachedTile tile = cache.get(url);
            if (tile != null && tile.expires().isBefore(Instant.now())) {
                cache.remove(url);
                return null;
            }
            return tile == null ? null : tile.content();
        }
    }

    private byte[] download(String url) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", settings.getUserAgent())
                .build();
        CompletableFuture<HttpResponse<byte[]>> pending =
                client.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray());
        try {
            HttpResponse<byte[]> response = pending.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            if (response.statusCode() != 200) {
                throw new IOException("El servidor de mapas ha respondido " + response.statusCode());
            }
            return response.body();
        } catch (ExecutionException | TimeoutException e) {
            pending.cancel(true);
            throw new IOException("El servidor de mapas no responde", e);
        } catch (InterruptedException e) {
            pending.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("Descarga del mapa interrumpida", e);
        }
    }

    private record CachedTile(byte[] content, Instant expires) {
    }
}
