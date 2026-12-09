package com.example.sortkey.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Loads the lightweight per-game sort configuration, creating defaults on first use. */
public final class SortConfig {
    private static final String FILE_NAME = "sortkey.properties";
    private static final String DEFAULTS = "# Sort order: name, name_desc, item_id, or count\n"
            + "sortMode=name\n";

    private SortConfig() {}

    public static SortMode load(Path gameDirectory) {
        Path file = gameDirectory.resolve("config").resolve(FILE_NAME);
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, DEFAULTS);
            }
            Properties properties = new Properties();
            try (var reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            }
            return SortMode.parse(properties.getProperty("sortMode", "name"));
        } catch (IOException ignored) {
            return SortMode.NAME;
        }
    }

    public static void save(Path gameDirectory, SortMode mode) {
        Path file = gameDirectory.resolve("config").resolve(FILE_NAME);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "# Sort order: name, name_desc, item_id, or count\nsortMode="
                    + mode.id() + "\n");
        } catch (IOException ignored) {
            // Keep the in-memory selection usable for this session if config storage is unavailable.
        }
    }
}
