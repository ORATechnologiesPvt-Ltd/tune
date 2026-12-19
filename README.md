# Tune

Tune is an Android voice-automation agent app (Kotlin + Jetpack Compose).

**Made by ORA Technologies.**

## What it does
- White home screen with a big soft sky-blue Start button and a cute cat avatar.
- Speak a command: Tune captures the screen (screenshot + accessibility node tree), asks your chosen vision model for the next action, then performs it via Accessibility (tap/swipe/type/back/home).
- Floating session pill with a Stop button while a task runs.
- Action log for every step.
- Bring Your Own Key (BYOK) with 5 free providers: Google Gemini, OpenRouter, Mistral AI, NVIDIA NIM, Cloudflare Workers AI.

## Safety
- Never enters passwords, OTPs, UPI PINs, or banking credentials.
- Confirms before calls, messages, or payment steps. Payments open the UPI app prefilled; you enter the PIN.
- Screenshots go only to the provider whose key you entered.
- Visible Stop control always works.

## Build
APK is built by GitHub Actions (`.github/workflows/build.yml`) on push / manual dispatch.
Download the latest APK from Releases (`apk-<run number>`).

## Setup
1. Install the APK.
2. Complete the first-launch guide and grant permissions (Microphone, Accessibility "Tune Controls", Display over other apps).
3. Open AI Providers and add a free API key, then tap Test Connection.
4. Tap Start and speak.

## Notes / limits
- Accessibility toggle may be greyed out for sideloaded APKs: App info > three dots > Allow restricted settings, then enable Tune Controls.
- Agent actions depend on the selected free model's vision quality and rate limits. On 429/quota Tune fails over to the next connected provider.
- No UPI PIN/OTP/password automation. Screen-off behavior depends on Android/device limits.

## License
MIT
