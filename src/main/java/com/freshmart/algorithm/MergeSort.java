package com.freshmart.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Top-down merge sort, written by hand rather than calling List.sort, so the algorithm is visible.
 *
 * Why merge sort: it is O(n log n) in the best, average and worst case (quick sort degrades to
 * O(n^2) on already-sorted input, which is common for catalogue data), and it is stable, so
 * products with equal prices keep their previous relative order when the user re-sorts.
 * Cost: O(n) extra memory for the temporary lists.
 */
public final class MergeSort {
    private MergeSort() { }

    /** Returns a new sorted list; the input list is not modified. */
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
            // "<= 0" takes from the left first on ties, which is what makes the sort stable.
            if (comparator.compare(left.get(i), right.get(j)) <= 0) merged.add(left.get(i++));
            else merged.add(right.get(j++));
        }
        while (i < left.size()) merged.add(left.get(i++));
        while (j < right.size()) merged.add(right.get(j++));
        return merged;
    }
}
