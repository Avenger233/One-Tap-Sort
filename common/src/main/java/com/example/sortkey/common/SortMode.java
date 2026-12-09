package com.example.sortkey.common;

import java.util.Locale;

/** User-selectable ordering rules for inventory sorting. */
public enum SortMode {
    NAME("name"),
    NAME_DESC("name_desc"),
    ITEM_ID("item_id"),
    COUNT("count");

    private final String id;

    SortMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static SortMode parse(String value) {
        if (value != null) {
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            for (SortMode mode : values()) {
                if (mode.id.equals(normalized)) return mode;
            }
        }
        return NAME;
    }

    public int compare(SortKey left, SortKey right) {
        if (left.empty() != right.empty()) return left.empty() ? 1 : -1;
        if (left.empty()) return 0;

        int result = switch (this) {
            case NAME -> left.displayName().compareTo(right.displayName());
            case NAME_DESC -> right.displayName().compareTo(left.displayName());
            case ITEM_ID -> left.itemId().compareTo(right.itemId());
            case COUNT -> Integer.compare(right.count(), left.count());
        };
        if (result != 0) return result;

        result = left.displayName().compareTo(right.displayName());
        return result != 0 ? result : left.itemId().compareTo(right.itemId());
    }
}
