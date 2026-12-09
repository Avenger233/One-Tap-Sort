package com.example.sortkey.common;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Pure, loader-independent planner that proposes slot swaps only. */
public final class SortPlanner {
    private SortPlanner() {}

    public record Swap(int left, int right) {
        public Swap {
            if (left < 0 || right < 0 || left == right) {
                throw new IllegalArgumentException("A swap needs two different non-negative slots");
            }
        }
    }

    /** Plans an in-place selection sort without mutating the caller's contents. */
    public static <T> List<Swap> plan(List<? extends T> contents, Comparator<? super T> order) {
        Objects.requireNonNull(contents, "contents");
        Objects.requireNonNull(order, "order");
        List<T> simulated = new ArrayList<>(contents);
        List<Swap> swaps = new ArrayList<>();

        for (int target = 0; target < simulated.size(); target++) {
            int best = target;
            for (int candidate = target + 1; candidate < simulated.size(); candidate++) {
                if (order.compare(simulated.get(candidate), simulated.get(best)) < 0) best = candidate;
            }
            if (best != target) {
                T value = simulated.get(target);
                simulated.set(target, simulated.get(best));
                simulated.set(best, value);
                swaps.add(new Swap(target, best));
            }
        }
        return List.copyOf(swaps);
    }

    /** Applies a plan to a copy, useful for tests and previews. */
    public static <T> List<T> apply(List<? extends T> contents, List<Swap> swaps) {
        List<T> result = new ArrayList<>(contents);
        for (Swap swap : swaps) {
            if (swap.left() >= result.size() || swap.right() >= result.size()) {
                throw new IllegalArgumentException("Swap index is outside the inventory");
            }
            T value = result.get(swap.left());
            result.set(swap.left(), result.get(swap.right()));
            result.set(swap.right(), value);
        }
        return List.copyOf(result);
    }
}
