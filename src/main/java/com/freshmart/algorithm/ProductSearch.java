package com.freshmart.algorithm;

import com.freshmart.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProductSearch {
    private ProductSearch() { }

    /** Linear search by name, ignoring case. O(n). */
    public static List<Product> linearSearchByName(List<Product> products, String keyword) {
        String needle = keyword.trim().toLowerCase(Locale.ROOT);
        List<Product> matches = new ArrayList<>();
        for (Product product : products) {
            if (product.getName().toLowerCase(Locale.ROOT).contains(needle)) {
                matches.add(product);
            }
        }
        return matches;
    }

    /** Binary search for IDs starting with the prefix. The list must be sorted by ID. */
    public static List<Product> binarySearchByIdPrefix(List<Product> sortedById, String prefix) {
        String key = prefix.trim().toUpperCase(Locale.ROOT);
        int low = 0;
        int high = sortedById.size();
        while (low < high) {
            int mid = (low + high) >>> 1; // avoids int overflow
            if (sortedById.get(mid).getProductId().compareTo(key) < 0) low = mid + 1;
            else high = mid;
        }
        List<Product> matches = new ArrayList<>();
        for (int i = low; i < sortedById.size() && sortedById.get(i).getProductId().startsWith(key); i++) {
            matches.add(sortedById.get(i));
        }
        return matches;
    }
}
