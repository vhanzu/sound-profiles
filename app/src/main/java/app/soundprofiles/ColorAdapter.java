package app.soundprofiles;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

/** Lists the highlight colors, each with a round sample as it looks in the chosen theme. */
final class ColorAdapter extends ArrayAdapter<String> {

    private final WidgetSettings settings;

    ColorAdapter(Context context, WidgetSettings settings) {
        super(context, android.R.layout.simple_spinner_item,
                context.getResources().getStringArray(R.array.color_names));
        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        this.settings = settings;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return withSample(super.getView(position, convertView, parent), position);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return withSample(super.getDropDownView(position, convertView, parent), position);
    }

    private View withSample(View view, int position) {
        float density = getContext().getResources().getDisplayMetrics().density;
        int size = Math.round(24 * density);
        int[] lightDark = ProfileWidget.highlight(getContext(), position, settings.customColor);

        GradientDrawable sample = new GradientDrawable();
        sample.setShape(GradientDrawable.OVAL);
        if (position == WidgetSettings.COLOR_AUTO
                && settings.style != WidgetSettings.STYLE_BLACK_WHITE) {
            // The style's own three colors
            sample.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            sample.setColors(new int[] {ButtonTones.ofProfile(0).solid,
                    ButtonTones.ofProfile(1).solid, ButtonTones.ofProfile(2).solid});
        } else {
            sample.setColor(lightDark[ProfileWidget.isDark(getContext(), settings) ? 1 : 0]);
        }
        sample.setStroke(Math.round(density), 0xFF808080);
        sample.setBounds(0, 0, size, size);

        TextView text = (TextView) view;
        // Not the "relative" variant: the spinner measures rows before they are attached, when
        // start and end aren't resolved yet, and would leave no room for the sample.
        text.setCompoundDrawables(sample, null, null, null);
        text.setCompoundDrawablePadding(Math.round(12 * density));
        return view;
    }
}
