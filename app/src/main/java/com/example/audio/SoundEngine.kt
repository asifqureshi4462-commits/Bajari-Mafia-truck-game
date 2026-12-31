package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R
import com.example.game.HornTune
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Android SoundPool-powered audio engine for realistic heavy diesel truck revving,
 * 4 selectable multi-pipe air horns, turbo wastegate flutter on gear shifts,
 * pneumatic air-brake hiss, reverse beep, police siren, rain ambience, crash thuds,
 * and reward chimes. Uses compact pre-rendered 16-bit PCM WAV loops in res/raw/.
 */
class SoundEngine(private val context: Context) {

    @Volatile private var running = false
    @Volatile private var paused = false

    @Volatile var sfxVolume = 0.85f
    @Volatile var musicVolume = 0.50f
    @Volatile var engineActive = false
    @Volatile var rpm = 0.2f
    @Volatile var throttleLoad = 0f
    @Volatile var hornOn = false
    @Volatile var hornTune: HornTune = HornTune.CLASSIC_TRIPLE
    @Volatile var reverseBeepOn = false
    @Volatile var sirenOn = false
    @Volatile var isRaining = false
    @Volatile private var previewHornTimer = 0f

    private var soundPool: SoundPool? = null
    private var controlThread: Thread? = null
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    // Sound IDs loaded in SoundPool
    private var idEngineIdle = 0
    private var idEngineRev = 0
    private val hornSoundIds = HashMap<HornTune, Int>()
    private var idAirBrake = 0
    private var idTurboBov = 0
    private var idReverseBeep = 0
    private var idCrash = 0
    private var idChime = 0
    private var idSiren = 0
    private var idRain = 0

    // Active looping stream IDs (0 = inactive)
    private var idleStreamId = 0
    private var revStreamId = 0
    private var hornStreamId = 0
    private var activeHornTune: HornTune? = null
    private var sirenStreamId = 0
    private var rainStreamId = 0

    // Smoothed parameters
    private var smoothRpm = 0.2f
    private var smoothLoad = 0f
    private var hornPressureTimer = 0f
    private var hornWasOn = false
    private var reverseTimer = 0f
    private var lastGear = 1

    fun start() {
        if (running) return
        running = true
        paused = false

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val sp = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        sp.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loadedIds.add(sampleId)
        }

        soundPool = sp
        idEngineIdle = sp.load(context, R.raw.engine_diesel_idle, 1)
        idEngineRev = sp.load(context, R.raw.engine_diesel_rev, 1)
        hornSoundIds[HornTune.CLASSIC_TRIPLE] = sp.load(context, R.raw.horn_classic_triple, 2)
        hornSoundIds[HornTune.HIGHWAY_CHORD] = sp.load(context, R.raw.horn_highway_chord, 2)
        hornSoundIds[HornTune.DUAL_BASS] = sp.load(context, R.raw.horn_dual_bass, 2)
        hornSoundIds[HornTune.SHARIF_FANFARE] = sp.load(context, R.raw.horn_sharif_fanfare, 2)
        idAirBrake = sp.load(context, R.raw.sfx_air_brake_hiss, 2)
        idTurboBov = sp.load(context, R.raw.sfx_turbo_bov, 1)
        idReverseBeep = sp.load(context, R.raw.sfx_reverse_beep, 1)
        idCrash = sp.load(context, R.raw.sfx_truck_crash, 2)
        idChime = sp.load(context, R.raw.sfx_cash_chime, 1)
        idSiren = sp.load(context, R.raw.sfx_police_siren, 1)
        idRain = sp.load(context, R.raw.sfx_rain_loop, 0)

