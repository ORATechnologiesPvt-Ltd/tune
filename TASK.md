# Tune — Task Registry

GOAL: Build Tune (com.tune.app) per /home/OK.txt (locked spec): white+sky-blue Joyride-style screen agent, BYOK 5 providers, Accessibility agent loop, GitHub Actions APK.

PLAN: OK.txt is the authoritative PRD.

## Steps
- [x] Read OK.txt and confirm scope
- [x] Existing project inspected (old Muse Calm build exists; needs spec alignment)
- [x] Lock palette/fonts to spec (white + soft sky blue, Plus Jakarta Sans)
- [x] Lock providers to exact 5 with real test/failover/model fallback
- [x] Rebuild Home to spec (white, big sky circle, cat+Start, Tune, 3-dot menu, footer)
- [x] Add Avatar picker (8 avatars) + route
- [x] Convert visible UI strings to English
- [ ] Rebuild first-launch guide (5 steps, progress dots, permission deep-links, auto-advance, replay)
- [ ] Add AccessibilityService + screen-agent loop (screenshot+node tree -> vision model JSON action -> perform)
- [ ] Add agent session UI (dynamic pill, floating avatar bubble, action log, stop)
- [ ] Wire Start/voice to agent flow; keep safety confirmations
- [ ] Update manifest/service declarations for accessibility agent
- [ ] Build check via GitHub Actions, fix, deliver APK link

## Decisions
- 2026-12-19: OK.txt overrides previous Muse Calm/Hinglish/21-provider build.
- 2026-12-19: Keep existing repo/workflow; refactor code to spec.
- 2026-12-19: No local Gradle. Build via GitHub Actions.

## NOW
Implementing accessibility agent + guide + session wiring.
