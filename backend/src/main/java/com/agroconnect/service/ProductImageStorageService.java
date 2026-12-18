package com.agroconnect.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductImageStorageService {

    public static final int MAX_IMAGES = 5;
    public static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 20_000_000L;
    private static final String FILE_NAME_PATTERN =
            "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png)";

    private final Path uploadDirectory;

    public ProductImageStorageService(
            @Value("${agroconnect.uploads.directory:uploads}")
            String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory)
                .toAbsolutePath()
                .normalize();
    }

    public List<String> store(List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            return List.of();
        }

        if (images.size() > MAX_IMAGES) {
            throw new IllegalArgumentException(
                    "A product can have up to " + MAX_IMAGES + " photos");
        }

        List<String> extensions = images.stream()
                .map(this::validateImage)
                .toList();
        List<String> storedFileNames = new ArrayList<>();

        try {
            Files.createDirectories(uploadDirectory);

            for (int index = 0; index < images.size(); index++) {
                String fileName = UUID.randomUUID() + extensions.get(index);
                storedFileNames.add(fileName);

                try (var input = images.get(index).getInputStream()) {
                    Files.copy(
                            input,
                            resolveFile(fileName),
                            StandardCopyOption.REPLACE_EXISTING
                    );
                }
            }

            return List.copyOf(storedFileNames);
        } catch (IOException | RuntimeException exception) {
            cleanupAfterFailure(storedFileNames, exception);

            if (exception instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new IllegalStateException(
                    "Could not save product photos", exception);
        }
    }

    public Resource load(String fileName) {
        Path file = resolveFile(fileName);

        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product photo not found");
        }

        return new FileSystemResource(file);
    }

    public void deleteAll(List<String> fileNames) {
        for (String fileName : fileNames) {
            try {
                Files.deleteIfExists(resolveFile(fileName));
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Could not delete product photo " + fileName,
                        exception
                );
            }
        }
    }

    private String validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Product photos cannot be empty");
        }

        if (image.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException(
                    "Each product photo must be 5 MB or smaller");
        }

        String contentType = image.getContentType();

        if (!MediaType.IMAGE_JPEG_VALUE.equals(contentType)
                && !MediaType.IMAGE_PNG_VALUE.equals(contentType)) {
            throw new IllegalArgumentException(
                    "Product photos must be JPG or PNG files");
        }

        try (ImageInputStream input =
                     ImageIO.createImageInputStream(image.getInputStream())) {
            if (input == null) {
                throw new IllegalArgumentException(
                        "The uploaded file is not a readable image");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "The uploaded file is not a supported image");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (!format.equals("jpeg") && !format.equals("png")) {
                    throw new IllegalArgumentException(
                            "Product photos must be JPG or PNG files");
                }

                if ((format.equals("jpeg")
                        && !MediaType.IMAGE_JPEG_VALUE.equals(contentType))
                        || (format.equals("png")
                        && !MediaType.IMAGE_PNG_VALUE.equals(contentType))) {
                    throw new IllegalArgumentException(
                            "Photo content does not match its file type");
                }

                if (width <= 0 || height <= 0
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException(
                            "Product photo dimensions are too large");
                }

                return format.equals("png") ? ".png" : ".jpg";
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "The uploaded file is not a readable image", exception);
        }
    }

    private Path resolveFile(String fileName) {
        if (fileName == null || !fileName.matches(FILE_NAME_PATTERN)) {
            throw new IllegalArgumentException("Invalid product photo name");
        }

        Path file = uploadDirectory.resolve(fileName).normalize();

        if (!file.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid product photo path");
        }

        return file;
    }

    private void cleanupAfterFailure(
            List<String> fileNames, Exception originalException) {
        for (String fileName : fileNames) {
            try {
                Files.deleteIfExists(resolveFile(fileName));
            } catch (IOException | RuntimeException cleanupException) {
                originalException.addSuppressed(cleanupException);
            }
        }
    }
}
