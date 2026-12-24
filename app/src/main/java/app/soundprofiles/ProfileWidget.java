package app.soundprofiles;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

/** Home screen widget with one button per sound profile; the active one is highlighted. */
public class ProfileWidget extends AppWidgetProvider {

    // Highlight colors as {light theme, dark theme}, in the order of R.array.color_names
    // between its first entry (automatic) and its last (custom).
    private static final int[][] HIGHLIGHTS = {
            {0xFFBFD3FF, 0xFF34508C}, // blue
            {0xFFB5E3BE, 0xFF2A5E38}, // green
            {0xFFFFD0A3, 0xFF7A4715}, // orange
            {0xFFFFC2C7, 0xFF85323B}, // red
            {0xFFDCC8FF, 0xFF563C87}, // purple
            {0xFFD3D6DD, 0xFF4A4E57}, // gray
            {0xFFA8E4DF, 0xFF1D5F5A}, // teal
            {0xFFF7E08A, 0xFF66540F}, // yellow
            {0xFFFFC1E3, 0xFF80315E}, // pink
            {0xFFB3E3FA, 0xFF1C5A78}, // light blue
            {0xFFD8EC9B, 0xFF4D5F18}, // lime
            {0xFFE3CDBD, 0xFF5E4536}, // brown
    };

    private static final int[] NEON_BACKGROUND = {0xFF0D0D16, 0xFF0D0D16};
    private static final int[] NEON_HEADER = {0xFFE4E6F5, 0xFFE4E6F5};
    private static final float GLASS_BACKGROUND = 0.35f; // share of the chosen opacity

    // Indexed by WidgetSettings.size
    private static final int[] TEXT_SP = {10, 12, 14};
    private static final float[] ICON_MARGIN = {0.28f, 0.18f, 0.08f}; // of the icon's space

