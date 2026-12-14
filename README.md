# XPlane — Haiti Flight Simulator

Android-native flight-simulator prototype by Unbound Playhouse.

## Current implementation
- Kotlin Android application, landscape orientation.
- OpenGL ES 3.0 renderer with procedural aircraft and scene geometry.
- Professional avionics HUD overlay (airspeed, altitude, heading, vertical speed, throttle, flaps, gear, artificial horizon and Haiti-shaped navigation display).
- Touch flight controls and a basic flight-state model.
- No Unity, Godot, paid SDK, API key or cloud runtime dependency.

## Asset policy
External aircraft, cockpit, airport, terrain and audio assets are **not considered integrated** until their exact downloadable files, formats, licenses and runtime compatibility have been verified. The first milestone uses procedural placeholder geometry to establish the rendering and HUD systems. Replace placeholders only with approved assets and retain attribution for CC-BY assets.

## Build
Open in Android Studio with JDK 17, or run:
`gradle :app:assembleDebug`

The GitHub Actions workflow builds a debug APK and uploads it as an artifact.

## Performance targets
2 GB RAM compatibility is a design target, not yet a verified device result. Renderer quality and scene complexity will be profiled on physical devices before making performance claims.

## Milestone 0.1 — foundation
The initial Android shell, ES 3.0 scene renderer, touch input surface, professional-style avionics HUD, Haiti-outline navigation panel and APK workflow are committed. These are functional foundations and procedural placeholders, not final sourced aircraft/environment assets. CI validation is pending.
