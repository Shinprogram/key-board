# ShinKeyboard

A privacy-first Vietnamese keyboard (IME) for Android with built-in
sticker creation. No telemetry, no cloud, fully offline.

| | |
|--|--|
| Language | Kotlin 1.9 |
| Min SDK | 26 (Android 8) |
| Target SDK | 34 |
| Architecture | MVVM, modular |
| UI | XML + custom `KeyboardView` (no Compose inside the IME process) |
| Image processing | ML Kit Selfie Segmentation (offline) |
| Storage | `SharedPreferences` + internal storage |

---

## Features

- **Vietnamese typing.** Telex and VNI with full tone-placement rules
  (priority on `ă/â/ê/ô/ơ/ư`, `qu`/`gi` cluster handling, last-tone-wins,
  re-press-tone-to-revert, Telex `z` / VNI `0` to clear tone).
- **Custom keyboard renderer.** Direct canvas drawing for low input
  latency. Configurable height, key radius, border, colors and theme.
- **Emoji panel** with category tabs (Smileys / Objects / Symbols).
- **Clipboard manager** that retains the last 20 copied items locally.
- **Sticker studio.** Pick a photo from the gallery, run on-device
  background removal via ML Kit Selfie Segmentation, save as transparent
  PNG, and send via `InputConnection.commitContent()` (with a share-sheet
  fallback for editors that don't accept image content).
- **Privacy first.** No network code paths. Single permission requested
  (`READ_MEDIA_IMAGES`) used only for the sticker studio.

## Project layout

```
app/src/main/java/com/shinprogram/keyboard/
├── engine/        Vietnamese transform engine (Telex/VNI + tone rules)
├── ime/           InputMethodService + custom KeyboardView + layouts
├── emoji/         Emoji panel and bundled emoji data
├── clipboard/     Clipboard panel (reads system clipboard, persists locally)
├── sticker/       Sticker creator (ML Kit) + grid panel
├── data/          Preferences, clipboard and sticker repositories
└── ui/            Onboarding, Settings, Sticker Studio activities
```

The Vietnamese engine is intentionally pure-Kotlin, no Android types, so
it is unit-testable on the JVM. See
`app/src/test/java/com/shinprogram/keyboard/engine/VietnameseEngineTest.kt`.

## Build

```bash
git clone https://github.com/Shinprogram/key-board.git
cd key-board
echo "sdk.dir=$ANDROID_HOME" > local.properties   # if not already set
./gradlew :app:testDebugUnitTest                  # run engine tests
./gradlew :app:assembleDebug                      # build APK
```

The debug APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## Enabling the keyboard on device

1. Install the APK.
2. Open the app once -- the onboarding screen will deep-link to the
   system's IME settings page where you enable **ShinKeyboard**.
3. Long-press the system globe key (or use `Settings > System > Languages
   > Current keyboards`) to switch to ShinKeyboard.
4. Tweak settings (Telex/VNI, theme, key sizing, haptics) from the launcher
   activity.

## Privacy

This keyboard:

- does not connect to the network at any point;
- does not log, persist, or transmit any keystrokes;
- only requests `READ_MEDIA_IMAGES`, used solely for the sticker studio.

## License

MIT.
