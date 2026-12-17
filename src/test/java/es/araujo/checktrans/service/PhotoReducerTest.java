package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class PhotoReducerTest {

    @Test
    void shouldKeepAPhotoThatAlreadyFits() throws IOException {
        byte[] photo = jpeg(1600, 1200);

        assertSame(photo, PhotoReducer.reduce(photo));
    }

    @Test
    void shouldReduceALargePhotoKeepingItsProportions() throws IOException {
        BufferedImage reduced = ImageIO.read(new ByteArrayInputStream(PhotoReducer.reduce(jpeg(3000, 4000))));

        assertEquals(1000, reduced.getWidth());
        assertEquals(1334, reduced.getHeight());
    }

    private static byte[] jpeg(int width, int height) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", output);
        return output.toByteArray();
    }
}
