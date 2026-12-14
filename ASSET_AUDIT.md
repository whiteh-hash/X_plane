# Asset audit — X_plane

Status: candidate inventory, not yet integrated into the APK. No asset is considered integrated until the binary is present in the repository, the runtime loader draws it, and an Android build verifies it.

## License gate

Only assets with an explicit CC0/public-domain or compatible permissive license may ship. Keep the source URL, exact asset page, license evidence, file hash, dimensions, triangle count and texture sizes with each imported asset. Do not use paid packs, credit-based generation, login-gated downloads or runtime asset APIs.

## Aircraft candidates

| Priority | Asset | Source | Format / weight | License | Intended use |
|---|---|---|---|---|---|
| P0 | Commercial Passenger Airliner | https://mint.gg/free-3d-models/commercial-passenger-airliner | GLB, 1.9 MB, 19,904 triangles, 3 embedded textures | CC0 1.0 | Primary passenger jet |
| P1 | Regional Jet Airliner | https://mint.gg/free-3d-models/regional-jet-airliner | GLB, approx. 1.8 MB, 19,764 triangles | CC0 1.0 | Regional aircraft |
| P1 | Vintage Propeller Airliner | https://mint.gg/free-3d-models/vintage-propeller-airliner | GLB, approx. 1.9 MB, 19,366 triangles | CC0 1.0 | Propeller aircraft |

The primary passenger airliner has a modeled twin-engine fuselage, cockpit glazing, cabin windows and landing gear. It is a static mesh: control surfaces, wheels and propellers need separate animation or rigging if required.

## Airport and ground-service candidates

Source catalog: https://mint.gg/free-3d-models/collection/airport

| Asset | Listed size | Listed triangles | License | Intended use |
|---|---:|---:|---|---|
| Airport Terminal Building | 2.5 MB | 18,626 | CC0 1.0 | MTPP terminal |
| Airport Control Tower | 2.2 MB | 19,166 | CC0 1.0 | Airfield landmark |
| Airport with Runway | 1.9 MB | 19,938 | CC0 1.0 | Reference / modular runway |
| Aircraft Hangar | 2.7 MB | 19,970 | CC0 1.0 | Apron environment |
| Airport Windsock | 1.3 MB | 18,888 | CC0 1.0 | Wind indication |
| Airport Fire Truck | 1.9 MB | 19,216 | CC0 1.0 | Ground service |
| Airport Shuttle Bus | 2.1 MB | 19,832 | CC0 1.0 | Airport traffic |

## Integration constraints

- The current Android renderer is custom OpenGL ES 3.0 and does not yet load GLB/glTF.
- Do not put a GLB into assets and claim it is in-game without a parser and a visible render path.
- Preferred next technical step: integrate a small, audited glTF 2.0 runtime or convert source GLBs offline to a compact indexed mesh + KTX2/PNG textures. Preserve CC0 notices and original source metadata.
- Keep texture resolution and mip levels appropriate for 2–3 GB RAM devices; use LODs and frustum culling before adding multiple aircraft and airport props.
- Terrain should use locally bundled elevation/heightmap and hand-authored or CC0 texture layers. No runtime map API dependency.

## Geography and route

- Haiti outline: Natural Earth 1:50m country geometry, public domain, sourced from https://github.com/AshKyd/geojson-regions/blob/master/public/countries/50m/HTI.geojson. A simplified mainland coordinate ring is now bundled in `HaitiMapData.kt` and used by the HUD. It is a country-scale outline, not survey-grade boundary data.

Initial mission: MTPP Toussaint Louverture International Airport (Port-au-Prince) to MTCH Hugo Chávez International Airport (Cap-Haïtien). Map labels should use real Haitian place names; the current HUD polygon is only a placeholder and must be replaced by a verified Haiti outline and geographically positioned route data.

## Audit result

Candidate discovery is complete for the first aircraft and airport set. Runtime compatibility and binary integration are still pending. The current procedural OpenGL boxes are not a substitute for the above assets.
