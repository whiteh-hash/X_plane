# X_plane — Haiti Flight Simulator

Android-native flight-simulator project by Unbound Playhouse. The current build is an actively developed playable prototype; it is not yet the finished realistic simulator.

## Implemented in the current source
- Kotlin Android app, landscape immersive display, Android API 23+.
- Native OpenGL ES 3.0 renderer with reusable vertex buffer.
- Hangar/briefing menu and three selectable flight profiles: single-engine trainer, twin turboprop and passenger jet.
- External chase and cockpit camera modes.
- SI-based arcade flight model with throttle, drag, lift, pitch, bank/turn rate, altitude, vertical speed, ground roll, takeoff and landing state.
- Stall and overspeed alerts, landing incident logic and mission-completion state.
- HUD telemetry for IAS, altitude, heading, vertical speed, throttle, flaps, gear, route progress and warnings.
- Haiti route briefing from MTPP Port-au-Prince to MTCH Cap-Haïtien.
- Touchscreen pitch, bank, throttle, flaps, gear, pause and camera controls.

## Current limitations — do not mistake these for completed features
- Aircraft are still procedural OpenGL geometry. The aircraft selection changes the procedural airframe and flight profile; it does not yet load detailed external aircraft models.
- Airport and landscape are procedural blockout geometry, not realistic Haiti terrain or detailed airport assets.
- The HUD now uses a simplified Natural Earth 1:50m Haiti mainland outline with geographic place coordinates; the moving aircraft marker follows the initial MTPP–MTCH route. It is not yet a full terrain-following moving map or navigation database.
- Cockpit view is a camera perspective, not yet a modeled interactive cockpit with functional instruments.
- No aircraft/airport asset pack is yet bundled or rendered. See [ASSET_AUDIT.md](ASSET_AUDIT.md) for identified CC0 candidates and the integration gate.
- No aircraft audio, ATC, weather, traffic, replay, campaign or save progression yet.
- Flight dynamics are an arcade/simulation hybrid, not a certified or aircraft-specific flight model.
- 2–3 GB RAM compatibility and frame-rate targets have not yet been profiled on physical devices.

## Build
Open in Android Studio with JDK 17, or run:
`gradle :app:assembleDebug`

GitHub Actions: `.github/workflows/android.yml` builds a debug APK and uploads `XPlane-debug-apk` as an artifact on pushes to `main`.

## Performance policy
No paid assets, paid APIs, credit-consuming generation or runtime map services are required or authorized. Imported content must have a verified compatible license, be bundled locally, and pass device-memory and frame-time profiling.
