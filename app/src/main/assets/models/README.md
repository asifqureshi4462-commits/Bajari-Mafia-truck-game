# Rajouri Truck Mafia — GLB Model Contract

Drop **glTF 2.0 Binary (`.glb`)** files into this folder (`app/src/main/assets/models/`).
The game loads each file **by name** and automatically falls back to colored placeholder boxes if a file is not present yet.

## Technical Rules
- Format: **GLB (glTF 2.0)** — **NO Draco compression**
- Materials: Plain `baseColorFactor` or optional small embedded PNG textures (256–512 px recommended for 4 GB RAM phones)
- Units: **metres**, **Y up**, vehicle front faces **+Z**, origin at **ground centre** `(0, 0, 0)`
- Keep triangle counts reasonable: truck ~3k–8k tris, traffic/police ~1.5k–4k tris

## Expected File Names
- `truck_dumper.glb` — Starting Rajouri dumper truck
- `truck_beast.glb` — Second unlockable heavy 12-wheeler
- `police_suv.glb` — Fictional police patrol SUV
- `traffic_car.glb` — Ambient traffic sedan/hatchback
- `traffic_van.glb` — Ambient hill van/bolero-style pickup
- `building_house.glb` — Optional town house override
- `tree_pine.glb` — Optional pine tree override

## Required Node Names (Vehicles)
- Wheels (auto-rotated by speed; front pair steers):
  - `wheel_FL`, `wheel_FR`
  - `wheel_R1L`, `wheel_R1R`
  - `wheel_R2L`, `wheel_R2R` (for 6-wheel / 10-wheel trucks)
- Police beacon lamps (auto-flashed red/blue during patrol/chase):
  - `light_red`, `light_blue`
- Optional dump bed node:
  - `cargo_bed` / `bajri_load` (scaled by mission load)
