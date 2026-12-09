package com.example.sortkey.common;

import java.util.Comparator;
import java.util.List;

/** Dependency-free smoke tests; run with ./gradlew :common:smokeTest. */
public final class SortPlannerSelfTest {
    private SortPlannerSelfTest() {}

    public static void main(String[] args) {
        check(List.of(), List.of());
        check(List.of("a"), List.of("a"));
        check(List.of("c", "a", "b"), List.of("a", "b", "c"));
        check(List.of("same", "same", "a"), List.of("a", "same", "same"));
        check(List.of("z", "", "b", ""), List.of("", "", "b", "z"));
        checkEmptyKeys();
        checkSortModes();
        System.out.println("SortPlanner smoke tests passed.");
    }

    private static void check(List<String> input, List<String> expected) {
        var swaps = SortPlanner.plan(input, Comparator.naturalOrder());
        var actual = SortPlanner.apply(input, swaps);
        if (!actual.equals(expected)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private static void checkEmptyKeys() {
        List<SortKey> input = List.of(
                new SortKey(true, "", ""),
                new SortKey(false, "zombie", "minecraft:zombie_spawn_egg"),
                new SortKey(false, "apple", "minecraft:apple"));
        var actual = SortPlanner.apply(input, SortPlanner.plan(input, SortKey::compareTo));
        if (!actual.equals(List.of(input.get(2), input.get(1), input.get(0)))) {
            throw new AssertionError("Expected non-empty stacks first and empty slot last, got " + actual);
        }
    }

    private static void checkSortModes() {
        List<SortKey> input = List.of(
                new SortKey(false, "apple", "minecraft:z_apple", 64),
                new SortKey(false, "banana", "minecraft:b_banana", 2),
                new SortKey(false, "carrot", "minecraft:a_carrot", 10),
                SortKey.emptySlot());
        checkMode(input, SortMode.NAME, List.of("minecraft:z_apple", "minecraft:b_banana", "minecraft:a_carrot", ""));
        checkMode(input, SortMode.NAME_DESC, List.of("minecraft:a_carrot", "minecraft:b_banana", "minecraft:z_apple", ""));
        checkMode(input, SortMode.ITEM_ID, List.of("minecraft:a_carrot", "minecraft:b_banana", "minecraft:z_apple", ""));
        checkMode(input, SortMode.COUNT, List.of("minecraft:z_apple", "minecraft:a_carrot", "minecraft:b_banana", ""));
        if (SortMode.parse("invalid") != SortMode.NAME || SortMode.parse("ITEM_ID") != SortMode.ITEM_ID) {
            throw new AssertionError("Sort mode parsing did not fall back/normalize correctly");
        }
    }

    private static void checkMode(List<SortKey> input, SortMode mode, List<String> expectedIds) {
        List<SortKey> sorted = SortPlanner.apply(input, SortPlanner.plan(input, mode::compare));
        List<String> actualIds = sorted.stream().map(key -> key.empty() ? "" : key.itemId()).toList();
        if (!actualIds.equals(expectedIds)) {
            throw new AssertionError("Unexpected " + mode.id() + " order: " + actualIds);
        }
    }

}
