package com.freshmart.repository;

import java.io.InputStream;
import com.freshmart.exception.ValidationException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ProductImageStore {
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final List<String> EXTENSIONS = List.of("jpg", "jpeg", "jfif", "png");

    private final Path folder;

    public ProductImageStore(Path folder) { this.folder = folder; }

    public Optional<Path> resolve(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) return Optional.empty();
        // use only the file name, so the path stays inside the image folder
        Path file = folder.resolve(Path.of(imagePath).getFileName().toString());
        return Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    public static void validate(Path source) {
        if (source == null || !Files.isRegularFile(source)) throw new ValidationException("The selected image file was not found.");
        if (!EXTENSIONS.contains(extensionOf(source))) throw new ValidationException("Product image must be a JPG, JFIF or PNG file.");
        try {
            if (Files.size(source) > MAX_BYTES) throw new ValidationException("Product image must be 5 MB or smaller.");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the selected image: " + e.getMessage(), e);
        }
    }

    public String save(String productId, Path source) {
        validate(source);
        try (InputStream in = Files.newInputStream(source)) {
            return save(productId, in, extensionOf(source));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the product image: " + e.getMessage(), e);
        }
    }

    public String save(String productId, InputStream image, String extension) {
        try {
            byte[] bytes = image.readAllBytes(); // read first: the source may be the file being replaced
            Files.createDirectories(folder);
            delete(productId);
            String name = productId + "." + extension;
            Files.write(folder.resolve(name), bytes);
            return folder.getFileName() + "/" + name;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the product image: " + e.getMessage(), e);
        }
    }

    public void delete(String productId) {
        try {
            for (String ext : EXTENSIONS) Files.deleteIfExists(folder.resolve(productId + "." + ext));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete the product image: " + e.getMessage(), e);
        }
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
