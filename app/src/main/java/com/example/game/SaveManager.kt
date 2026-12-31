package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline local persistence using SharedPreferences + JSON.
 * Saves money, upgrades, unlocked trucks, body color, missions, best times, settings, and control layout.
 */
class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences("rajouri_truck_mafia_save", Context.MODE_PRIVATE)

    fun load(): SaveData {
        val raw = prefs.getString(KEY_SAVE, null) ?: return SaveData()
        return try {
            val j = JSONObject(raw)
            val unlocked = mutableSetOf<String>()
            j.optJSONArray("unlockedTruckIds")?.let { arr ->
                for (i in 0 until arr.length()) unlocked.add(arr.getString(i))
            }
            unlocked.add("tata_signa_4825tk")
            unlocked.add("rajouri_6w")

            val completed = mutableSetOf<String>()
            j.optJSONArray("completedMissions")?.let { arr ->
                for (i in 0 until arr.length()) completed.add(arr.getString(i))
            }

            val bestTimes = mutableMapOf<String, Int>()
            j.optJSONObject("bestTimes")?.let { bt ->
                bt.keys().forEach { k -> bestTimes[k] = bt.getInt(k) }
            }

            val sj = j.optJSONObject("settings") ?: JSONObject()
            val lj = sj.optJSONObject("controlLayout") ?: JSONObject()
            val layout = ControlLayout(
                scale = lj.optDouble("scale", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                opacity = lj.optDouble("opacity", 0.85).toFloat().coerceIn(0.3f, 1.0f),
                steeringOffsetX = lj.optDouble("steeringOffsetX", 0.0).toFloat(),
                steeringOffsetY = lj.optDouble("steeringOffsetY", 0.0).toFloat(),
                pedalsOffsetX = lj.optDouble("pedalsOffsetX", 0.0).toFloat(),
                pedalsOffsetY = lj.optDouble("pedalsOffsetY", 0.0).toFloat()
            )
            val settings = GameSettings(
                graphicsQuality = enumOrDefault(sj.optString("graphicsQuality"), GraphicsQuality.MEDIUM),
                viewDistance = sj.optDouble("viewDistance", 1200.0).toFloat().coerceIn(600f, 2200f),
                shadowsEnabled = sj.optBoolean("shadowsEnabled", true),
                bloomEnabled = sj.optBoolean("bloomEnabled", true),
                motionBlurEnabled = sj.optBoolean("motionBlurEnabled", true),
                planarReflectionsEnabled = sj.optBoolean("planarReflectionsEnabled", true),
                volumetricFogEnabled = sj.optBoolean("volumetricFogEnabled", true),
                fpsLimit = if (sj.optInt("fpsLimit", 60) == 30) 30 else 60,
                showFps = sj.optBoolean("showFps", true),
                musicVolume = sj.optDouble("musicVolume", 0.5).toFloat().coerceIn(0f, 1f),
                sfxVolume = sj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                steeringSensitivity = sj.optDouble("steeringSensitivity", 1.0).toFloat().coerceIn(0.6f, 1.5f),
                controlMode = enumOrDefault(sj.optString("controlMode"), ControlMode.WHEEL),
                manualGear = sj.optBoolean("manualGear", true),
                language = enumOrDefault(sj.optString("language"), AppLanguage.HINGLISH),
                controlLayout = layout
            )

            val unlockedTunes = readEnumSet(j.optJSONArray("unlockedHornTunes"), HornTune.CLASSIC_TRIPLE)
            val unlockedSkins = readEnumSet(j.optJSONArray("unlockedHornSkins"), HornSkin.BRASS_CLASSIC)
            val unlockedLights = readEnumSet(j.optJSONArray("unlockedRoofLights"), RoofLightStyle.NONE)
            val unlockedDecals = readEnumSet(j.optJSONArray("unlockedDecals"), DecalStyle.NONE)
            val unlockedSchemes = readEnumSet(j.optJSONArray("unlockedPaintSchemes"), PaintScheme.SIGNA_OEM_WHITE_BLUE) + PaintScheme.SOLID_CUSTOM + PaintScheme.DUAL_GOLD_BLACK
            val unlockedFinishes = readEnumSet(j.optJSONArray("unlockedPaintFinishes"), PaintFinish.GLOSS_CLEARCOAT)
            val unlockedRims = readEnumSet(j.optJSONArray("unlockedWheelRims"), WheelRimStyle.CHROME_CLASSIC)

            SaveData(
                money = j.optInt("money", 12000),
                selectedTruckId = j.optString("selectedTruckId", "tata_signa_4825tk"),
                unlockedTruckIds = unlocked,
                engineLevel = j.optInt("engineLevel", 1).coerceIn(1, 5),
                brakeLevel = j.optInt("brakeLevel", 1).coerceIn(1, 5),
                tyreLevel = j.optInt("tyreLevel", 1).coerceIn(1, 5),
                fuelLevel = j.optInt("fuelLevel", 1).coerceIn(1, 5),
                bodyColorId = j.optInt("bodyColorId", 0).coerceIn(0, BODY_COLORS.lastIndex),
                selectedPaintScheme = enumOrDefault(j.optString("selectedPaintScheme"), PaintScheme.SIGNA_OEM_WHITE_BLUE),
                unlockedPaintSchemes = unlockedSchemes,
                selectedPaintFinish = enumOrDefault(j.optString("selectedPaintFinish"), PaintFinish.GLOSS_CLEARCOAT),
                unlockedPaintFinishes = unlockedFinishes,
                selectedWheelRim = enumOrDefault(j.optString("selectedWheelRim"), WheelRimStyle.CHROME_CLASSIC),
                unlockedWheelRims = unlockedRims,
                selectedHornTune = enumOrDefault(j.optString("selectedHornTune"), HornTune.CLASSIC_TRIPLE),
                unlockedHornTunes = unlockedTunes,
                selectedHornSkin = enumOrDefault(j.optString("selectedHornSkin"), HornSkin.BRASS_CLASSIC),
                unlockedHornSkins = unlockedSkins,
                selectedRoofLight = enumOrDefault(j.optString("selectedRoofLight"), RoofLightStyle.NONE),
                unlockedRoofLights = unlockedLights,
                selectedDecal = enumOrDefault(j.optString("selectedDecal"), DecalStyle.NONE),
                unlockedDecals = unlockedDecals,
                completedMissions = completed,
                bestTimes = bestTimes,
                totalEarnings = j.optInt("totalEarnings", 0),
                settings = settings
            )
        } catch (_: Exception) {
            SaveData()
        }
    }

    fun save(data: SaveData) {
        val j = JSONObject()
        j.put("money", data.money)
        j.put("selectedTruckId", data.selectedTruckId)
        j.put("unlockedTruckIds", JSONArray(data.unlockedTruckIds.toList()))
        j.put("engineLevel", data.engineLevel)
        j.put("brakeLevel", data.brakeLevel)
        j.put("tyreLevel", data.tyreLevel)
        j.put("fuelLevel", data.fuelLevel)
        j.put("bodyColorId", data.bodyColorId)
        j.put("selectedPaintScheme", data.selectedPaintScheme.name)
        j.put("unlockedPaintSchemes", JSONArray(data.unlockedPaintSchemes.map { it.name }))
        j.put("selectedPaintFinish", data.selectedPaintFinish.name)
        j.put("unlockedPaintFinishes", JSONArray(data.unlockedPaintFinishes.map { it.name }))
        j.put("selectedWheelRim", data.selectedWheelRim.name)
        j.put("unlockedWheelRims", JSONArray(data.unlockedWheelRims.map { it.name }))
        j.put("selectedHornTune", data.selectedHornTune.name)
        j.put("unlockedHornTunes", JSONArray(data.unlockedHornTunes.map { it.name }))
        j.put("selectedHornSkin", data.selectedHornSkin.name)
        j.put("unlockedHornSkins", JSONArray(data.unlockedHornSkins.map { it.name }))
        j.put("selectedRoofLight", data.selectedRoofLight.name)
        j.put("unlockedRoofLights", JSONArray(data.unlockedRoofLights.map { it.name }))
        j.put("selectedDecal", data.selectedDecal.name)
        j.put("unlockedDecals", JSONArray(data.unlockedDecals.map { it.name }))
        j.put("completedMissions", JSONArray(data.completedMissions.toList()))
        val bt = JSONObject()
        data.bestTimes.forEach { (k, v) -> bt.put(k, v) }
        j.put("bestTimes", bt)
        j.put("totalEarnings", data.totalEarnings)

        val s = data.settings
        val sj = JSONObject()
        sj.put("graphicsQuality", s.graphicsQuality.name)
        sj.put("viewDistance", s.viewDistance.toDouble())
        sj.put("shadowsEnabled", s.shadowsEnabled)
        sj.put("bloomEnabled", s.bloomEnabled)
        sj.put("motionBlurEnabled", s.motionBlurEnabled)
        sj.put("planarReflectionsEnabled", s.planarReflectionsEnabled)
        sj.put("volumetricFogEnabled", s.volumetricFogEnabled)
        sj.put("fpsLimit", s.fpsLimit)
        sj.put("showFps", s.showFps)
        sj.put("musicVolume", s.musicVolume.toDouble())
        sj.put("sfxVolume", s.sfxVolume.toDouble())
        sj.put("steeringSensitivity", s.steeringSensitivity.toDouble())
        sj.put("controlMode", s.controlMode.name)
        sj.put("manualGear", s.manualGear)
        sj.put("language", s.language.name)

        val lj = JSONObject()
        lj.put("scale", s.controlLayout.scale.toDouble())
        lj.put("opacity", s.controlLayout.opacity.toDouble())
        lj.put("steeringOffsetX", s.controlLayout.steeringOffsetX.toDouble())
        lj.put("steeringOffsetY", s.controlLayout.steeringOffsetY.toDouble())
        lj.put("pedalsOffsetX", s.controlLayout.pedalsOffsetX.toDouble())
        lj.put("pedalsOffsetY", s.controlLayout.pedalsOffsetY.toDouble())
        sj.put("controlLayout", lj)
        j.put("settings", sj)

        prefs.edit().putString(KEY_SAVE, j.toString()).apply()
    }

    fun reset(): SaveData {
        prefs.edit().remove(KEY_SAVE).apply()
        return SaveData()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
        try { enumValueOf<T>(raw) } catch (_: Exception) { fallback }

    private inline fun <reified T : Enum<T>> readEnumSet(arr: JSONArray?, defaultItem: T): Set<T> {
        val out = mutableSetOf(defaultItem)
        if (arr != null) {
            for (i in 0 until arr.length()) {
                try { out.add(enumValueOf<T>(arr.getString(i))) } catch (_: Exception) {}
            }
        }
        return out
    }

    companion object {
        private const val KEY_SAVE = "save_v1"
    }
}
