# Rajouri Truck Mafia — `map.json` Schema (v1)

Claude (3D/Map Developer) can replace `assets/maps/map.json` and drop `.glb` map chunk files into `assets/maps/` with **zero Kotlin code changes**.

## Units & Coordinate System
- Units: **metres**
- Up axis: **+Y up**
- Vehicle forward: **+Z**
- Origin: ground centre `(0, 0, 0)`

## Top-Level Fields
| Field | Type | Description |
|---|---|---|
| `version` | int | Schema version (`1`) |
| `name` | string | Display name of the map |
| `attribution` | string | OSM / elevation credits shown in Settings |
| `bounds` | object | `{ minX, maxX, minZ, maxZ }` world hard bounds |
| `chunks` | array | Optional GLB chunks: `[{ "file": "maps/chunk_01.glb", "x": 0, "y": 0, "z": 0 }]` |
| `elevation` | object | `{ gridSize, minX, maxX, minZ, maxZ, baseHeight, heights: [gridSize*gridSize] }` |
| `roads` | array | `[{ "width": 18.0, "rawWidth": 9, "points": [[x, z], ...] }]` |
| `rivers` | array | `[{ "width": 28.0, "points": [[x, z], ...] }]` |
| `polygons` | array | `[{ "kind": "water"|"wood", "points": [[x, z], ...] }]` |
| `mainRoute` | array | Continuous `[[x, z], ...]` highway polyline for spawn & navigation |
| `spawns` | array | `[{ "id": "player_start", "x": 0, "z": 0, "yawDeg": 0 }]` |
| `landmarks` | array | `[{ "id", "type": "crusher"|"fuel"|"dhaba"|"garage", "name", "x", "z", "yawDeg", "radius" }]` |
| `checkposts` | array | `[{ "id", "name", "x", "z", "yawDeg", "width", "fine" }]` |
| `missionPoints` | array | `[{ "id", "name", "type": "loading"|"delivery"|"escape", "x", "z", "radius" }]` |
| `colliders` | object | `{ "boxes": [{ "x", "z", "w", "d", "h", "yaw", "tag" }], "circles": [{ "x", "z", "r", "h", "tag" }] }` |

## Note on Procedural Fallback
When `chunks` is empty (default Rajouri Test Map), the OpenGL ES 2.0 engine automatically generates:
- Elevation terrain mesh with river & forest shading
- Asphalt road ribbons with yellow/white lane markings, median, guardrails & street lamps
- Bridges with piers & railings wherever roads cross water
- Hillside Rajouri buildings, trees, rocks, checkpost barriers, River Crusher, Diesel Pump, Dhaba, and Garage

When `chunks` contains `.glb` files, they are loaded directly via `GlbLoader` and rendered on top/instead of matching procedural geometry.
