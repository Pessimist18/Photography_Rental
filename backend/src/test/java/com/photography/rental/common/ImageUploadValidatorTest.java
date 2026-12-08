package com.photography.rental.common;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageUploadValidatorTest {

    @Test
    void acceptsJpegWithJpgOrJpegExtension() throws Exception {
        byte[] header = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

        assertTrue(matchesExtension(".jpg", header));
        assertTrue(matchesExtension(".jpeg", header));
    }

    @Test
    void acceptsPngSignature() throws Exception {
        byte[] header = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

        assertTrue(matchesExtension(".png", header));
    }

    @Test
    void acceptsGifSignature() throws Exception {
        byte[] header = {'G', 'I', 'F', '8', '9', 'a'};

        assertTrue(matchesExtension(".gif", header));
    }

    @Test
    void rejectsMismatchedOrTruncatedContent() throws Exception {
        byte[] pngHeader = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] truncatedGif = {'G', 'I', 'F'};

        assertFalse(matchesExtension(".jpg", pngHeader));
        assertFalse(matchesExtension(".gif", truncatedGif));
        assertFalse(matchesExtension(".webp", pngHeader));
    }

    private static boolean matchesExtension(String extension, byte[] header) throws Exception {
        Class<?> validatorClass = Class.forName("com.photography.rental.common.ImageUploadValidator");
        Method method = validatorClass.getMethod("matchesExtension", String.class, byte[].class);
        return (boolean) method.invoke(null, extension, header);
    }
}
