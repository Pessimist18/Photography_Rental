package com.photography.rental.common;

import java.util.Arrays;

public final class ImageUploadValidator {

    private static final byte[] PNG_HEADER = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private ImageUploadValidator() {
    }

    public static boolean matchesExtension(String ext, byte[] header) {
        if (ext == null || header == null) {
            return false;
        }
        return switch (ext) {
            case ".jpg", ".jpeg" -> isJpeg(header);
            case ".png" -> isPng(header);
            case ".gif" -> isGif(header);
            default -> false;
        };
    }

    private static boolean isJpeg(byte[] header) {
        return header.length >= 3
                && header[0] == (byte) 0xFF
                && header[1] == (byte) 0xD8
                && header[2] == (byte) 0xFF;
    }

    private static boolean isPng(byte[] header) {
        return header.length >= PNG_HEADER.length
                && Arrays.equals(Arrays.copyOf(header, PNG_HEADER.length), PNG_HEADER);
    }

    private static boolean isGif(byte[] header) {
        return header.length >= 4
                && header[0] == 'G'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == '8';
    }
}
