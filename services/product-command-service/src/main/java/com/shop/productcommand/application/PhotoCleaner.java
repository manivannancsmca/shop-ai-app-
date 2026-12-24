package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;

/**
 * We never save the file that somebody sent us. We read the picture and write a new JPEG file.
 * So the saved file has no hidden data, for example the place where the photo was taken,
 * and a file that is not a photo cannot get in. The name and the type of the file can lie.
 */
@Component
public class PhotoCleaner {

    /** The website makes photos smaller before it sends them. A huge picture would need too much memory here. */
    private static final int MAX_SIDE = 2000;

    private static final Set<String> ALLOWED = Set.of("jpeg", "png");

    public byte[] clean(byte[] file) {
        BufferedImage photo = read(file);

        // JPEG has no transparent parts, so we paint the photo on a white background
        BufferedImage result = new BufferedImage(photo.getWidth(), photo.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(photo, 0, 0, Color.WHITE, null);
        graphics.dispose();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            ImageIO.write(result, "jpg", output);
        } catch (IOException exception) {
            throw new IllegalStateException("We cannot write the photo", exception);
        }
        return output.toByteArray();
    }

    private BufferedImage read(byte[] file) {
        try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(file))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input); // looks at the content of the file
            if (!readers.hasNext()) {
                throw notAPhoto();
            }
            ImageReader reader = readers.next();
            try {
                if (!ALLOWED.contains(reader.getFormatName().toLowerCase())) {
                    throw notAPhoto();
                }
                reader.setInput(input, true, true); // the second "true": skip the hidden data
                // Check the size before we read the picture. A small file can have millions of pixels
                if (reader.getWidth(0) > MAX_SIDE || reader.getHeight(0) > MAX_SIDE) {
                    throw new BusinessRuleException("PHOTO_TOO_BIG",
                            "The photo can have at most " + MAX_SIDE + " x " + MAX_SIDE + " pixels.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (BusinessRuleException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw notAPhoto(); // a broken file
        }
    }

    private BusinessRuleException notAPhoto() {
        return new BusinessRuleException("NOT_A_PHOTO", "We cannot read this photo. Please send a JPEG or PNG file.");
    }
}
