package com.agroconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class ProductImageStorageServiceTest {

    @TempDir
    Path tempDirectory;

    private ProductImageStorageService storageService;

    @BeforeEach
    void setUp() {
        storageService =
                new ProductImageStorageService(tempDirectory.toString());
    }

    @Test
    void storesValidPngAndReturnsGeneratedFileName() throws IOException {
        MockMultipartFile image = new MockMultipartFile(
                "images",
                "tomatoes.png",
                "image/png",
                createPng()
        );

        List<String> fileNames = storageService.store(List.of(image));

        assertEquals(1, fileNames.size());
        assertTrue(fileNames.get(0).endsWith(".png"));
        assertTrue(Files.isRegularFile(tempDirectory.resolve(fileNames.get(0))));
        assertTrue(storageService.load(fileNames.get(0)).exists());
    }

    @Test
    void rejectsImageContentThatDoesNotMatchItsMimeType() throws IOException {
        MockMultipartFile image = new MockMultipartFile(
                "images",
                "tomatoes.jpg",
                "image/jpeg",
                createPng()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> storageService.store(List.of(image))
        );
    }

    @Test
    void rejectsMoreThanFiveImages() {
        MockMultipartFile image =
                new MockMultipartFile("images", "photo.png", "image/png", new byte[0]);

        assertThrows(
                IllegalArgumentException.class,
                () -> storageService.store(List.of(
                        image, image, image, image, image, image
                ))
        );
    }

    @Test
    void rejectsImagesOverFiveMegabytes() {
        MockMultipartFile image = new MockMultipartFile(
                "images",
                "large.png",
                "image/png",
                new byte[(int) ProductImageStorageService.MAX_IMAGE_SIZE_BYTES + 1]
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> storageService.store(List.of(image))
        );
    }

    private byte[] createPng() throws IOException {
        BufferedImage image =
                new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
