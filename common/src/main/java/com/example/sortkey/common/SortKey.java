package com.example.sortkey.common;

import java.util.Locale;
import java.util.Objects;

/** Stable sort key for a stack. Empty slots always compare after occupied slots. */
public record SortKey(boolean empty, String displayName, String itemId, int count) implements Comparable<SortKey> {
    public SortKey {
        displayName = Objects.requireNonNull(displayName, "displayName").toLowerCase(Locale.ROOT);
        itemId = Objects.requireNonNull(itemId, "itemId");
        if (count < 0) throw new IllegalArgumentException("count cannot be negative");
    }

    public SortKey(boolean empty, String displayName, String itemId) {
        this(empty, displayName, itemId, 0);
    }

    public static SortKey emptySlot() {
        return new SortKey(true, "", "", 0);
    }

    @Override
    public int compareTo(SortKey other) {
        return SortMode.NAME.compare(this, other);
    }
}
