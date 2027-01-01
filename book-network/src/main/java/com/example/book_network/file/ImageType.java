package com.example.book_network.file;

import java.util.Arrays;
import java.util.Optional;

/** Accepted pictures, recognised by their first bytes: the name and type sent by the client prove nothing. */
enum ImageType {

    JPG("jpg") {
        @Override
        boolean matches(byte[] content) {
            return startsWith(content, 0, 0xFF, 0xD8, 0xFF);
        }
    },
    PNG("png") {
        @Override
        boolean matches(byte[] content) {
            return startsWith(content, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
        }
    },
    GIF("gif") {
        @Override
        boolean matches(byte[] content) {
            return startsWith(content, 0, 'G', 'I', 'F', '8');
        }
    },
    WEBP("webp") {
        @Override
        boolean matches(byte[] content) {
            return startsWith(content, 0, 'R', 'I', 'F', 'F') && startsWith(content, 8, 'W', 'E', 'B', 'P');
        }
    };

    final String extension;

    ImageType(String extension) {
        this.extension = extension;
    }

    abstract boolean matches(byte[] content);

    static Optional<ImageType> of(byte[] content) {
        return Arrays.stream(values()).filter(type -> type.matches(content)).findFirst();
    }

    private static boolean startsWith(byte[] content, int offset, int... signature) {
        if (content.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((content[offset + i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
