package app.soundprofiles;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.SeekBar;

import java.util.function.IntConsumer;

/** Dialog for mixing a color from hue, saturation and brightness sliders. */
final class ColorPicker {

    private static final int[] RAINBOW = {Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN,
            Color.BLUE, Color.MAGENTA, Color.RED};

    private final SeekBar hue;
    private final SeekBar saturation;
    private final SeekBar brightness;
    private final GradientDrawable sample;
    private final GradientDrawable saturationTrack;
    private final GradientDrawable brightnessTrack;

    static void show(Activity activity, int color, IntConsumer onPicked) {
        View view = activity.getLayoutInflater().inflate(R.layout.color_picker, null);
        ColorPicker picker = new ColorPicker(view, color);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.choose_color)
                .setView(view)
                .setPositiveButton(android.R.string.ok,
                        (dialog, which) -> onPicked.accept(picker.color()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private ColorPicker(View view, int color) {
        float radius = 12 * view.getResources().getDisplayMetrics().density;
        hue = view.findViewById(R.id.hue);
        saturation = view.findViewById(R.id.saturation);
        brightness = view.findViewById(R.id.brightness);

        sample = track(radius);
        view.findViewById(R.id.sample).setBackground(sample);
        GradientDrawable hueTrack = track(radius);
        hueTrack.setColors(RAINBOW);
        hue.setProgressDrawable(hueTrack);
        saturationTrack = track(radius);
        saturation.setProgressDrawable(saturationTrack);
        brightnessTrack = track(radius);
        brightness.setProgressDrawable(brightnessTrack);

        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hue.setProgress(Math.round(hsv[0]));
        saturation.setProgress(Math.round(hsv[1] * 100));
        brightness.setProgress(Math.round(hsv[2] * 100));
        refresh();

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                refresh();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        };
        hue.setOnSeekBarChangeListener(listener);
        saturation.setOnSeekBarChangeListener(listener);
        brightness.setOnSeekBarChangeListener(listener);
    }

    private static GradientDrawable track(float radius) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, null);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int color() {
        return hsv(saturation.getProgress() / 100f, brightness.getProgress() / 100f);
    }

    private int hsv(float s, float v) {
        return Color.HSVToColor(new float[] {hue.getProgress(), s, v});
    }

    /** Shows the mixed color, and on each track what moving its slider would give. */
    private void refresh() {
        float s = saturation.getProgress() / 100f;
        float v = brightness.getProgress() / 100f;
        sample.setColor(color());
        saturationTrack.setColors(new int[] {hsv(0, v), hsv(1, v)});
        brightnessTrack.setColors(new int[] {hsv(s, 0), hsv(s, 1)});
    }
}
