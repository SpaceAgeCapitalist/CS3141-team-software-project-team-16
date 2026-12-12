package io.github.spaceage_capitalist;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;



/**
 * user's look choices: the app theme (light/dark) and the color of each study space button.
 * Preference is saved in ~/StudyApp/settings.properties so they are still there the next time the app starts
 */
public class AppSettings {

    /**
     * The colors a study space button can have. Tried to keep them soft shades so the dark button text stays readable.
     * The "swatch" color is shown in the right-click menu. The button itself is colored by the matching
     * style class in app.css, its important to keep the two in sync if a color is ever changed
     */
    public enum SpaceColor {
        BLUE("Blue", "#bbdefb"),
        RED("Red", "#ffcdd2"),
        GREEN("Green", "#c8e6c9"),
        YELLOW("Yellow", "#fff9c4"),
        ORANGE("Orange", "#ffe0b2");

        private final String label;
        private final String swatch;

        SpaceColor(String label, String swatch) {
            this.label = label;
            this.swatch = swatch;
        }

        public String getLabel() { return label; }
        public String getSwatch() { return swatch; }

        /** The CSS class in app.css, e.g. "space-blue". */
        public String getStyleClass() { return "space-" + name().toLowerCase(); }
    }

    
    private static final String THEME_KEY = "theme";
    private static final String COLOR_PREFIX = "color.";

    private static final Path FILE =
            Paths.get(System.getProperty("user.home"), "StudyApp", "settings.properties");

    private static final Properties props = new Properties();
    static {
        load();
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            props.load(r);
        } catch (IOException | IllegalArgumentException e) {
            // A missing or damaged settings file wont stop the app. Starts with the defaults
            props.clear();
        }
    }


    /** Writes through a temp file so a crash can't leave a half-written settings file. */
    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Path temp = FILE.resolveSibling("settings.properties.tmp");
            try (Writer w = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                props.store(w, "Study App settings");
            }
            Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not save settings: " + e.getMessage());
        }
    }

    public static boolean isDarkTheme() {
        return "dark".equals(props.getProperty(THEME_KEY));
    }

    public static void setDarkTheme(boolean dark) {
        props.setProperty(THEME_KEY, dark ? "dark" : "light");
        save();
    }

    // The color chosen for a study space (null if it uses the default button)
    public static SpaceColor getSpaceColor(String space) {
        String value = props.getProperty(COLOR_PREFIX + space);
        if (value == null) return null;
        try {
            return SpaceColor.valueOf(value);
        } catch (IllegalArgumentException e) {
            return null; // an unknown value in the file is treated as "no color"
        }
    }

    /** Pass null to go back to the default button color. */
    public static void setSpaceColor(String space, SpaceColor color) {
        if (color == null) {
            props.remove(COLOR_PREFIX + space);
        } else {
            props.setProperty(COLOR_PREFIX + space, color.name());
        }
        save();
    }

    //Keep a spaces color when the space is renamed
    public static void renameSpace(String oldName, String newName) {
        SpaceColor color = getSpaceColor(oldName);
        if (color == null) return;
        props.remove(COLOR_PREFIX + oldName);
        props.setProperty(COLOR_PREFIX + newName, color.name());
        save();
    }
}