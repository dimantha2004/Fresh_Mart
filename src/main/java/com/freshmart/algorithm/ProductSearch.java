package com.freshmart.algorithm;

import com.freshmart.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hand-written searching algorithms used by the product search screens. */
public final class ProductSearch {
    private ProductSearch() { }

    /**
     * Linear search for products whose name contains the keyword (case-insensitive).
     * O(n): every product must be examined because a keyword can appear anywhere in a name,
     * so no ordering of the list would let us skip elements.
     */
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

    /**
     * Binary search for every product whose ID starts with the given prefix (e.g. "D0" -> D001, D002...).
     * Precondition: {@code sortedById} is sorted by product ID in ascending order.
     *
     * A lower-bound binary search finds the first ID >= prefix in O(log n). Because the list is
     * sorted, all IDs sharing the prefix sit next to each other from that point, so we collect
     * them until the prefix stops matching: O(log n + k) for k matches. A HashMap gives O(1)
     * exact lookups (used by ProductService.findById) but cannot answer prefix queries.
     */
    public static List<Product> binarySearchByIdPrefix(List<Product> sortedById, String prefix) {
        String key = prefix.trim().toUpperCase(Locale.ROOT);
        int low = 0;
        int high = sortedById.size(); // search the half-open range [low, high)
        while (low < high) {
            int mid = (low + high) >>> 1; // unsigned shift avoids int overflow on huge lists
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
