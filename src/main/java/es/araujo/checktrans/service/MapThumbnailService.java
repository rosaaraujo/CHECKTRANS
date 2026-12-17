package es.araujo.checktrans.service;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MapThumbnailService {

    static final int WIDTH = 280;

    static final int HEIGHT = 210;

    private static final Logger log = LoggerFactory.getLogger(MapThumbnailService.class);

    private static final int ZOOM = 16;

    private static final int TILE = 256;

    private static final int TILES = 1 << ZOOM;

    private static final double MAX_LATITUDE = 85.0511;

    private static final Duration TIME_LIMIT = Duration.ofSeconds(10);

    private final MapTileClient tileClient;

    public MapThumbnailService(MapTileClient tileClient) {
        this.tileClient = tileClient;
    }

    public Map<Long, byte[]> thumbnails(Map<Long, String> locations) {
        Map<Long, byte[]> thumbnails = new HashMap<>();
        if (!tileClient.isEnabled()) {
            return thumbnails;
        }
        Instant limit = Instant.now().plus(TIME_LIMIT);
        try {
            for (Map.Entry<Long, String> location : locations.entrySet()) {
                if (Instant.now().isAfter(limit)) {
                    break;
                }
                String[] parts = location.getValue().split(",");
                thumbnails.put(location.getKey(), draw(Double.parseDouble(parts[0]), Double.parseDouble(parts[1])));
            }
        } catch (IOException | RuntimeException e) {
            log.warn("PDF sin miniatura del mapa: {}", e.getMessage());
        }
        return thumbnails;
    }

    private byte[] draw(double latitude, double longitude) throws IOException {
        double radians = Math.toRadians(Math.clamp(latitude, -MAX_LATITUDE, MAX_LATITUDE));
        double size = (double) TILES * TILE;
        int left = (int) Math.round((longitude + 180) / 360 * size) - WIDTH / 2;
        int top = (int) Math.round((1 - Math.log(Math.tan(radians) + 1 / Math.cos(radians)) / Math.PI) / 2 * size)
                - HEIGHT / 2;
        BufferedImage map = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = map.createGraphics();
        try {
            for (int x = Math.floorDiv(left, TILE); x * TILE < left + WIDTH; x++) {
                for (int y = Math.max(0, Math.floorDiv(top, TILE)); y < TILES && y * TILE < top + HEIGHT; y++) {
                    graphics.drawImage(tileClient.tile(ZOOM, Math.floorMod(x, TILES), y),
                            x * TILE - left, y * TILE - top, null);
                }
            }
            drawMarker(graphics);
        } finally {
            graphics.dispose();
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(map, "png", output);
        return output.toByteArray();
    }

    private static void drawMarker(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Ellipse2D marker = new Ellipse2D.Double(WIDTH / 2.0 - 9, HEIGHT / 2.0 - 9, 18, 18);
        graphics.setColor(new Color(0xdc2626));
        graphics.fill(marker);
        graphics.setColor(Color.WHITE);
        graphics.setStroke(new BasicStroke(3));
        graphics.draw(marker);
    }
}
