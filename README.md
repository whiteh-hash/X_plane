# X_plane — Haiti Flight Simulator

Android-native flight-simulator game prototype by Unbound Playhouse.

## Playable prototype
- Kotlin Android application, landscape orientation, minimum Android API 23.
- OpenGL ES 3.0 renderer with a reusable cube mesh to avoid per-object/per-frame geometry allocation.
- Third-person passenger jet with fuselage, cockpit glazing, wings, engines and retractable landing gear.
- Procedural runway, apron, terminal, control tower, tropical tree clusters and distant ridgelines.
- Flight dynamics: throttle, acceleration, drag, airspeed, lift, pitch, roll, heading, altitude and vertical speed.
- Touch flight controls for pitch, bank, throttle, flaps, landing gear and pause.
- Professional-style avionics HUD with live IAS, ALT, HDG, vertical speed, attitude, heading tape, engine/throttle status and flight phase.
- Haiti-shaped navigation display with Port-au-Prince to Cap-Haïtien route progress and Haitian place labels.
- Initial route objective: depart MTPP (Port-au-Prince) and navigate toward MTCH (Cap-Haïtien).

## Controls
- Hold PITCH UP to rotate nose up; hold PITCH DN to lower the nose.
- Hold BANK L / BANK R to change heading.
- Drag the throttle bar to adjust engine power.
- Tap FLAPS to cycle flap settings.
- Tap GEAR to retract/extend landing gear.
- Tap PAUSE to pause/resume simulation.
- Build takeoff speed, retract gear, pitch up and maintain a controlled climb.

## Build
Open in Android Studio with JDK 17, or run:
`gradle :app:assembleDebug`

GitHub Actions workflow: `.github/workflows/android.yml` builds a debug APK and uploads it as an artifact when the workflow runs.

## Asset and realism status
This milestone is a playable procedural 3D foundation, not yet a photorealistic simulator. The airplane and environment are currently procedural geometry; external high-detail aircraft, cockpit, airport, terrain, vegetation, sound and PBR assets remain to be imported after exact files, formats, licenses and runtime compatibility are verified. No external paid service or API is required.

## Performance
Geometry buffers are reused by the OpenGL renderer. Compatibility with 2 GB RAM devices is a target, not a verified performance claim. Frame time, thermal behavior and memory usage still require profiling on physical Android devices.
