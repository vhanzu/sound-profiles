package app.soundprofiles;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.util.function.IntConsumer;

/**
 * Widget appearance with a live preview and the confirmation to ask for, plus the access muting needs. Launchers also open
 * this as the widget's own settings screen.
 */
public class MainActivity extends Activity {

    private WidgetSettings settings;
    private ColorAdapter colors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        settings = WidgetSettings.load(this);

        findViewById(R.id.grant_access).setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        setUpPlacementButtons();

        bindSpinner(R.id.theme, settings.theme, value -> settings.theme = value);
        colors = new ColorAdapter(this, settings);
        ((Spinner) findViewById(R.id.color)).setAdapter(colors);
        bindSpinner(R.id.color, settings.color, value -> {
            boolean changed = value != settings.color;
            settings.color = value;
            if (changed && value == WidgetSettings.COLOR_CUSTOM) {
                pickColor();
            }
        });
        findViewById(R.id.choose_color).setOnClickListener(v -> pickColor());
        bindSpinner(R.id.size, settings.size, value -> settings.size = value);
        bindSpinner(R.id.confirm, settings.confirm, value -> settings.confirm = value);
        bindOpacity();

        Switch header = findViewById(R.id.show_header);
        header.setChecked(settings.showHeader);
        header.setOnCheckedChangeListener((view, checked) -> {
            settings.showHeader = checked;
            onSettingChanged();
        });
        Switch labels = findViewById(R.id.show_labels);
        labels.setChecked(settings.showLabels);
        labels.setOnCheckedChangeListener((view, checked) -> {
            settings.showLabels = checked;
            onSettingChanged();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean granted = ProfileWidget.hasMuteAccess(this);
        findViewById(R.id.access_status).setVisibility(granted ? View.GONE : View.VISIBLE);
        findViewById(R.id.grant_access).setVisibility(granted ? View.GONE : View.VISIBLE);
        showPreview();
    }

    @Override
    protected void onPause() {
        super.onPause();
        ProfileWidget.updateAll(this);
    }

    private void setUpPlacementButtons() {
        int widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        boolean openedByLauncher = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID;
        if (openedByLauncher) {
            // Without an OK result the launcher may discard a widget that is being added.
            setResult(RESULT_OK,
                    new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
        }

        View done = findViewById(R.id.done);
        done.setVisibility(openedByLauncher ? View.VISIBLE : View.GONE);
        done.setOnClickListener(v -> finish());

        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        View addWidget = findViewById(R.id.add_widget);
        addWidget.setVisibility(!openedByLauncher && manager.isRequestPinAppWidgetSupported()
                ? View.VISIBLE : View.GONE);
        addWidget.setOnClickListener(v -> manager.requestPinAppWidget(
                new ComponentName(this, ProfileWidget.class), null, null));
    }

    private void bindSpinner(int viewId, int value, IntConsumer onSelected) {
        Spinner spinner = findViewById(viewId);
        spinner.setSelection(value);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onSelected.accept(position);
                onSettingChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void bindOpacity() {
        SeekBar opacity = findViewById(R.id.opacity);
        showOpacity();
        opacity.setProgress(settings.opacity);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                settings.opacity = progress;
                showOpacity();
                onSettingChanged();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
    }

    private void showOpacity() {
        ((TextView) findViewById(R.id.opacity_label)).setText(
                getString(R.string.setting_opacity, settings.opacity));
    }

    /** Saves and previews; placed widgets are redrawn once, when leaving the screen. */
    private void onSettingChanged() {
        settings.save(this);
        colors.notifyDataSetChanged(); // samples depend on the theme and the custom color
        showPreview();
    }

    private void pickColor() {
        ColorPicker.show(this, settings.customColor, color -> {
            settings.customColor = color;
            onSettingChanged();
        });
    }

    private void showPreview() {
        findViewById(R.id.choose_color).setVisibility(
                settings.color == WidgetSettings.COLOR_CUSTOM ? View.VISIBLE : View.GONE);
        ViewGroup preview = findViewById(R.id.preview);
        preview.removeAllViews();
        preview.addView(ProfileWidget.buildViews(this, settings).apply(this, preview));
    }
}
