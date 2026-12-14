# Asset audit — X_plane

Status: eight CC0 GLB assets are wired into the Android build and runtime loader. The build downloads them from their original public-domain sources; successful CI packaging is the verification gate.

## License gate

Only assets with an explicit CC0/public-domain or compatible permissive license may ship. Keep the source URL, exact asset page, license evidence, file hash, dimensions, triangle count and texture sizes with each imported asset. Do not use paid packs, credit-based generation, login-gated downloads or runtime asset APIs.

## Aircraft candidates

| Priority | Asset | Source | Format / weight | License | Intended use |
|---|---|---|---|---|---|
| P0 | Commercial Passenger Airliner | https://mint.gg/free-3d-models/commercial-passenger-airliner | GLB, 1.9 MB, 19,904 triangles, 3 embedded textures | CC0 1.0 | Primary passenger jet |
| P1 | High Wing Bush Plane | https://mint.gg/free-3d-models/high-wing-bush-plane | GLB, 2.0 MB, 19,406 triangles, 3 embedded textures | CC0 1.0 | Single-engine bush aircraft |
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

## Models wired into the Android asset pipeline

The Android Actions workflow and the local Gradle pre-build task now fetch these eight static GLB files from their published CC0 originals. The GLB loader draws the selected aircraft, airport terminal, control tower, one instanced palm-tree model and a cockpit interior in pilot camera mode. It does not keep all four aircraft meshes resident at once.

| Bundled model | Published file size | Triangles | License | Runtime use |
|---|---:|---:|---|---|
| High Wing Bush Plane | 2.0 MB | 19,406 | CC0 1.0 | Aircraft 1 |
| Vintage Propeller Airliner | 1.9 MB | 19,366 | CC0 1.0 | Aircraft 2 |
| Commercial Passenger Airliner | 1.9 MB | 19,904 | CC0 1.0 | Aircraft 3 |
| Regional Jet Airliner | 1.8 MB | 19,764 | CC0 1.0 | Aircraft 4 |
| Airport Terminal Building | 2.5 MB | 18,626 | CC0 1.0 | MTPP scenery |
| Airport Control Tower | 2.2 MB | 19,166 | CC0 1.0 | MTPP scenery |
| Palm Tree | 3.4 MB | 19,100 | CC0 1.0 | Tropical vegetation instances |
| Airliner Cockpit Instrument Panel | 1.6 MB | 18,896 | CC0 1.0 | Pilot camera interior and instrument panel |

The models contain embedded textures. The custom Android glTF 2.0 loader reads position, normal, UV and index accessors, uploads the base-colour texture, and renders through OpenGL ES 3.0. Aircraft are loaded on demand when selected; airport models are loaded at scene initialization. The aircraft assets are static meshes without flight-control animation or rigging, so control surfaces and landing gear are still represented by simulation state rather than model animations.

## Integration constraints

- The current Android renderer is custom OpenGL ES 3.0 with a minimal glTF 2.0 GLB loader for the bundled static meshes.
- Do not put a GLB into assets and claim it is in-game without a parser and a visible render path.
- Next technical step: add LODs, mesh instancing and texture-resolution controls while preserving CC0 source metadata.
- Keep texture resolution and mip levels appropriate for 2–3 GB RAM devices; use LODs and frustum culling before adding multiple aircraft and airport props.
- Terrain should use locally bundled elevation/heightmap and hand-authored or CC0 texture layers. No runtime map API dependency.

## Geography and route

- Haiti outline: Natural Earth 1:50m country geometry, public domain, sourced from https://github.com/AshKyd/geojson-regions/blob/master/public/countries/50m/HTI.geojson. A simplified mainland coordinate ring is now bundled in `HaitiMapData.kt` and used by the HUD. It is a country-scale outline, not survey-grade boundary data.

Selectable routes: MTPP Port-au-Prince to MTCH Cap-Haïtien, MTJA Jacmel and MTCA Les Cayes. The HUD draws the Natural Earth Haiti outline with geographic positions for Port-au-Prince, Cap-Haïtien, Gonaïves, Jacmel and Les Cayes. Route marker and destination airport scenery respond to the selected mission; this is not a GPS-grade moving map.

## Audit result

The six listed GLB models are connected to the runtime asset path. Runway, terrain and vegetation are still procedural, and all imported aircraft are static meshes without animated control surfaces. Build and runtime-device verification remain required.
