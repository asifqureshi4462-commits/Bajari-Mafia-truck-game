package com.example.engine

import android.content.Context
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class Vec2(val x: Float, val z: Float)

data class PolylineRoad(val width: Float, val rawWidth: Float, val points: List<Vec2>)
data class PolylineRiver(val width: Float, val points: List<Vec2>)
data class MapPolygon(val kind: String, val points: List<Vec2>)
data class MapSpawn(val id: String, val x: Float, val z: Float, val yawDeg: Float)
data class MapLandmark(val id: String, val type: String, val name: String, val x: Float, val z: Float, val yawDeg: Float, val radius: Float)
data class MapCheckpost(val id: String, val name: String, val x: Float, val z: Float, val yawDeg: Float, val width: Float, val fine: Int)
data class MapMissionPoint(val id: String, val name: String, val type: String, val x: Float, val z: Float, val radius: Float)
data class BoxCollider(val x: Float, val z: Float, val w: Float, val d: Float, val h: Float, val yaw: Float, val tag: String)
data class CircleCollider(val x: Float, val z: Float, val r: Float, val h: Float, val tag: String)
data class GlbChunk(val file: String, val x: Float, val y: Float, val z: Float)

data class BridgeSpan(
    val width: Float,
    val points: List<Vec2>,
    val lengths: FloatArray,
    val heights: FloatArray,
    val totalLength: Float
)

/**
 * Parses and queries assets/maps/map.json.
 * Includes spatial hashing for fast O(1) road, bridge, and collider lookups at 30-60 FPS.
 */
