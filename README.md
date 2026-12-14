# X_plane — Haiti Flight Simulator

**Version 0.3.0** · Android / Kotlin / OpenGL ES 3.0

Android-native flight-simulator project by Unbound Playhouse. The current build is an actively developed playable prototype; it is not yet the finished realistic simulator.

## Implemented in the current source
- Kotlin Android app, landscape immersive display, Android API 23+.
- Native OpenGL ES 3.0 renderer with reusable vertex buffers, directional lighting, shaded procedural terrain and live FPS/frame-time/heap telemetry.
- Hangar/briefing menu and three selectable flight profiles: single-engine trainer, twin turboprop and passenger jet.
- External chase and modeled pilot-cockpit camera modes.
- SI-based arcade flight model with throttle, drag, lift, pitch, bank/turn rate, altitude, vertical speed, ground roll, takeoff and landing state.
- Stall and overspeed alerts, landing incident logic and mission-completion state.
- HUD telemetry for IAS, altitude, heading, vertical speed, throttle, flaps, gear, route progress and warnings.
- Three selectable Haiti missions: Port-au-Prince → Cap-Haïtien, Jacmel and Les Cayes, with route-specific distance, heading, map line and arrival sector.
- Touchscreen pitch, bank, throttle, flaps, gear, pause and camera controls.

## Current limitations — do not mistake these for completed features
- Four static CC0 aircraft GLB models are downloaded during the build and loaded on demand with a custom glTF 2.0 OpenGL renderer. Aircraft meshes are textured and shaded, but control-surface/gear animation and interactive cockpit instruments and control-surface/gear animation are still pending.
- MTPP scenery now includes CC0 textured GLB terminal, control tower and instanced tropical palm trees, plus runway thresholds, touchdown-zone markings and edge lights. Runway, apron, hills and surrounding landscape remain procedural; accurate Haiti elevation and satellite-derived ground textures are still pending.
- The HUD now uses a simplified Natural Earth 1:50m Haiti mainland outline with geographic place coordinates; the moving aircraft marker follows the initial MTPP–MTCH route. It is not yet a full terrain-following moving map or navigation database.
- Cockpit view is a camera perspective, not yet a modeled interactive cockpit with functional instruments.
- The bundled airport and aircraft models are static GLB meshes; dynamic traffic, jet bridges, ground vehicles and additional airport props remain pending. See [ASSET_AUDIT.md](ASSET_AUDIT.md) for exact sources and license details.
- Engine ambience and stall/overspeed warning tones are synthesized locally. ATC, weather visuals, traffic, replay, campaign and save progression remain pending.
- Flight dynamics are an arcade/simulation hybrid, not a certified or aircraft-specific flight model.
- 2–3 GB RAM compatibility and frame-rate targets have not yet been profiled on physical devices.

## Build
Open in Android Studio with JDK 17, or run:
`gradle :app:assembleDebug`

GitHub Actions: `.github/workflows/android.yml` builds a debug APK and uploads `XPlane-debug-apk` as an artifact on pushes to `main`.

## Performance policy
No paid assets, paid APIs, credit-consuming generation or runtime map services are required or authorized. Imported content must have a verified compatible license, be bundled locally, and pass device-memory and frame-time profiling.
