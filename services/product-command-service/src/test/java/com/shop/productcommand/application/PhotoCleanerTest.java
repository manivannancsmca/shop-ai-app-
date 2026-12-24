package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhotoCleanerTest {

    private final PhotoCleaner cleaner = new PhotoCleaner();

    @Test
    void aTransparentPngBecomesAWhiteJpeg() throws IOException {
        byte[] result = cleaner.clean(picture("png", 30, 20, BufferedImage.TYPE_INT_ARGB));

        BufferedImage photo = ImageIO.read(new ByteArrayInputStream(result));
        assertEquals(30, photo.getWidth());
        assertEquals(20, photo.getHeight());
        assertEquals(0xFFFFFFFF, photo.getRGB(5, 5));
        assertEquals((byte) 0xFF, result[0]); // every JPEG file starts with FF D8
        assertEquals((byte) 0xD8, result[1]);
    }

    @Test
    void hiddenDataIsRemoved() throws IOException {
        byte[] photo = picture("jpg", 30, 20, BufferedImage.TYPE_INT_RGB);
        byte[] secret = "<script>secret</script>".getBytes(StandardCharsets.UTF_8);
        byte[] file = Arrays.copyOf(photo, photo.length + secret.length);
        System.arraycopy(secret, 0, file, photo.length, secret.length);

        String result = new String(cleaner.clean(file), StandardCharsets.ISO_8859_1);

        assertFalse(result.contains("secret"));
    }

    @Test
    void otherFilesAreRefused() throws IOException {
        assertProblem("NOT_A_PHOTO", "<svg onload='alert(1)'/>".getBytes(StandardCharsets.UTF_8));
        assertProblem("NOT_A_PHOTO", new byte[0]);
        assertProblem("NOT_A_PHOTO", picture("gif", 30, 20, BufferedImage.TYPE_INT_RGB));
        assertProblem("NOT_A_PHOTO", Arrays.copyOf(picture("png", 30, 20, BufferedImage.TYPE_INT_RGB), 40)); // broken
    }

    @Test
    void aPictureWithTooManyPixelsIsRefused() throws IOException {
        byte[] file = picture("png", 2001, 10, BufferedImage.TYPE_INT_RGB);

        assertTrue(file.length < 10_000); // the file is small, but the picture is not
        assertProblem("PHOTO_TOO_BIG", file);
    }

    private void assertProblem(String code, byte[] file) {
        assertEquals(code, assertThrows(BusinessRuleException.class, () -> cleaner.clean(file)).getCode());
    }

    private byte[] picture(String format, int width, int height, int type) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, type), format, output);
        return output.toByteArray();
    }
}