class MapData(
    val name: String,
    val attribution: String,
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val chunks: List<GlbChunk>,
    private val gridSize: Int,
    private val elMinX: Float,
    private val elMaxX: Float,
    private val elMinZ: Float,
    private val elMaxZ: Float,
    private val elBase: Float,
    private val elHeights: FloatArray,
    val roads: List<PolylineRoad>,
    val rivers: List<PolylineRiver>,
    val polygons: List<MapPolygon>,
    val mainRoute: List<Vec2>,
    val spawns: List<MapSpawn>,
    val landmarks: List<MapLandmark>,
    val checkposts: List<MapCheckpost>,
    val missionPoints: List<MapMissionPoint>,
    val boxColliders: MutableList<BoxCollider>,
    val circleColliders: MutableList<CircleCollider>
) {
    // Spatial hash for fast road queries
    private val roadGrid = HashMap<Long, ArrayList<FloatArray>>() // [x, z, halfW, roadId]
    private val bridgeGrid = HashMap<Long, ArrayList<FloatArray>>() // [x, z, y, halfW+3.2]
    val bridges = ArrayList<BridgeSpan>()
    val treeColliders = ArrayList<Vec2>()
    val housePlacements = ArrayList<FloatArray>() // [x, z, yawRad, designIdx]

    init {
        buildSpatialIndices()
    }

    private fun cellKey(cx: Int, cz: Int): Long = (cx.toLong() shl 32) or (cz.toLong() and 0xffffffffL)

    private fun buildSpatialIndices() {
        roads.forEachIndexed { id, r ->
            val hw = r.width * 0.5f
            val pts = r.points
            for (i in 1 until pts.size) {
                val a = pts[i - 1]; val b = pts[i]
                val segLen = hypot(b.x - a.x, b.z - a.z)
                val steps = max(1, (segLen / 4f).toInt())
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val x = a.x + (b.x - a.x) * t
                    val z = a.z + (b.z - a.z) * t
                    val k = cellKey(floor(x / 12f).toInt(), floor(z / 12f).toInt())
                    roadGrid.getOrPut(k) { ArrayList() }.add(floatArrayOf(x, z, hw, id.toFloat()))
                }
            }
        }

        // Detect bridge spans where roads cross rivers/water
        roads.forEach { r ->
            if (r.width < 5f) return@forEach
            val densified = ArrayList<Vec2>()
            for (i in 1 until r.points.size) {
                val a = r.points[i - 1]; val b = r.points[i]
                val segLen = hypot(b.x - a.x, b.z - a.z)
                val steps = max(1, (segLen / 4f).toInt())
                for (s in 0 until steps) {
                    val t = s.toFloat() / steps
                    densified.add(Vec2(a.x + (b.x - a.x) * t, a.z + (b.z - a.z) * t))
                }
            }
            densified.add(r.points.last())
            val wetFlags = BooleanArray(densified.size) { isRawWater(densified[it].x, densified[it].z, 1.5f) }

            var i = 0
            while (i < densified.size) {
                if (!wetFlags[i]) { i++; continue }
                var j = i
                while (j + 1 < densified.size && (wetFlags[j + 1] || ((j + 1)..min(densified.size - 1, j + 8)).any { wetFlags[it] })) {
                    j++
                }
                val start = max(0, i - 6)
                val end = min(densified.size - 1, j + 6)
                if (end > start + 2) {
                    val spanPts = densified.subList(start, end + 1)
                    val lens = FloatArray(spanPts.size)
                    var acc = 0f
                    for (k in 1 until spanPts.size) {
                        acc += hypot(spanPts[k].x - spanPts[k - 1].x, spanPts[k].z - spanPts[k - 1].z)
                        lens[k] = acc
                    }
                    val total = acc.coerceAtLeast(1f)
                    val y0 = getTerrainHeight(spanPts.first().x, spanPts.first().z)
                    val y1 = getTerrainHeight(spanPts.last().x, spanPts.last().z)
                    val ys = FloatArray(spanPts.size) { k ->
                        val s = lens[k]
                        val ramp = min(1f, min(s / 22f, (total - s) / 22f))
                        max(getTerrainHeight(spanPts[k].x, spanPts[k].z), y0 + (y1 - y0) * (s / total) + 6f * ramp)
                    }
                    bridges.add(BridgeSpan(r.width, spanPts, lens, ys, total))
                    val hw = r.width * 0.5f + 3.5f
                    spanPts.forEachIndexed { k, p ->
                        val key = cellKey(floor(p.x / 12f).toInt(), floor(p.z / 12f).toInt())
                        bridgeGrid.getOrPut(key) { ArrayList() }.add(floatArrayOf(p.x, p.z, ys[k], hw))
                    }
                }
                i = j + 1
            }
        }
    }

    fun getTerrainHeight(x: Float, z: Float): Float {
        if (elHeights.size < gridSize * gridSize) return 0f
        val maxIdx = (gridSize - 1).toFloat() - 0.001f
        val u = ((x - elMinX) / (elMaxX - elMinX) * (gridSize - 1)).coerceIn(0f, maxIdx)
        val v = ((elMaxZ - z) / (elMaxZ - elMinZ) * (gridSize - 1)).coerceIn(0f, maxIdx)
        val i = u.toInt()
        val j = v.toInt()
        val a = u - i
        val b = v - j
        fun g(ix: Int, jz: Int): Float = elHeights[jz * gridSize + ix] - elBase
        return (g(i, j) * (1f - a) + g(i + 1, j) * a) * (1f - b) +
            (g(i, j + 1) * (1f - a) + g(i + 1, j + 1) * a) * b
    }

    /** Returns surface height including elevated bridge decks when over a river bridge. */
    fun getSurfaceHeight(x: Float, z: Float): Float {
        val cx = floor(x / 12f).toInt()
        val cz = floor(z / 12f).toInt()
        var bestDist = Float.MAX_VALUE
        var bridgeY: Float? = null
        for (dx in -1..1) {
            for (dz in -1..1) {
                val list = bridgeGrid[cellKey(cx + dx, cz + dz)] ?: continue
                for (q in list) {
                    val d = hypot(q[0] - x, q[1] - z)
                    if (d < q[3] && d < bestDist) {
                        bestDist = d
                        bridgeY = q[2]
                    }
                }
            }
        }
        return (bridgeY ?: getTerrainHeight(x, z)) + 1.2f
    }

    fun isOnBridge(x: Float, z: Float): Boolean {
        return abs((getSurfaceHeight(x, z) - 1.2f) - getTerrainHeight(x, z)) > 0.6f
    }

    fun isOnRoad(x: Float, z: Float, margin: Float = 0.8f): Boolean {
        val cx = floor(x / 12f).toInt()
        val cz = floor(z / 12f).toInt()
        for (dx in -1..1) {
            for (dz in -1..1) {
                val list = roadGrid[cellKey(cx + dx, cz + dz)] ?: continue
                for (q in list) {
                    if (hypot(q[0] - x, q[1] - z) <= q[2] + margin) return true
                }
            }
        }
        return false
    }

    fun isOnMainHighway(x: Float, z: Float): Boolean {
        val cx = floor(x / 12f).toInt()
        val cz = floor(z / 12f).toInt()
        for (dx in -1..1) {
            for (dz in -1..1) {
                val list = roadGrid[cellKey(cx + dx, cz + dz)] ?: continue
                for (q in list) {
                    if (q[2] >= 8.5f && hypot(q[0] - x, q[1] - z) <= q[2] + 0.5f) return true
                }
            }
        }
        return false
    }

    fun isRawWater(x: Float, z: Float, extraMargin: Float = 0f): Boolean {
        for (poly in polygons) {
            if (poly.kind == "water" && pointInPolygon(x, z, poly.points)) return true
        }
        for (r in rivers) {
            val hw = r.width * 0.5f + extraMargin
            for (i in 1 until r.points.size) {
                val a = r.points[i - 1]; val b = r.points[i]
                val dx = b.x - a.x; val dz = b.z - a.z
                val denom = (dx * dx + dz * dz).coerceAtLeast(0.001f)
                val t = (((x - a.x) * dx + (z - a.z) * dz) / denom).coerceIn(0f, 1f)
                if (hypot(x - a.x - t * dx, z - a.z - t * dz) < hw) return true
            }
        }
        return false
    }

    fun isWood(x: Float, z: Float): Boolean {
        for (poly in polygons) {
            if (poly.kind == "wood" && pointInPolygon(x, z, poly.points)) return true
        }
        return false
    }

    fun collidesSolid(x: Float, z: Float, radius: Float): Boolean {
        if (x < minX + 40f || x > maxX - 40f || z < minZ + 40f || z > maxZ - 40f) return true
        if (!isOnBridge(x, z) && !isOnRoad(x, z, 1.5f) && isRawWater(x, z, -0.5f)) return true

        for (c in boxColliders) {
            val halfW = c.w * 0.5f + radius
            val halfD = c.d * 0.5f + radius
            if (abs(x - c.x) < halfW && abs(z - c.z) < halfD) return true
        }
        for (c in circleColliders) {
            val lim = c.r + radius
            if (abs(x - c.x) < lim && abs(z - c.z) < lim && hypot(x - c.x, z - c.z) < lim) return true
        }
        for (t in treeColliders) {
            val lim = 1.6f + radius * 0.5f
            if (abs(x - t.x) < lim && abs(z - t.z) < lim && hypot(x - t.x, z - t.z) < lim) return true
        }
        return false
    }

    fun nearestRoadPoint(x: Float, z: Float): Pair<Vec2, Float> {
        var best = Vec2(0f, 0f)
        var bestDist = Float.MAX_VALUE
        for (r in roads) {
            for (p in r.points) {
                val d = hypot(p.x - x, p.z - z)
                if (d < bestDist) {
                    bestDist = d
                    best = p
                }
            }
        }
        return best to bestDist
    }

    companion object {
        fun pointInPolygon(x: Float, z: Float, poly: List<Vec2>): Boolean {
            var inside = false
            var j = poly.size - 1
            for (i in poly.indices) {
                val pi = poly[i]; val pj = poly[j]
                if ((pi.z > z) != (pj.z > z) && x < (pj.x - pi.x) * (z - pi.z) / ((pj.z - pi.z).takeIf { abs(it) > 1e-6f } ?: 1e-6f) + pi.x) {
                    inside = !inside
                }
                j = i
            }
            return inside
        }

        fun loadFromAssets(context: Context, assetPath: String = "maps/map.json"): MapData {
            val text = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            val j = JSONObject(text)
            val bounds = j.getJSONObject("bounds")
            val el = j.getJSONObject("elevation")
            val hArr = el.getJSONArray("heights")
            val heights = FloatArray(hArr.length()) { hArr.getDouble(it).toFloat() }

            val chunks = ArrayList<GlbChunk>()
            j.optJSONArray("chunks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    chunks.add(GlbChunk(o.getString("file"), o.optDouble("x", 0.0).toFloat(), o.optDouble("y", 0.0).toFloat(), o.optDouble("z", 0.0).toFloat()))
                }
            }

            val roads = ArrayList<PolylineRoad>()
            val rArr = j.getJSONArray("roads")
            for (i in 0 until rArr.length()) {
                val o = rArr.getJSONObject(i)
                val pArr = o.getJSONArray("points")
                val pts = List(pArr.length()) { k ->
                    val q = pArr.getJSONArray(k)
                    Vec2(q.getDouble(0).toFloat(), q.getDouble(1).toFloat())
                }
                if (pts.size >= 2) roads.add(PolylineRoad(o.getDouble("width").toFloat(), o.optDouble("rawWidth", o.getDouble("width")).toFloat(), pts))
            }

            val rivers = ArrayList<PolylineRiver>()
            val wArr = j.getJSONArray("rivers")
            for (i in 0 until wArr.length()) {
                val o = wArr.getJSONObject(i)
                val pArr = o.getJSONArray("points")
                val pts = List(pArr.length()) { k ->
                    val q = pArr.getJSONArray(k)
                    Vec2(q.getDouble(0).toFloat(), q.getDouble(1).toFloat())
                }
                if (pts.size >= 2) rivers.add(PolylineRiver(o.getDouble("width").toFloat(), pts))
            }

            val polys = ArrayList<MapPolygon>()
            val pArr = j.getJSONArray("polygons")
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                val ptsJ = o.getJSONArray("points")
                val pts = List(ptsJ.length()) { k ->
                    val q = ptsJ.getJSONArray(k)
                    Vec2(q.getDouble(0).toFloat(), q.getDouble(1).toFloat())
                }
                polys.add(MapPolygon(o.getString("kind"), pts))
            }

            val mainPts = ArrayList<Vec2>()
            j.optJSONArray("mainRoute")?.let { mr ->
                for (i in 0 until mr.length()) {
                    val q = mr.getJSONArray(i)
                    mainPts.add(Vec2(q.getDouble(0).toFloat(), q.getDouble(1).toFloat()))
                }
            }

            val spawns = ArrayList<MapSpawn>()
            j.optJSONArray("spawns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    spawns.add(MapSpawn(o.getString("id"), o.getDouble("x").toFloat(), o.getDouble("z").toFloat(), o.optDouble("yawDeg", 0.0).toFloat()))
                }
            }

            val landmarks = ArrayList<MapLandmark>()
            j.optJSONArray("landmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    landmarks.add(
                        MapLandmark(
                            o.getString("id"),
                            o.getString("type"),
                            o.getString("name"),
                            o.getDouble("x").toFloat(),
                            o.getDouble("z").toFloat(),
                            o.optDouble("yawDeg", 0.0).toFloat(),
                            o.optDouble("radius", 18.0).toFloat()
                        )
                    )
                }
            }

            val checkposts = ArrayList<MapCheckpost>()
            j.optJSONArray("checkposts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    checkposts.add(
                        MapCheckpost(
                            o.getString("id"),
                            o.getString("name"),
                            o.getDouble("x").toFloat(),
                            o.getDouble("z").toFloat(),
                            o.optDouble("yawDeg", 0.0).toFloat(),
                            o.optDouble("width", 16.0).toFloat(),
                            o.optInt("fine", 1500)
                        )
                    )
                }
            }

            val missionPoints = ArrayList<MapMissionPoint>()
            j.optJSONArray("missionPoints")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    missionPoints.add(
                        MapMissionPoint(
                            o.getString("id"),
                            o.getString("name"),
                            o.getString("type"),
                            o.getDouble("x").toFloat(),
                            o.getDouble("z").toFloat(),
                            o.optDouble("radius", 18.0).toFloat()
                        )
                    )
                }
            }

            val boxes = ArrayList<BoxCollider>()
            val circles = ArrayList<CircleCollider>()
            j.optJSONObject("colliders")?.let { c ->
                c.optJSONArray("boxes")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        boxes.add(
                            BoxCollider(
                                o.getDouble("x").toFloat(), o.getDouble("z").toFloat(),
                                o.getDouble("w").toFloat(), o.getDouble("d").toFloat(),
                                o.optDouble("h", 6.0).toFloat(), o.optDouble("yaw", 0.0).toFloat(),
                                o.optString("tag", "solid")
                            )
                        )
                    }
                }
                c.optJSONArray("circles")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        circles.add(
                            CircleCollider(
                                o.getDouble("x").toFloat(), o.getDouble("z").toFloat(),
                                o.getDouble("r").toFloat(), o.optDouble("h", 4.0).toFloat(),
                                o.optString("tag", "solid")
                            )
                        )
                    }
                }
            }

            return MapData(
                name = j.optString("name", "Rajouri Valley"),
                attribution = j.optString("attribution", ""),
                minX = bounds.getDouble("minX").toFloat(),
                maxX = bounds.getDouble("maxX").toFloat(),
                minZ = bounds.getDouble("minZ").toFloat(),
                maxZ = bounds.getDouble("maxZ").toFloat(),
                chunks = chunks,
                gridSize = el.getInt("gridSize"),
                elMinX = el.getDouble("minX").toFloat(),
                elMaxX = el.getDouble("maxX").toFloat(),
                elMinZ = el.getDouble("minZ").toFloat(),
                elMaxZ = el.getDouble("maxZ").toFloat(),
                elBase = el.getDouble("baseHeight").toFloat(),
                elHeights = heights,
                roads = roads,
                rivers = rivers,
                polygons = polys,
                mainRoute = mainPts,
                spawns = spawns,
                landmarks = landmarks,
                checkposts = checkposts,
                missionPoints = missionPoints,
                boxColliders = boxes,
                circleColliders = circles
            )
        }
    }
}
