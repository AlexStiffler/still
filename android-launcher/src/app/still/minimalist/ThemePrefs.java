package app.still.minimalist;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Persists user preferences for the Still minimalist dark theme.
 */
public final class ThemePrefs {
    private static final String PREFS_NAME = "still_theme_prefs";

    public static final int SURFACE_OLED = 0;
    public static final int SURFACE_GRAPHITE = 1;
    public static final int SURFACE_OBSIDIAN = 2;

    public static final int ACCENT_BONE = 0;
    public static final int ACCENT_SAGE = 1;
    public static final int ACCENT_AMBER = 2;
    public static final int ACCENT_SLATE = 3;

    private static final String KEY_SURFACE = "surface";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_24H = "use_24h";
    private static final String KEY_SECONDS = "show_seconds";
    private static final String KEY_BATTERY = "show_battery";
    private static final String KEY_ALARM = "show_alarm";
    private static final String KEY_NETWORK = "show_network";
    private static final String KEY_NOTE_VISIBLE = "show_note";
    private static final String KEY_NOTE_TEXT = "note_text";
    private static final String KEY_CENTERED = "centered_layout";
    private static final String KEY_FAVORITES = "favorite_packages";

    private final SharedPreferences prefs;

    public ThemePrefs(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getSurface() {
        return prefs.getInt(KEY_SURFACE, SURFACE_OLED);
    }

    public void setSurface(int value) {
        prefs.edit().putInt(KEY_SURFACE, value).apply();
    }

    public int getAccent() {
        return prefs.getInt(KEY_ACCENT, ACCENT_BONE);
    }

    public void setAccent(int value) {
        prefs.edit().putInt(KEY_ACCENT, value).apply();
    }

    public boolean isUse24h() {
        return prefs.getBoolean(KEY_24H, false);
    }

    public void setUse24h(boolean value) {
        prefs.edit().putBoolean(KEY_24H, value).apply();
    }

    public boolean isShowSeconds() {
        return prefs.getBoolean(KEY_SECONDS, false);
    }

    public void setShowSeconds(boolean value) {
        prefs.edit().putBoolean(KEY_SECONDS, value).apply();
    }

    public boolean isShowBattery() {
        return prefs.getBoolean(KEY_BATTERY, true);
    }

    public void setShowBattery(boolean value) {
        prefs.edit().putBoolean(KEY_BATTERY, value).apply();
    }

    public boolean isShowAlarm() {
        return prefs.getBoolean(KEY_ALARM, true);
    }

    public void setShowAlarm(boolean value) {
        prefs.edit().putBoolean(KEY_ALARM, value).apply();
    }

    public boolean isShowNetwork() {
        return prefs.getBoolean(KEY_NETWORK, true);
    }

    public void setShowNetwork(boolean value) {
        prefs.edit().putBoolean(KEY_NETWORK, value).apply();
    }

    public boolean isShowNote() {
        return prefs.getBoolean(KEY_NOTE_VISIBLE, true);
    }

    public void setShowNote(boolean value) {
        prefs.edit().putBoolean(KEY_NOTE_VISIBLE, value).apply();
    }

    public String getNoteText() {
        return prefs.getString(KEY_NOTE_TEXT, "Stay present.");
    }

    public void setNoteText(String text) {
        prefs.edit().putString(KEY_NOTE_TEXT, text == null ? "" : text.trim()).apply();
    }

    public boolean isCentered() {
        return prefs.getBoolean(KEY_CENTERED, false);
    }

    public void setCentered(boolean value) {
        prefs.edit().putBoolean(KEY_CENTERED, value).apply();
    }

    public Set<String> getFavorites() {
        Set<String> stored = prefs.getStringSet(KEY_FAVORITES, null);
        if (stored == null) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(stored);
    }

    public void setFavorites(Set<String> packages) {
        prefs.edit().putStringSet(KEY_FAVORITES, new LinkedHashSet<>(packages)).apply();
    }

    public boolean hasStoredFavorites() {
        return prefs.contains(KEY_FAVORITES);
    }

    public int getBackgroundColor() {
        switch (getSurface()) {
            case SURFACE_GRAPHITE:
                return Color.parseColor("#0B0B0C");
            case SURFACE_OBSIDIAN:
                return Color.parseColor("#0D0C0A");
            default:
                return Color.parseColor("#000000");
        }
    }

    public int getBorderColor() {
        switch (getSurface()) {
            case SURFACE_GRAPHITE:
                return Color.parseColor("#2B2B30");
            case SURFACE_OBSIDIAN:
                return Color.parseColor("#302C27");
            default:
                return Color.parseColor("#222225");
        }
    }

    public int getAccentColor() {
        switch (getAccent()) {
            case ACCENT_SAGE:
                return Color.parseColor("#A7B8A8");
            case ACCENT_AMBER:
                return Color.parseColor("#D4A574");
            case ACCENT_SLATE:
                return Color.parseColor("#9BB0C1");
            default:
                return Color.parseColor("#F4F4F0");
        }
    }

    public String getSurfaceName() {
        switch (getSurface()) {
            case SURFACE_GRAPHITE:
                return "Matte Graphite";
            case SURFACE_OBSIDIAN:
                return "Warm Obsidian";
            default:
                return "OLED Black";
        }
    }

    public String getAccentName() {
        switch (getAccent()) {
            case ACCENT_SAGE:
                return "Sage Mist";
            case ACCENT_AMBER:
                return "Warm Amber";
            case ACCENT_SLATE:
                return "Cool Slate";
            default:
                return "Bone White";
        }
    }

    public static String[] getDefaultFavoriteCandidates() {
        return new String[]{
                "com.google.android.dialer",
                "com.android.dialer",
                "com.google.android.apps.messaging",
                "com.android.mms",
                "com.google.android.GoogleCamera",
                "com.android.camera",
                "com.google.android.deskclock",
                "com.android.deskclock",
                "com.google.android.calendar",
                "com.android.settings"
        };
    }

    public static Set<String> emptySet() {
        return new LinkedHashSet<>(Arrays.asList(new String[0]));
    }
}
