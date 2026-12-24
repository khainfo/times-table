# Times Tables

A kids' times tables practice app (tables 1 to 12).

- The web app is `index.html`. It is served with GitHub Pages and works offline thanks to `sw.js`.
- `android/` is a small Android app that opens the GitHub Pages site. Lesson changes pushed here reach the phone the next time the app opens with internet, with no reinstall needed.

## Install on Android

Download [apk/TimesTables.apk](apk/TimesTables.apk) (also at https://khainfo.github.io/times-table/apk/TimesTables.apk), open it on the phone and allow installs from this source. If Play Protect warns, tap "Install anyway". You only need to install it once; lessons update automatically.

### APK versions

`apk/TimesTables.apk` is always the newest. Each version is also kept with its number in the name. Bump `versionCode` (+1) and `versionName` in `android/AndroidManifest.xml` for every new APK, and sign it with the same key so it installs over the old one.

| File | Version (code) | What changed |
|---|---|---|
| [TimesTables-v2.8.apk](apk/TimesTables-v2.8.apk) | 2.8 (10) | Mandarin (中文) voice: speaks and lists the phone's Chinese voices |
| [TimesTables-v2.7.apk](apk/TimesTables-v2.7.apk) | 2.7 (9) | Download button for new APKs opens the browser; app reports its version |
| [TimesTables-v2.6.apk](apk/TimesTables-v2.6.apk) | 2.6 (8) | Voice picker: lists the phone's voices and speaks with the chosen one |
| [TimesTables-v2.5.apk](apk/TimesTables-v2.5.apk) | 2.5 (7) | Uses the phone's own voice (text-to-speech) for the quiz and the music video |
| [TimesTables-v2.4.apk](apk/TimesTables-v2.4.apk) | 2.4 (6) | First APK that loads lessons from GitHub Pages |

The lessons (`index.html`, `songs.html`) have their own version in `version.json` and update without a new APK.

When you release a new APK, also set `"apk"` in `version.json` to its version so the app shows the download button.
