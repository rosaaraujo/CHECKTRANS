package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import es.araujo.checktrans.config.ChecktransProperties;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MapThumbnailServiceTest {

    private static final String MADRID = "40.416775,-3.703790,12";

    private final List<String> requests = new CopyOnWriteArrayList<>();

    private final List<String> agents = new CopyOnWriteArrayList<>();

    private HttpServer server;

    private int status = 200;

    private byte[] answer;

    @BeforeEach
    void startServer() throws IOException {
        answer = greenTile();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestURI().getPath());
            agents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void shouldDrawTheMapWithTheMarkerInTheCentre() throws IOException {
        byte[] content = service(url()).thumbnails(Map.of(1L, MADRID)).get(1L);

        BufferedImage map = ImageIO.read(new ByteArrayInputStream(content));
        assertEquals(MapThumbnailService.WIDTH, map.getWidth());
        assertEquals(MapThumbnailService.HEIGHT, map.getHeight());
        assertEquals(new Color(0xdc2626).getRGB(), map.getRGB(map.getWidth() / 2, map.getHeight() / 2));
        for (int x : List.of(0, map.getWidth() - 1)) {
            for (int y : List.of(0, map.getHeight() - 1)) {
                assertEquals(Color.GREEN.getRGB(), map.getRGB(x, y));
            }
        }
        assertTrue(requests.contains("/16/32093/24711.png"), requests.toString());
        assertTrue(agents.stream().allMatch("agente-de-prueba"::equals));
    }

    @Test
    void shouldNotAskTwiceForTheSameTiles() {
        MapThumbnailService service = service(url());
        service.thumbnails(Map.of(1L, MADRID));
        int first = requests.size();

        service.thumbnails(Map.of(2L, MADRID));

        assertEquals(first, requests.size());
    }

    @Test
    void shouldDrawTheEdgesOfTheWorld() {
        Map<Long, byte[]> maps = service(url())
                .thumbnails(Map.of(1L, "90,180,1", 2L, "-90,-180,1", 3L, "0,0,1"));

        assertEquals(3, maps.size());
    }

    @Test
    void shouldContinueWithoutMapWhenTheServerFails() {
        status = 503;
        assertTrue(service(url()).thumbnails(Map.of(1L, MADRID)).isEmpty());

        status = 200;
        answer = "no es una imagen".getBytes();
        assertTrue(service(url()).thumbnails(Map.of(1L, MADRID)).isEmpty());

        server.stop(0);
        assertTrue(service(url()).thumbnails(Map.of(1L, MADRID)).isEmpty());
    }

    @Test
    void shouldNotAskForMapsWhenTheyAreDisabled() {
        assertTrue(service("").thumbnails(Map.of(1L, MADRID)).isEmpty());
        assertTrue(requests.isEmpty());
    }

    private String url() {
        return "http://localhost:" + server.getAddress().getPort() + "/{z}/{x}/{y}.png";
    }

    private static MapThumbnailService service(String url) {
        ChecktransProperties properties = new ChecktransProperties();
        properties.getMap().setTileUrl(url);
        properties.getMap().setUserAgent("agente-de-prueba");
        return new MapThumbnailService(new MapTileClient(properties));
    }

    private static byte[] greenTile() throws IOException {
        BufferedImage tile = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = tile.createGraphics();
        graphics.setColor(Color.GREEN);
        graphics.fillRect(0, 0, 256, 256);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(tile, "png", output);
        return output.toByteArray();
    }
}
