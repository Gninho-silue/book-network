package com.example.book_network.file;

import com.example.book_network.exception.OperationNotPermittedException;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final String USERS_FOLDER = "users/";

    @Value("${application.file.upload.photos-output-path}")
    private String fileUploadPath;

    /** Stores a picture under a name that cannot be guessed and returns its path. */
    public String saveFile(@NonNull MultipartFile sourceFile, @NonNull Integer userId) {
        try {
            byte[] content = sourceFile.getBytes();
            ImageType type = ImageType.of(content).orElseThrow(() ->
                    new OperationNotPermittedException("The cover must be a JPG, PNG, GIF or WebP image."));
            Path folder = Path.of(fileUploadPath, USERS_FOLDER, userId.toString());
            Files.createDirectories(folder);
            Path target = folder.resolve(UUID.randomUUID() + "." + type.extension);
            Files.write(target, content);
            return target.toString().replace('\\', '/');
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the cover", e);
        }
    }

    /** Path of a stored cover relative to the API root, or null when there is none. */
    public static String publicPath(String storedPath) {
        if (storedPath == null) {
            return null;
        }
        String path = storedPath.replace('\\', '/');
        int start = path.lastIndexOf(USERS_FOLDER);
        return start < 0 ? null : "covers/" + path.substring(start);
    }
}
