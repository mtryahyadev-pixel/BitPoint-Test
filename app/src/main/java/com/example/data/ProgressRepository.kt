package com.example.data

import android.content.Context
import com.example.game.ExamResult
import com.example.game.StageCatalog
import com.example.game.StageProgress

/**
 * Lightweight on-device persistence for exam stage best scores, stars, grades,
 * and cockpit audio/haptic preferences. Instant-load, zero sign-in friction.
 */
class ProgressRepository(context: Context) {

    private val prefs = context.getSharedPreferences("bitepoint_progress", Context.MODE_PRIVATE)

    fun loadAllProgress(): Map<Int, StageProgress> = buildMap {
        for (stage in StageCatalog.stages) {
            val id = stage.id
            val completed = prefs.getBoolean("stage_${id}_done", false)
            val bestScore = prefs.getInt("stage_${id}_score", 0)
            val bestStars = prefs.getInt("stage_${id}_stars", 0)
            val bestGrade = prefs.getString("stage_${id}_grade", "") ?: ""
            val fewestStalls = prefs.getInt("stage_${id}_stalls", 0)
            if (completed || bestScore > 0) {
                put(
                    id,
                    StageProgress(
                        stageId = id,
                        bestScore = bestScore,
                        bestStars = bestStars,
                        bestGrade = bestGrade,
                        fewestStalls = fewestStalls,
                        completed = completed,
                    ),
                )
            }
        }
    }

    fun recordResult(result: ExamResult): Map<Int, StageProgress> {
        if (result.stageId <= 0 || !result.passed) {
            return loadAllProgress()
        }
        val id = result.stageId
        val prevDone = prefs.getBoolean("stage_${id}_done", false)
        val prevScore = prefs.getInt("stage_${id}_score", 0)
        val prevStars = prefs.getInt("stage_${id}_stars", 0)
        val prevStalls = prefs.getInt("stage_${id}_stalls", Int.MAX_VALUE)

        val editor = prefs.edit()
        editor.putBoolean("stage_${id}_done", true)
        if (!prevDone || result.score >= prevScore) {
            editor.putInt("stage_${id}_score", result.score)
            editor.putString("stage_${id}_grade", result.letterGrade)
        }
        if (result.stars > prevStars) {
            editor.putInt("stage_${id}_stars", result.stars)
        }
        if (!prevDone || result.stallCount < prevStalls) {
            editor.putInt("stage_${id}_stalls", result.stallCount)
        }
        editor.apply()
        return loadAllProgress()
    }

    fun isAudioEnabled(): Boolean = prefs.getBoolean("pref_audio", true)
    fun setAudioEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("pref_audio", enabled).apply()
    }

    fun isHapticsEnabled(): Boolean = prefs.getBoolean("pref_haptics", true)
    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("pref_haptics", enabled).apply()
    }

    fun isGuideEnabled(): Boolean = prefs.getBoolean("pref_guide", true)
    fun setGuideEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("pref_guide", enabled).apply()
    }
}