    static final int ONE_ROW_DP = 92; // typical, for the preview and until the launcher says
    private static final int INSETS_DP = 9; // paddings in profile_widget.xml
    private static final float LINE_HEIGHT = 1.35f; // relative to the text size
    private static final float MAX_TEXT_SHARE = 0.55f; // of the height, the rest is for icons

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        // An app update clears the widget, and Android doesn't always ask for a redraw after it.
        // The texts are fixed when drawn, so a new phone language needs a redraw too.
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())
                || Intent.ACTION_LOCALE_CHANGED.equals(intent.getAction())) {
            redrawIfPlaced(context);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id,
            Bundle options) {
        // Sent on resize, and by the launcher once it has reloaded an updated widget.
        redrawIfPlaced(context);
    }

    private static void redrawIfPlaced(Context context) {
        int[] ids = AppWidgetManager.getInstance(context).getAppWidgetIds(
                new ComponentName(context, ProfileWidget.class));
        if (ids.length > 0) {
            RingerWatchJob.schedule(context);
            updateAll(context);
        }
    }

    @Override
    public void onEnabled(Context context) {
        RingerWatchJob.schedule(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        // Also runs after a reboot, which drops the watch job.
        RingerWatchJob.schedule(context);
        update(context, manager, ids);
    }

    @Override
    public void onDisabled(Context context) {
        RingerWatchJob.cancel(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        update(context, manager, manager.getAppWidgetIds(
                new ComponentName(context, ProfileWidget.class)));
    }

    private static void update(Context context, AppWidgetManager manager, int[] ids) {
        WidgetSettings settings = WidgetSettings.load(context);
        for (int id : ids) {
            int heightDp = manager.getAppWidgetOptions(id)
                    .getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            manager.updateAppWidget(id,
                    buildViews(context, settings, heightDp > 0 ? heightDp : ONE_ROW_DP));
        }
    }

    static boolean hasMuteAccess(Context context) {
        return context.getSystemService(NotificationManager.class)
                .isNotificationPolicyAccessGranted();
    }

    static RemoteViews buildViews(Context context, WidgetSettings settings, int heightDp) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.profile_widget);

        // Launchers don't go below one row, so a lower widget leaves the rest of it empty.
        float density = context.getResources().getDisplayMetrics().density;
        float visibleDp = heightDp * settings.height / 100f;
        int emptyPx = Math.round((heightDp - visibleDp) / 2 * density);
        views.setViewPadding(R.id.root, 0, emptyPx, 0, emptyPx);

        // Shrink the text when it would crowd out the icons.
        float contentDp = visibleDp - INSETS_DP;
        int lines = (settings.showHeader ? 1 : 0) + (settings.showLabels ? 1 : 0);
        float textDp = lines * TEXT_SP[settings.size] * LINE_HEIGHT
                * context.getResources().getConfiguration().fontScale;
        float textScale = Math.min(1, contentDp * MAX_TEXT_SHARE / Math.max(1, textDp));
        float textSp = TEXT_SP[settings.size] * textScale;
        int iconMargin = Math.round((contentDp - textDp * textScale)
                * ICON_MARGIN[settings.size] * density);

        int[] background = {0xFFF3F4F9, 0xFF1E2025};
        int[] content = {0xFF1A1C20, 0xFFE4E6EC};
        if (settings.color == WidgetSettings.COLOR_AUTO
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Colors Android derives from the wallpaper
            background = new int[] {context.getColor(android.R.color.system_neutral1_50),
                    context.getColor(android.R.color.system_neutral1_900)};
            content = new int[] {background[1], background[0]};
        }

        int[] highlight = highlight(context, settings.color, settings.customColor);
        Integer chosenColor = settings.color == WidgetSettings.COLOR_AUTO ? null : highlight[1];
        int[] activeContent = content;
        if (settings.color == WidgetSettings.COLOR_CUSTOM) {
            // The same color serves both themes, so pick whichever text is readable on it.
            int readable = content[Color.luminance(settings.customColor) > 0.2f ? 0 : 1];
            activeContent = new int[] {readable, readable};
        }

        float opacity = settings.opacity / 100f;
        if (settings.style == WidgetSettings.STYLE_NEON) {
            background = NEON_BACKGROUND;
            content = NEON_HEADER;
        } else if (settings.style == WidgetSettings.STYLE_GLASS) {
            opacity *= GLASS_BACKGROUND;
        }

        setColor(context, views, android.R.id.background, "setColorFilter", background, settings);
        views.setInt(android.R.id.background, "setImageAlpha", Math.round(opacity * 255));

        views.setViewVisibility(R.id.header, settings.showHeader ? View.VISIBLE : View.GONE);
        // Set from here: the launcher would use the phone's language, not the app's.
        views.setTextViewText(R.id.header, context.getString(R.string.widget_header));
        views.setTextViewTextSize(R.id.header, TypedValue.COMPLEX_UNIT_SP, textSp);
        setColor(context, views, R.id.header, "setTextColor", content, settings);

        int current = context.getSystemService(AudioManager.class).getRingerMode();
        int[] modes = {AudioManager.RINGER_MODE_NORMAL, AudioManager.RINGER_MODE_VIBRATE,
                AudioManager.RINGER_MODE_SILENT};
        int[] names = {R.string.normal, R.string.vibrate, R.string.muted};
        int[] buttons = {R.id.normal, R.id.vibrate, R.id.muted};
        int[] highlights = {R.id.normal_highlight, R.id.vibrate_highlight, R.id.muted_highlight};
        int[] icons = {R.id.normal_icon, R.id.vibrate_icon, R.id.muted_icon};
        int[] labels = {R.id.normal_label, R.id.vibrate_label, R.id.muted_label};

        for (int i = 0; i < modes.length; i++) {
            boolean active = modes[i] == current;
            ButtonLook look = ButtonLook.of(settings.style, i, active, chosenColor, content,
                    highlight, activeContent);
            views.setImageViewResource(highlights[i], look.shape);
            setColor(context, views, highlights[i], "setColorFilter", look.fill, settings);
            views.setInt(highlights[i], "setImageAlpha", look.alpha);
            views.setViewVisibility(highlights[i], View.VISIBLE);

            setColor(context, views, icons[i], "setColorFilter", look.icon, settings);
            views.setViewPadding(icons[i], 0, iconMargin, 0, iconMargin);

            views.setViewVisibility(labels[i], settings.showLabels ? View.VISIBLE : View.GONE);
            String name = context.getString(names[i]);
            views.setTextViewText(labels[i], name);
            views.setTextViewTextSize(labels[i], TypedValue.COMPLEX_UNIT_SP, textSp);
            setColor(context, views, labels[i], "setTextColor", content, settings);

            views.setContentDescription(buttons[i],
                    active ? context.getString(R.string.active_description, name) : name);
            // The mode doubles as request code so the three intents stay distinct.
            views.setOnClickPendingIntent(buttons[i], PendingIntent.getActivity(context, modes[i],
                    ConfirmActivity.intent(context, modes[i]),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }

        boolean canVibrate = context.getSystemService(Vibrator.class).hasVibrator();
        views.setViewVisibility(R.id.vibrate, canVibrate ? View.VISIBLE : View.GONE);
        return views;
    }

    /** Applies the light or dark variant of a {light, dark} pair, following the chosen theme. */
    private static void setColor(Context context, RemoteViews views, int viewId, String method,
            int[] lightDark, WidgetSettings settings) {
        if (settings.theme == WidgetSettings.THEME_AUTO
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The launcher switches between the two by itself.
            views.setColorInt(viewId, method, lightDark[0], lightDark[1]);
            return;
        }
        views.setInt(viewId, method, lightDark[isDark(context, settings) ? 1 : 0]);
    }

    static boolean isDark(Context context, WidgetSettings settings) {
        if (settings.theme != WidgetSettings.THEME_AUTO) {
            return settings.theme == WidgetSettings.THEME_DARK;
        }
        int night = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    /** The {light theme, dark theme} pair for an entry of R.array.color_names. */
    static int[] highlight(Context context, int color, int customColor) {
        if (color == WidgetSettings.COLOR_CUSTOM) {
            return new int[] {customColor, customColor};
        }
        if (color == WidgetSettings.COLOR_AUTO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                return new int[] {context.getColor(android.R.color.system_accent1_200),
                        context.getColor(android.R.color.system_accent1_700)};
            }
            return HIGHLIGHTS[0];
        }
        return HIGHLIGHTS[color - 1];
    }
}
