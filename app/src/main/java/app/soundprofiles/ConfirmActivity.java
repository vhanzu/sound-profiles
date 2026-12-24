package app.soundprofiles;

import android.annotation.TargetApi;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricManager.Authenticators;
import android.hardware.biometrics.BiometricPrompt;
import android.hardware.fingerprint.FingerprintManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.Toast;

/**
 * Transparent screen that asks for the confirmation chosen in the settings (fingerprint, PIN
 * or a plain question), then switches the sound profile.
 */
public class ConfirmActivity extends Activity {

    private static final String EXTRA_MODE = "mode";
    private static final int REQUEST_PIN = 1;

    private AudioManager audio;
    private int mode;

    static Intent intent(Context context, int mode) {
        return new Intent(context, ConfirmActivity.class)
                // Clear any earlier prompt so its mode can't be applied instead of this one.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_MODE, mode);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        audio = getSystemService(AudioManager.class);
        mode = getIntent().getIntExtra(EXTRA_MODE, AudioManager.RINGER_MODE_NORMAL);

        if (mode == audio.getRingerMode()) {
            ProfileWidget.updateAll(this); // the highlight may have been out of date
            finish();
        } else if (needsMuteAccess()) {
            openSetup();
        } else {
            askConfirmation();
        }
    }

    private void askConfirmation() {
        switch (usableConfirmation(this, WidgetSettings.load(this).confirm)) {
            case WidgetSettings.CONFIRM_FINGERPRINT:
                askFingerprint();
                break;
            case WidgetSettings.CONFIRM_PIN:
                askPin();
                break;
            default:
                showQuestion();
        }
    }

    private void showQuestion() {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.confirm_question, getString(modeLabel())))
                .setPositiveButton(R.string.confirm_switch, (dialog, which) -> applyMode())
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(dialog -> finish())
                .show();
    }

    /**
     * The chosen confirmation, or the next simpler one the phone supports: a fingerprint has
     * to be enrolled, and a PIN needs a screen lock.
     */
    private static int usableConfirmation(Context context, int chosen) {
        if (chosen == WidgetSettings.CONFIRM_FINGERPRINT && hasFingerprint(context)) {
            return WidgetSettings.CONFIRM_FINGERPRINT;
        }
        if (chosen != WidgetSettings.CONFIRM_DIALOG
                && context.getSystemService(KeyguardManager.class).isDeviceSecure()) {
            return WidgetSettings.CONFIRM_PIN;
        }
        return WidgetSettings.CONFIRM_DIALOG;
    }

    /** Whether the phone has a fingerprint sensor and the system prompt for it (Android 9). */
    static boolean supportsFingerprint(Context context) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                && context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_FINGERPRINT);
    }

    /** Whether a fingerprint can be used right now, which also needs one to be enrolled. */
    private static boolean hasFingerprint(Context context) {
        if (!supportsFingerprint(context)) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return context.getSystemService(BiometricManager.class)
                    .canAuthenticate(Authenticators.BIOMETRIC_STRONG)
                    == BiometricManager.BIOMETRIC_SUCCESS;
        }
        FingerprintManager fingerprints = context.getSystemService(FingerprintManager.class);
        return fingerprints != null && fingerprints.hasEnrolledFingerprints();
    }

    @TargetApi(Build.VERSION_CODES.P)
    private void askFingerprint() {
        BiometricPrompt.Builder builder = newPrompt();
        // Offer the screen lock as fallback where Android supports it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                    Authenticators.BIOMETRIC_STRONG | Authenticators.DEVICE_CREDENTIAL);
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            builder.setDeviceCredentialAllowed(true);
        } else {
            builder.setNegativeButton(getString(android.R.string.cancel), getMainExecutor(),
                    (dialog, which) -> finish());
        }
        authenticate(builder);
    }

    private void askPin() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            authenticate(newPrompt().setAllowedAuthenticators(Authenticators.DEVICE_CREDENTIAL));
        } else {
            startActivityForResult(getSystemService(KeyguardManager.class)
                    .createConfirmDeviceCredentialIntent(title(), null), REQUEST_PIN);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_PIN && resultCode == RESULT_OK) {
            applyMode();
        } else {
            finish();
        }
    }

    private String title() {
        return getString(R.string.confirm_title, getString(modeLabel()));
    }

    @TargetApi(Build.VERSION_CODES.P)
    private BiometricPrompt.Builder newPrompt() {
        return new BiometricPrompt.Builder(this).setTitle(title());
    }

    @TargetApi(Build.VERSION_CODES.P)
    private void authenticate(BiometricPrompt.Builder builder) {
        builder.build().authenticate(new CancellationSignal(), getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {
                        applyMode();
                    }

                    @Override
                    public void onAuthenticationError(int code, CharSequence message) {
                        if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                                && code != BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                            Toast.makeText(ConfirmActivity.this, message, Toast.LENGTH_LONG)
                                    .show();
                        }
                        finish();
                    }
                });
    }

    private void applyMode() {
        // Checked again: Do Not Disturb may have been toggled while the prompt was open.
        if (needsMuteAccess()) {
            openSetup();
            return;
        }
        audio.setRingerMode(mode);
        ProfileWidget.updateAll(this);
        finish();
    }

    /** Android requires Do Not Disturb access both to enter and to leave silent mode. */
    private boolean needsMuteAccess() {
        boolean crossesSilent = (mode == AudioManager.RINGER_MODE_SILENT)
                != (audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT);
        return crossesSilent && !ProfileWidget.hasMuteAccess(this);
    }

    private void openSetup() {
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }

    private int modeLabel() {
        switch (mode) {
            case AudioManager.RINGER_MODE_SILENT: return R.string.muted;
            case AudioManager.RINGER_MODE_VIBRATE: return R.string.vibrate;
            default: return R.string.normal;
        }
    }
}
