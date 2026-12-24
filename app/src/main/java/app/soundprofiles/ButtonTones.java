package app.soundprofiles;

import android.graphics.Color;

/** The shades of one button's color that the styles draw with. */
final class ButtonTones {

    /** Highest luminance on which white text still has a contrast of 4.5. */
    private static final float MAX_LUMINANCE_UNDER_WHITE = 0.18f;

    // The styles' own colors: green for normal, orange for vibrate, red for muted
    private static final ButtonTones[] PROFILES = {
            new ButtonTones(0xFF188038, 0xFF81C995, 0xFF39FF9E, 0xFFD3F0DB, 0xFF7FD69B),
            new ButtonTones(0xFFB85000, 0xFFFCAD70, 0xFFFFB020, 0xFFFFE3C8, 0xFFFFB570),
            new ButtonTones(0xFFC5221F, 0xFFF28B82, 0xFFFF4D8D, 0xFFFFD6DF, 0xFFFF93AC),
    };

    final int solid; // dark enough for white text
    final int light; // readable on a dark background
    final int neon;
    final int pastel;
    final int strongPastel;

    private ButtonTones(int solid, int light, int neon, int pastel, int strongPastel) {
        this.solid = solid;
        this.light = light;
        this.neon = neon;
        this.pastel = pastel;
        this.strongPastel = strongPastel;
    }

    static ButtonTones ofProfile(int button) {
        return PROFILES[button];
    }

    /** Shades with the hue of a color the user chose. */
    static ButtonTones of(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        float hue = hsv[0];
        float saturation = hsv[1];

        float value = 0.85f;
        int solid = shade(hue, saturation * 1.2f, value);
        while (Color.luminance(solid) > MAX_LUMINANCE_UNDER_WHITE) {
            value -= 0.05f;
            solid = shade(hue, saturation * 1.2f, value);
        }
        return new ButtonTones(solid,
                shade(hue, saturation * 0.6f, 0.95f),
                shade(hue, saturation * 1.3f, 1),
                shade(hue, saturation * 0.25f, 1),
                shade(hue, saturation * 0.65f, 1));
    }

    private static int shade(float hue, float saturation, float value) {
        return Color.HSVToColor(new float[] {hue, Math.min(1, saturation), value});
    }
}
