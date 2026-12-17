package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.PdfLayoutImage;
import es.araujo.checktrans.exception.PdfLayoutException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

final class LayoutImageReducer {

    static final int MAX_SIDE = 1600;

    private static final int MAX_ORIGINAL_SIDE = 12_000;

    private static final Set<String> FORMATS = Set.of("png", "jpeg");

    private static final String UNREADABLE = "La imagen debe ser un archivo PNG o JPG válido";

    private LayoutImageReducer() {
    }

    record Reduced(byte[] content, int width, int height) {
    }

    static Reduced reduce(byte[] content) {
        if (content.length > PdfLayoutImage.MAX_BYTES) {
            throw new PdfLayoutException("La imagen no puede ocupar más de 5 MB");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new PdfLayoutException(UNREADABLE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                return reduce(content, reader);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new PdfLayoutException(UNREADABLE);
        }
    }

    private static Reduced reduce(byte[] content, ImageReader reader) throws IOException {
        if (!FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))) {
            throw new PdfLayoutException(UNREADABLE);
        }
        int side = Math.max(reader.getWidth(0), reader.getHeight(0));
        if (side > MAX_ORIGINAL_SIDE) {
            throw new PdfLayoutException("La imagen es demasiado grande");
        }
        ImageReadParam param = reader.getDefaultReadParam();
        int step = Math.max(1, side / MAX_SIDE);
        param.setSourceSubsampling(step, step, 0, 0);
        BufferedImage image = reader.read(0, param);
        if (side <= MAX_SIDE) {
            return new Reduced(content, image.getWidth(), image.getHeight());
        }
        BufferedImage scaled = scale(image);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(scaled, scaled.getColorModel().hasAlpha() ? "png" : "jpg", output);
        return new Reduced(output.toByteArray(), scaled.getWidth(), scaled.getHeight());
    }

    private static BufferedImage scale(BufferedImage image) {
        double ratio = Math.min(1, (double) MAX_SIDE / Math.max(image.getWidth(), image.getHeight()));
        BufferedImage scaled = new BufferedImage(Math.max(1, (int) Math.round(image.getWidth() * ratio)),
                Math.max(1, (int) Math.round(image.getHeight() * ratio)),
                image.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(image, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
        graphics.dispose();
        return scaled;
    }
}
