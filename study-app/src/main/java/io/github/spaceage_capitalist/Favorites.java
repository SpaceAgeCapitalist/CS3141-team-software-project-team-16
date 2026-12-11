package io.github.spaceage_capitalist;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

public class Favorites {
    private static final Path FILE = Paths.get(
            System.getProperty("user.home"), "StudyApp", "favorites.txt");

    public static class Item {
        public final String type;
        public final String space;
        public final String name;

        public Item(String type, String space, String name) {
            this.type = type;
            this.space = space;
            this.name = name;
        }

        public String label() {
            if (type.equals("SPACE")) return "Study Space: " + space;
            if (type.equals("FLASHCARDS")) return "Flashcards: " + name;
            return "File: " + name;
        }
    }

    // Encodes a name so it can be safely stored on one line.
    private static String encode(String text) {
        return Base64.getUrlEncoder().encodeToString(
                text.getBytes(StandardCharsets.UTF_8));
    }

    // Converts a stored name back to its original text.
    private static String decode(String text) {
        return new String(Base64.getUrlDecoder().decode(text),
                StandardCharsets.UTF_8);
    }

    // Builds the line used to identify and save one favorite.
    private static String line(Item item) {
        return item.type + "|" + encode(item.space) + "|" + encode(item.name);
    }

    // Saves an item unless it is already in Favorites.
    public static void add(Item item) throws IOException {
        Files.createDirectories(FILE.getParent());

        String entry = line(item);
        if (Files.exists(FILE) && Files.readAllLines(FILE).contains(entry)) {
            return;
        }

        Files.write(FILE, Collections.singletonList(entry),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    // Reads the saved favorites and skips entries that cannot be decoded.
    public static List<Item> list() throws IOException {
        List<Item> items = new ArrayList<>();
        if (!Files.exists(FILE)) return items;

        for (String entry : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
            String[] parts = entry.split("\\|", -1);
            if (parts.length != 3) continue;

            try {
                items.add(new Item(parts[0], decode(parts[1]), decode(parts[2])));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return items;
    }

    // Checks whether this exact item has already been favorited.
    public static boolean contains(Item item) throws IOException {
        return Files.exists(FILE)
                && Files.readAllLines(FILE, StandardCharsets.UTF_8)
                        .contains(line(item));
    }

    // Removes this item from Favorites without deleting the original item.
    public static void remove(Item item) throws IOException {
        if (!Files.exists(FILE)) return;

        List<String> entries = Files.readAllLines(FILE, StandardCharsets.UTF_8);
        entries.removeIf(entry -> entry.equals(line(item)));
        Files.write(FILE, entries, StandardCharsets.UTF_8,
                StandardOpenOption.TRUNCATE_EXISTING);
    }
}