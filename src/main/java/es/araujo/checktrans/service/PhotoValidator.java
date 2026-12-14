package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.exception.InspectionRejectedException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

final class PhotoValidator {

    private static final int MAX_SIDE = 6000;
    private static final String INVALID = "La foto no es una imagen JPEG v\u00e1lida";

    private PhotoValidator() {
    }

    static void requireJpeg(byte[] content) {
        if (content == null || content.length == 0) {
            throw new InspectionRejectedException(INVALID);
        }
        if (content.length > ChecklistExecutionPhoto.MAX_BYTES) {
            throw new InspectionRejectedException("La foto no puede ocupar m\u00e1s de 5 MB");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InspectionRejectedException(INVALID);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName())
                        || reader.getWidth(0) > MAX_SIDE || reader.getHeight(0) > MAX_SIDE) {
                    throw new InspectionRejectedException(INVALID);
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new InspectionRejectedException(INVALID);
        }
    }
}
