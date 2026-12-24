package app.soundprofiles;

import android.graphics.Color;

/**
 * How one widget button is drawn in the chosen style. Colors are {light theme, dark theme}
 * pairs; buttons are numbered normal, vibrate, muted.
 */
final class ButtonLook {

    /** Tint that leaves a drawable's own colors as they are. */
    private static final int[] UNTINTED = {Color.TRANSPARENT, Color.TRANSPARENT};
    private static final int[] WHITE = same(Color.WHITE);
    private static final int[] INK = same(0xFF1F2430);

    private static final int[] GRADIENTS = {R.drawable.gradient_normal,
            R.drawable.gradient_vibrate, R.drawable.gradient_muted};

    final int shape;
    final int[] fill;
    final int alpha; // of the shape, up to 255
    final int[] icon;

    private ButtonLook(int shape, int[] fill, int alpha, int[] icon) {
        this.shape = shape;
        this.fill = fill;
        this.alpha = alpha;
        this.icon = icon;
    }

    /**
     * @param chosenColor   color for all buttons, or null for the style's own ones
     * @param content       text color on the widget background
     * @param highlight     active button in the black and white style
     * @param onHighlight   text color on that highlight
     */
    static ButtonLook of(int style, int button, boolean active, Integer chosenColor,
            int[] content, int[] highlight, int[] onHighlight) {
        ButtonTones tones = chosenColor == null
                ? ButtonTones.ofProfile(button) : ButtonTones.of(chosenColor);
        int[] onBackground = {tones.solid, tones.light};
        switch (style) {
            case WidgetSettings.STYLE_BLACK_WHITE:
                return active
                        ? new ButtonLook(R.drawable.button_shape, highlight, 255, onHighlight)
                        : new ButtonLook(R.drawable.button_shape, highlight, 0, content);
            case WidgetSettings.STYLE_GRADIENT:
                int gradient = chosenColor == null
                        ? GRADIENTS[button] : R.drawable.gradient_tinted;
                int[] tint = chosenColor == null ? UNTINTED : same(tones.solid);
                return active
                        ? new ButtonLook(gradient, tint, 255, WHITE)
                        : new ButtonLook(gradient, tint, 70, onBackground);
            case WidgetSettings.STYLE_NEON:
                int[] neon = same(tones.neon);
                return active
                        ? new ButtonLook(R.drawable.neon_active, neon, 255, WHITE)
                        : new ButtonLook(R.drawable.neon_idle, neon, 150, neon);
            case WidgetSettings.STYLE_PASTEL:
                return new ButtonLook(R.drawable.button_shape,
                        same(active ? tones.strongPastel : tones.pastel), 255, INK);
            case WidgetSettings.STYLE_GLASS:
                return active
                        ? new ButtonLook(R.drawable.glass_active,
                                chosenColor == null ? UNTINTED : same(tones.strongPastel), 255,
                                INK)
                        : new ButtonLook(R.drawable.glass_idle, UNTINTED, 255, content);
            default: // colorful
                return active
                        ? new ButtonLook(R.drawable.button_shape, same(tones.solid), 255,
                                WHITE)
                        : new ButtonLook(R.drawable.button_shape, onBackground, 45,
                                onBackground);
        }
    }

    private static int[] same(int color) {
        return new int[] {color, color};
    }
}
