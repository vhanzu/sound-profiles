package app.soundprofiles;

import android.app.Activity;
import android.app.LocaleManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.LocaleList;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Widget appearance with a live preview and the confirmation to ask for, plus the access muting needs. Launchers also open
 * this as the widget's own settings screen.
 */
public class MainActivity extends Activity {

    // In the order of R.array.language_names; empty follows the phone
    private static final List<String> LANGUAGES = Arrays.asList("", "en", "ro");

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
        bindSpinner(R.id.style, settings.style, value -> settings.style = value);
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
        bindConfirmation();
        bindLanguage();
        bindPercent(R.id.height, R.id.height_label, R.string.setting_height, settings.height,
                value -> settings.height = value);
        bindPercent(R.id.opacity, R.id.opacity_label, R.string.setting_opacity, settings.opacity,
                value -> settings.opacity = value);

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

    private void bindConfirmation() {
        String[] names = getResources().getStringArray(R.array.confirm_names);
        // Fingerprint comes first; without it the list starts at PIN.
        int first = ConfirmActivity.supportsFingerprint(this)
                ? WidgetSettings.CONFIRM_FINGERPRINT : WidgetSettings.CONFIRM_PIN;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                Arrays.copyOfRange(names, first, names.length));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ((Spinner) findViewById(R.id.confirm)).setAdapter(adapter);
        bindSpinner(R.id.confirm, Math.max(settings.confirm, first) - first,
                position -> settings.confirm = position + first);
    }

    /** Android 13 and newer can give one app its own language, and remember it. */
    private void bindLanguage() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            findViewById(R.id.language_row).setVisibility(View.GONE);
            return;
        }
        LocaleManager locales = getSystemService(LocaleManager.class);
        LocaleList chosen = locales.getApplicationLocales();
        int current = chosen.isEmpty()
                ? 0 : Math.max(0, LANGUAGES.indexOf(chosen.get(0).getLanguage()));
        bindSpinner(R.id.language, current, position -> {
            if (position != current) {
                // Restarts this screen in the new language
                locales.setApplicationLocales(
                        LocaleList.forLanguageTags(LANGUAGES.get(position)));
            }
        });
    }

    private void bindPercent(int barId, int labelId, int textId, int value,
            IntConsumer onChanged) {
        TextView label = findViewById(labelId);
        label.setText(getString(textId, value));
        SeekBar bar = findViewById(barId);
        bar.setProgress(value);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(getString(textId, progress));
                onChanged.accept(progress);
                onSettingChanged();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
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
        // Only settings the chosen style uses
        findViewById(R.id.theme_row).setVisibility(
                settings.style == WidgetSettings.STYLE_NEON ? View.GONE : View.VISIBLE);
        findViewById(R.id.choose_color).setVisibility(
                settings.color == WidgetSettings.COLOR_CUSTOM ? View.VISIBLE : View.GONE);
        ViewGroup preview = findViewById(R.id.preview);
        preview.removeAllViews();
        preview.addView(ProfileWidget.buildViews(this, settings, ProfileWidget.ONE_ROW_DP)
                .apply(this, preview));
    }
}
