package com.freshmart.repository;

import com.freshmart.TestFixture;
import com.freshmart.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProductImageStoreTest {
    @TempDir Path dir;

    private Path file(String name, int bytes) throws IOException {
        return Files.write(dir.resolve(name), new byte[bytes]);
    }

    @Test
    @DisplayName("TC-IMG-01 Saving an image returns its path; a new image replaces the old one")
    void saveAndReplace() throws IOException {
        ProductImageStore store = new ProductImageStore(dir.resolve("product-images"));
        assertEquals("product-images/V007.png", store.save("V007", file("pumpkin.PNG", 100)));
        String path = store.save("V007", file("better.jpg", 100));
        assertEquals("product-images/V007.jpg", path);
        assertTrue(store.resolve(path).isPresent());
        assertFalse(Files.exists(dir.resolve("product-images").resolve("V007.png")), "old image with other extension removed");
    }

    @Test
    @DisplayName("TC-IMG-02 Only JPG/JFIF/PNG files up to 5 MB are accepted")
    void validation() throws IOException {
        assertThrows(ValidationException.class, () -> ProductImageStore.validate(file("notes.txt", 10)));
        assertThrows(ValidationException.class, () -> ProductImageStore.validate(file("huge.jpg", (int) ProductImageStore.MAX_BYTES + 1)));
        assertThrows(ValidationException.class, () -> ProductImageStore.validate(dir.resolve("missing.jpg")));
        assertDoesNotThrow(() -> ProductImageStore.validate(file("ok.jpeg", 10)));
        assertDoesNotThrow(() -> ProductImageStore.validate(file("browser-download.jfif", 10)));
    }

    @Test
    @DisplayName("TC-IMG-03 The image path is saved with the product; removing the product deletes the file")
    void removeProductDeletesImage() throws IOException {
        TestFixture f = TestFixture.withProducts(dir);
        f.services.products().setImage("V001", file("carrot.jpg", 100));
        String path = f.reopen().products().getProduct("V001").getImagePath();
        assertEquals("product-images/V001.jpg", path);
        assertTrue(f.services.images().resolve(path).isPresent());
        f.services.products().removeProduct("V001");
        assertTrue(f.services.images().resolve(path).isEmpty());
    }

}
