package com.freshmart.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Merge sort: stable, O(n log n). */
public final class MergeSort {
    private MergeSort() { }

    public static <T> List<T> sort(List<T> items, Comparator<? super T> comparator) {
        if (items.size() <= 1) return new ArrayList<>(items);
        int middle = items.size() / 2;
        List<T> left = sort(items.subList(0, middle), comparator);
        List<T> right = sort(items.subList(middle, items.size()), comparator);
        return merge(left, right, comparator);
    }

    private static <T> List<T> merge(List<T> left, List<T> right, Comparator<? super T> comparator) {
        List<T> merged = new ArrayList<>(left.size() + right.size());
        int i = 0, j = 0;
        while (i < left.size() && j < right.size()) {
            // <= keeps equal items in order (stable)
            if (comparator.compare(left.get(i), right.get(j)) <= 0) merged.add(left.get(i++));
            else merged.add(right.get(j++));
        }
        while (i < left.size()) merged.add(left.get(i++));
        while (j < right.size()) merged.add(right.get(j++));
        return merged;
    }
}
