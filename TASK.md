# Tune — Task Registry

GOAL: Build Tune (com.tune.app) Android voice automation app per /home/OK.txt, Muse Calm Teal, mix of preview option 1+3, push to GitHub and deliver green GitHub Actions APK.

PLAN: OK.txt is the authoritative PRD (Sections 1-12). No separate PRD needed.

## Steps
- [x] Read OK.txt and confirm scope
- [x] Show 3 UI preview options and get user pick (picked 1+3 mix)
- [ ] Scaffold Android project (Gradle, manifest, resources, packages)
- [ ] Implement core data/models + SafetyGate + ActionLog
- [ ] Implement AI brain (AiBrain interface, providers registry, BYOK store, FailoverRouter)
- [ ] Implement voice (STT listener, TTS, VAD hooks) + command parser + actions
- [ ] Implement UI (Orb, Home chat, Quick Actions, Confirm, Permissions, Settings/Providers, Guide, ActionLog, Onboarding)
- [ ] Implement FloatingPadService + VoiceService + screen-on flow hooks
- [ ] Add GitHub Actions workflow + README
- [ ] Git init, commit, push to GitHub (ORATechnologiesPvt-Ltd/tune)
- [ ] Verify Actions build green, fix if needed, deliver APK release link

## Decisions
- 2026-12-19: App name Tune, package com.tune.app, MIT, public GitHub repo.
- 2026-12-19: UI = mix of option 1 (big center orb, calm) + option 3 (quick action cards). Muse Calm Teal locked.
- 2026-12-19: Stack Kotlin + Jetpack Compose + Material 3, minSdk 26, targetSdk 34, MVVM/Clean-ish packages per spec.
- 2026-12-19: No local Gradle; GitHub Actions builds APK. Mascot PNG path from OK.txt missing on device; use vector orb/icon in-app.
- 2026-12-19: GitHub creds from ~/.git-credentials (ORATechnologiesPvt-Ltd), no re-ask.

## NOW
Scaffolding project and implementing code.