        controlThread = thread(isDaemon = true, name = "RajouriSoundPoolCtrl") {
            val dt = 0.025f
            while (running) {
                try {
                    if (!paused) {
                        updateStreams(sp, dt)
                    }
                    Thread.sleep(25L)
                } catch (_: InterruptedException) {
                    break
                } catch (_: Exception) {
                    // Never crash gameplay thread on transient audio device error
                }
            }
        }
    }

    private fun updateStreams(sp: SoundPool, dt: Float) {
        val vol = sfxVolume.coerceIn(0f, 1f)
        val ambVol = musicVolume.coerceIn(0f, 1f)

        // Smooth diesel RPM & throttle load so pitch ramps realistically
        val targetRpm = rpm.coerceIn(0.05f, 1.0f)
        val rpmRate = if (targetRpm > smoothRpm) 8.5f else 4.2f
        smoothRpm += (targetRpm - smoothRpm) * (dt * rpmRate).coerceAtMost(1f)

        val targetLoad = throttleLoad.coerceIn(0f, 1f)
        val loadRate = if (targetLoad > smoothLoad) 9.0f else 3.8f
        smoothLoad += (targetLoad - smoothLoad) * (dt * loadRate).coerceAtMost(1f)

        // 1. Dual-layer diesel engine idle + loaded revving roar
        if (engineActive && vol > 0.01f) {
            if (idleStreamId == 0 && loadedIds.contains(idEngineIdle)) {
                idleStreamId = sp.play(idEngineIdle, 0.30f * vol, 0.30f * vol, 1, -1, 0.85f)
            }
            if (revStreamId == 0 && loadedIds.contains(idEngineRev)) {
                revStreamId = sp.play(idEngineRev, 0.05f * vol, 0.05f * vol, 1, -1, 0.65f)
            }

            // Crossfade from deep diesel chug (idle) -> throaty loaded turbodiesel roar (rev)
            val revMix = ((smoothRpm - 0.16f) / 0.72f).coerceIn(0f, 1f)
            val idleGain = ((1f - revMix * 0.68f) * (0.50f + smoothLoad * 0.10f) * vol).coerceIn(0f, 1f)
            val revGain = ((revMix * 0.64f + smoothLoad * 0.16f * (0.35f + 0.65f * revMix)) * vol).coerceIn(0f, 1f)

            val idleRate = (0.80f + smoothRpm * 0.62f).coerceIn(0.50f, 2.0f)
            val revRate = (0.62f + smoothRpm * 1.18f).coerceIn(0.50f, 2.0f)

            if (idleStreamId != 0) {
                sp.setVolume(idleStreamId, idleGain, idleGain)
                sp.setRate(idleStreamId, idleRate)
            }
            if (revStreamId != 0) {
                sp.setVolume(revStreamId, revGain, revGain)
                sp.setRate(revStreamId, revRate)
            }
        } else {
            stopEngineStreams(sp)
        }

        // 2. Pneumatic air horn (supports driving hold + Garage audition preview)
        val pTimer = previewHornTimer
        if (pTimer > 0f) {
            previewHornTimer = (pTimer - dt).coerceAtLeast(0f)
        }
        val wantHorn = (hornOn || pTimer > 0f) && vol > 0.01f
        val tune = hornTune
        if (wantHorn) {
            if (!hornWasOn || activeHornTune != tune) {
                stopHornStream(sp)
                val sid = hornSoundIds[tune] ?: 0
                if (sid != 0 && loadedIds.contains(sid)) {
                    hornStreamId = sp.play(sid, (0.88f * vol).coerceIn(0f, 1f), (0.88f * vol).coerceIn(0f, 1f), 2, -1, 0.96f)
                    activeHornTune = tune
                    hornPressureTimer = 0f
                }
            }
            hornPressureTimer += dt
            if (hornStreamId != 0) {
                // Slight pitch rise as brass horn pipes fill with compressed air
                val pressRate = (0.96f + (hornPressureTimer / 0.14f).coerceIn(0f, 1f) * 0.04f)
                val hGain = (0.90f * vol).coerceIn(0f, 1f)
                sp.setRate(hornStreamId, pressRate)
                sp.setVolume(hornStreamId, hGain, hGain)
            }
        } else if (hornWasOn) {
            stopHornStream(sp)
            // Short pneumatic valve tail hiss on release
            if (vol > 0.05f && loadedIds.contains(idAirBrake)) {
                sp.play(idAirBrake, 0.24f * vol, 0.24f * vol, 1, 0, 1.32f)
            }
        }
        hornWasOn = wantHorn

        // 3. Rhythmic reverse warning beep-beep
        if (reverseBeepOn && engineActive && vol > 0.01f) {
            reverseTimer += dt
            if (reverseTimer >= 0.66f) {
                reverseTimer = 0f
                if (loadedIds.contains(idReverseBeep)) {
                    sp.play(idReverseBeep, 0.42f * vol, 0.42f * vol, 1, 0, 1.0f)
                }
            }
        } else {
            reverseTimer = 0.62f // prompt first beep when entering Reverse
        }

        // 4. Police pursuit siren loop
        if (sirenOn && engineActive && vol > 0.01f) {
            if (sirenStreamId == 0 && loadedIds.contains(idSiren)) {
                sirenStreamId = sp.play(idSiren, 0.34f * vol, 0.34f * vol, 1, -1, 1.0f)
            } else if (sirenStreamId != 0) {
                sp.setVolume(sirenStreamId, 0.34f * vol, 0.34f * vol)
            }
        } else if (sirenStreamId != 0) {
            sp.stop(sirenStreamId)
            sirenStreamId = 0
        }

        // 5. Rain ambience loop
        if (isRaining && engineActive && ambVol > 0.01f) {
            if (rainStreamId == 0 && loadedIds.contains(idRain)) {
                rainStreamId = sp.play(idRain, 0.32f * ambVol, 0.32f * ambVol, 0, -1, 1.0f)
            } else if (rainStreamId != 0) {
                sp.setVolume(rainStreamId, 0.32f * ambVol, 0.32f * ambVol)
            }
        } else if (rainStreamId != 0) {
            sp.stop(rainStreamId)
            rainStreamId = 0
        }
    }

    private fun stopEngineStreams(sp: SoundPool) {
        if (idleStreamId != 0) {
            sp.stop(idleStreamId)
            idleStreamId = 0
        }
        if (revStreamId != 0) {
            sp.stop(revStreamId)
            revStreamId = 0
        }
    }

    private fun stopHornStream(sp: SoundPool) {
        if (hornStreamId != 0) {
            sp.stop(hornStreamId)
            hornStreamId = 0
        }
        activeHornTune = null
    }

    /**
     * Called on each physics/HUD tick with live RPM, throttle load & gear
     * so upshifts at high RPM trigger a realistic turbo wastegate puff.
     */
    fun onGearChanged(newGear: Int) {
        val prev = lastGear
        lastGear = newGear
        val sp = soundPool ?: return
        if (!paused && engineActive && newGear > prev && prev >= 1 && smoothRpm > 0.50f) {
            val vol = sfxVolume.coerceIn(0f, 1f)
            if (vol > 0.05f && loadedIds.contains(idTurboBov)) {
                sp.play(idTurboBov, 0.34f * vol, 0.34f * vol, 1, 0, 0.96f + smoothRpm * 0.14f)
            }
        }
    }

    fun playAirBrakeHiss(intensity: Float = 0.8f) {
        val sp = soundPool ?: return
        val vol = (sfxVolume * intensity.coerceIn(0.3f, 1.0f) * 0.72f).coerceIn(0f, 1f)
        if (!paused && vol > 0.02f && loadedIds.contains(idAirBrake)) {
            sp.play(idAirBrake, vol, vol, 2, 0, 0.92f + (1f - intensity) * 0.18f)
        }
    }

    fun previewHorn(durationSec: Float = 0.85f) {
        previewHornTimer = durationSec.coerceIn(0.25f, 1.5f)
    }

    fun playCrash(intensity: Float) {
        val sp = soundPool ?: return
        val v = (sfxVolume * intensity.coerceIn(0.2f, 1f) * 0.85f).coerceIn(0f, 1f)
        if (!paused && v > 0.02f && loadedIds.contains(idCrash)) {
            sp.play(idCrash, v, v, 2, 0, 0.86f + (1f - intensity) * 0.24f)
        }
    }

    fun playChime() {
        val sp = soundPool ?: return
        val v = (sfxVolume * 0.55f).coerceIn(0f, 1f)
        if (!paused && v > 0.02f && loadedIds.contains(idChime)) {
            sp.play(idChime, v, v, 1, 0, 1.0f)
        }
    }

    fun pause() {
        paused = true
        try {
            soundPool?.autoPause()
        } catch (_: Exception) {}
    }

    fun resume() {
        paused = false
        try {
            soundPool?.autoResume()
        } catch (_: Exception) {}
    }

    fun stop() {
        running = false
        paused = true
        try {
            controlThread?.interrupt()
            controlThread?.join(200)
            soundPool?.release()
        } catch (_: Exception) {}
        soundPool = null
        controlThread = null
        idleStreamId = 0
        revStreamId = 0
        hornStreamId = 0
        sirenStreamId = 0
        rainStreamId = 0
        activeHornTune = null
        loadedIds.clear()
    }
}
