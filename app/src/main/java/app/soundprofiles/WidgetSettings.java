package app.soundprofiles;

import android.content.Context;
import android.content.SharedPreferences;

/** Appearance and confirmation chosen by the user, shared by all placed widgets. */
final class WidgetSettings {

    // Values are positions in the matching string arrays.
    static final int THEME_AUTO = 0;
    static final int THEME_LIGHT = 1;
    static final int THEME_DARK = 2;

    static final int STYLE_COLORFUL = 0;
    static final int STYLE_BLACK_WHITE = 1;
    static final int STYLE_GRADIENT = 2;
    static final int STYLE_NEON = 3;
    static final int STYLE_PASTEL = 4;
    static final int STYLE_GLASS = 5;

    static final int COLOR_AUTO = 0;
    static final int COLOR_CUSTOM = 13; // last entry

    static final int SIZE_MEDIUM = 1;

    static final int CONFIRM_FINGERPRINT = 0;
    static final int CONFIRM_PIN = 1;
    static final int CONFIRM_DIALOG = 2;

    int theme;
    int style;
    int color; // for all buttons; automatic leaves it to the style
    int customColor;
    int size;
    int height; // visible part, in percent of the space the launcher gives
    int opacity; // background, in percent
    boolean showHeader;
    boolean showLabels;
    int confirm;

    static WidgetSettings load(Context context) {
        SharedPreferences prefs = prefs(context);
        WidgetSettings settings = new WidgetSettings();
        settings.theme = prefs.getInt("theme", THEME_AUTO);
        settings.style = prefs.getInt("style", STYLE_COLORFUL);
        // Until 1.12 "color" was only for black and white; don't recolor other styles with it.
        settings.color = prefs.getInt("button_color", settings.style == STYLE_BLACK_WHITE
                ? prefs.getInt("color", COLOR_AUTO) : COLOR_AUTO);
        settings.customColor = prefs.getInt("custom_color", 0xFF7FA6FF);
        settings.size = prefs.getInt("size", SIZE_MEDIUM);
        settings.height = prefs.getInt("height", 80);
        settings.opacity = prefs.getInt("opacity", 100);
        settings.showHeader = prefs.getBoolean("header", true);
        settings.showLabels = prefs.getBoolean("labels", true);
        settings.confirm = prefs.getInt("confirm", CONFIRM_FINGERPRINT);
        return settings;
    }

    void save(Context context) {
        prefs(context).edit()
                .putInt("theme", theme)
                .putInt("style", style)
                .putInt("button_color", color)
                .putInt("custom_color", customColor)
                .putInt("size", size)
                .putInt("height", height)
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
