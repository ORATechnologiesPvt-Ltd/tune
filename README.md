# Tune

Tune is a premium, local-first Android voice automation app (Kotlin + Jetpack Compose, Material 3).

- Name: **Tune**
- Package: `com.tune.app`
- UI: Muse Calm (off-white + teal)
- Build: GitHub Actions (no local Gradle required)

## What it does (v1)

- Voice commands (Hindi / Hinglish / English) for: open apps, WhatsApp, calls, alarms, YouTube search/play, Google search, Wi-Fi/Bluetooth/Flashlight panels/toggles (Android-version safe), battery, time.
- Safety confirmations before sensitive actions (call/message/payment). Payment flow opens UPI app with amount pre-filled and stops (user enters PIN).
- BYOK AI providers (20 free providers catalog) with encrypted on-device key storage and auto-failover on 429/5xx/timeout.
- In-app API key guide with official links.
- Floating pad overlay (when enabled) + foreground service notification.
- Action log for transparency.

## Hard safety limits

- No UPI PIN / OTP / password automation.
- No control/clicking inside banking/payment/password screens.
- No hardcoded API keys.
- Keys are stored only on-device in Android EncryptedSharedPreferences/Keystore.
- Sensitive actions are logged and require confirmation.

## Build APK with GitHub Actions (recommended)

1. Push this repo to GitHub (`main` branch).
2. Open GitHub → **Actions** tab → **Build Tune APK** workflow.
3. Wait for green build.
4. Download APK from:
   - **Artifacts** (`tune-debug-apk`) on the workflow run, or
   - **Releases** (`apk-<run_number>`) attached asset `app-debug.apk`.
5. Install on Android (allow "Install unknown apps" for your browser/files app once).

## Local build (developers)

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Permissions

- Microphone: voice commands.
- Notifications: foreground service status.
- Overlay: floating pad.
- Contacts/Phone (optional): name-based call/message.
- Battery optimisation exemption (optional): better background/wake behaviour (device dependent).

## Android limits (honest)

- True hands-free wake from deep sleep is device-dependent and may be limited by OEM battery/Doze policies.
- Some toggles (Wi-Fi/Bluetooth on newer Android versions) open system panels instead of silently toggling.
- Background screenshot/automation is limited by Android security.

## Project structure

See `app/src/main/java/com/tune/app/` for UI, voice, brain, actions, safety, services, and data packages.

## License

MIT (add LICENSE file as needed).
