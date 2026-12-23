package app.soundprofiles;

import android.content.Context;
import android.content.SharedPreferences;

/** Appearance and confirmation chosen by the user, shared by all placed widgets. */
final class WidgetSettings {

    // Values are positions in the matching string arrays.
    static final int THEME_AUTO = 0;
    static final int THEME_LIGHT = 1;
    static final int THEME_DARK = 2;

    static final int COLOR_AUTO = 0;
    static final int COLOR_CUSTOM = 13; // last entry

    static final int SIZE_MEDIUM = 1;

    static final int CONFIRM_FINGERPRINT = 0;
    static final int CONFIRM_PIN = 1;
    static final int CONFIRM_DIALOG = 2;

    int theme;
    int color;
    int customColor;
    int size;
    int opacity; // background, in percent
    boolean showHeader;
    boolean showLabels;
    int confirm;

    static WidgetSettings load(Context context) {
        SharedPreferences prefs = prefs(context);
        WidgetSettings settings = new WidgetSettings();
        settings.theme = prefs.getInt("theme", THEME_AUTO);
        settings.color = prefs.getInt("color", COLOR_AUTO);
        settings.customColor = prefs.getInt("custom_color", 0xFF7FA6FF);
        settings.size = prefs.getInt("size", SIZE_MEDIUM);
        settings.opacity = prefs.getInt("opacity", 100);
        settings.showHeader = prefs.getBoolean("header", true);
        settings.showLabels = prefs.getBoolean("labels", true);
        settings.confirm = prefs.getInt("confirm", CONFIRM_FINGERPRINT);
        return settings;
    }

    void save(Context context) {
        prefs(context).edit()
                .putInt("theme", theme)
                .putInt("color", color)
                .putInt("custom_color", customColor)
                .putInt("size", size)
                .putInt("opacity", opacity)
                .putBoolean("header", showHeader)
                .putBoolean("labels", showLabels)
                .putInt("confirm", confirm)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("widget", Context.MODE_PRIVATE);
    }
}
