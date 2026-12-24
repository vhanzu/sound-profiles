# Sound Profiles

An Android home screen widget for switching between **Normal**, **Vibrate** and **Muted**.
Each switch asks for confirmation first, so an accidental tap changes nothing.

Requires Android 8 or newer. The app is in English and Romanian and follows the phone's language;
on Android 13 and newer you can also choose the language in the app.

## Install

1. Download `SoundProfiles.apk` from the [latest release](https://github.com/vhanzu/sound-profiles/releases/latest)
   and open it on the phone. Android may ask you to allow installs from your browser or file manager.
2. Open **Sound Profiles** and tap **Allow access**. Android requires Do Not Disturb access for muting.
3. Tap **Add widget to home screen**.

## Settings

Open the app to change:

- **Theme:** same as phone, light or dark
- **Style:** colorful, black and white, gradient, neon, pastel or glass
- **Color:** automatic (the style's own colors; in black and white, from the wallpaper on
  Android 12 and newer), 12 presets or your own
- **Size** of the icons and text, the widget's **height** within its row, and the
  **background opacity**
- Whether the **title** and **button names** are shown
- **Confirmation:** fingerprint, PIN or a simple dialog. If the phone isn't set up for the
  chosen one, the next simpler one is used. Fingerprint is offered only on
  phones with a sensor and Android 9 or newer.

The settings apply to every Sound Profiles widget on the phone.

## Good to know

- On most phones, Muted also turns on Do Not Disturb, and leaving it turns Do Not Disturb off.
  Alarms and your Do Not Disturb exceptions can still make sound.
- The confirmation prevents accidental changes; it is not a lock. The volume keys and quick
  settings still work, and the widget updates to match them.

## Build

The project is plain Java with no libraries and no Gradle. On Windows you need the Android SDK
(platform 36 and build-tools 36.0.0) and a JDK; it is built with JDK 21.

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1            # creates SoundProfiles.apk
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Install   # also installs it on the connected phone
```

The script looks in the usual SDK and JDK folders; set `ANDROID_HOME` and `JAVA_HOME` if yours
are elsewhere. The first build creates a signing key, `debug.keystore`. Keep it: Android only
installs an update signed with the same key. For the same reason, your own build won't install
over the released APK.
