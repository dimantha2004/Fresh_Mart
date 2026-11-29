package com.freshmart.algorithm;

import com.freshmart.model.Category;
import com.freshmart.model.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class AlgorithmTest {

    private static Product product(String id, String name, String price) {
        return new Product(id, name, Category.VEGETABLES, new BigDecimal(price), 20);
    }

    @Test
    @DisplayName("TC-ALG-01 Merge sort matches the JDK sort on 1,000 random numbers")
    void mergeSortRandom() {
        Random random = new Random(42);
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < 1000; i++) numbers.add(random.nextInt(10_000));
        List<Integer> expected = new ArrayList<>(numbers);
        expected.sort(Comparator.naturalOrder());
        assertEquals(expected, MergeSort.sort(numbers, Comparator.naturalOrder()));
    }

    @Test
    @DisplayName("TC-ALG-02 Merge sort handles empty and single-element lists and does not modify the input")
    void mergeSortEdgeCases() {
        assertEquals(List.of(), MergeSort.sort(List.<Integer>of(), Comparator.naturalOrder()));
        assertEquals(List.of(7), MergeSort.sort(List.of(7), Comparator.naturalOrder()));
        List<Integer> input = new ArrayList<>(List.of(3, 1, 2));
        MergeSort.sort(input, Comparator.naturalOrder());
        assertEquals(List.of(3, 1, 2), input);
    }

    @Test
    @DisplayName("TC-ALG-03 Merge sort is stable: equal prices keep their original order")
    void mergeSortStable() {
        List<Product> list = List.of(product("A1", "First", "100"), product("A2", "Second", "50"),
                product("A3", "Third", "100"), product("A4", "Fourth", "50"));
        List<Product> sorted = MergeSort.sort(list, ProductSortOption.PRICE_LOW_HIGH.comparator());
        assertEquals(List.of("A2", "A4", "A1", "A3"), sorted.stream().map(Product::getProductId).toList());
    }

    @Test
    @DisplayName("TC-ALG-04 Binary search finds ID prefixes at the start, middle and end of the sorted list")
    void binarySearchPrefix() {
        List<Product> sorted = List.of(product("D001", "a", "1"), product("D002", "b", "1"), product("F001", "c", "1"),
                product("H001", "d", "1"), product("V001", "e", "1"), product("V002", "f", "1"));
        assertEquals(2, ProductSearch.binarySearchByIdPrefix(sorted, "D").size());
        assertEquals("F001", ProductSearch.binarySearchByIdPrefix(sorted, "f001").get(0).getProductId());
        assertEquals(2, ProductSearch.binarySearchByIdPrefix(sorted, "V00").size());
        assertTrue(ProductSearch.binarySearchByIdPrefix(sorted, "Z").isEmpty());
        assertTrue(ProductSearch.binarySearchByIdPrefix(sorted, "A").isEmpty());
        assertTrue(ProductSearch.binarySearchByIdPrefix(List.of(), "D").isEmpty());
    }

    @Test
    @DisplayName("TC-ALG-05 Linear search returns every product whose name contains the keyword")
    void linearSearch() {
        List<Product> list = List.of(product("A1", "Red Apples", "1"), product("A2", "Green Apples", "1"), product("A3", "Bananas", "1"));
        assertEquals(2, ProductSearch.linearSearchByName(list, "apple").size());
        assertEquals(1, ProductSearch.linearSearchByName(list, "  BANANA ").size());
        assertTrue(ProductSearch.linearSearchByName(list, "mango").isEmpty());
    }
}
