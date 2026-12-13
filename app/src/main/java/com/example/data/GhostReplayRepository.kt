package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class GhostSample(
    val timeSec: Float,
    val xNorm: Float,
    val tiltDeg: Float,
    val distanceKm: Double,
    val nitroActive: Boolean
)

data class GhostPlaybackFrame(
    val xNorm: Float,
    val tiltDeg: Float,
    val distanceKm: Double,
    val nitroActive: Boolean
)

data class GhostRunData(
    val score: Long,
    val carId: String,
    val neonColorId: String,
    val distanceKm: Double,
    val samples: List<GhostSample>
) {
    fun sampleAt(timeSec: Float): GhostPlaybackFrame? {
        if (samples.isEmpty()) return null
        if (timeSec <= samples.first().timeSec) {
            val s = samples.first()
            return GhostPlaybackFrame(s.xNorm, s.tiltDeg, s.distanceKm, s.nitroActive)
        }
        val last = samples.last()
        if (timeSec >= last.timeSec) {
            // Stop advancing distance once ghost run ended so player can pass a completed ghost cleanly
            return GhostPlaybackFrame(last.xNorm, 0f, last.distanceKm, false)
        }

        var lo = 0
        var hi = samples.size - 1
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (samples[mid].timeSec <= timeSec) lo = mid else hi = mid
        }
        val a = samples[lo]
        val b = samples[hi]
        val span = (b.timeSec - a.timeSec).coerceAtLeast(0.0001f)
        val t = ((timeSec - a.timeSec) / span).coerceIn(0f, 1f)
        return GhostPlaybackFrame(
            xNorm = a.xNorm + (b.xNorm - a.xNorm) * t,
            tiltDeg = a.tiltDeg + (b.tiltDeg - a.tiltDeg) * t,
            distanceKm = a.distanceKm + (b.distanceKm - a.distanceKm) * t,
            nitroActive = if (t < 0.5f) a.nitroActive else b.nitroActive
        )
    }
}

class GhostReplayRepository(private val context: Context) {
    private fun fileForUser(userId: String): File {
        val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(context.filesDir, "ghost_best_$safeId.json")
    }

    suspend fun loadBestGhost(userId: String): GhostRunData? = withContext(Dispatchers.IO) {
        val file = fileForUser(userId)
        if (!file.exists()) return@withContext null
        try {
            val json = JSONObject(file.readText())
            val score = json.optLong("score", 0L)
            val carId = json.optString("carId", "spectre_gt")
            val neonColorId = json.optString("neonColorId", "electric_cyan")
            val distanceKm = json.optDouble("distanceKm", 0.0)
            val arr = json.optJSONArray("samples") ?: return@withContext null
            val list = ArrayList<GhostSample>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i) ?: continue
                if (item.length() < 5) continue
                list.add(
                    GhostSample(
                        timeSec = item.getDouble(0).toFloat(),
                        xNorm = item.getDouble(1).toFloat(),
                        tiltDeg = item.getDouble(2).toFloat(),
                        distanceKm = item.getDouble(3),
                        nitroActive = item.getInt(4) == 1
                    )
                )
            }
            if (list.isEmpty()) null else GhostRunData(score, carId, neonColorId, distanceKm, list)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveBestGhostIfBetter(userId: String, candidate: GhostRunData): Boolean = withContext(Dispatchers.IO) {
        if (candidate.samples.size < 4 || candidate.score <= 0L) return@withContext false
        val existing = loadBestGhost(userId)
        if (existing != null && candidate.score <= existing.score) {
            return@withContext false
        }
        try {
            val root = JSONObject().apply {
                put("score", candidate.score)
                put("carId", candidate.carId)
                put("neonColorId", candidate.neonColorId)
                put("distanceKm", candidate.distanceKm)
                val arr = JSONArray()
                candidate.samples.forEach { s ->
                    arr.put(
                        JSONArray().apply {
                            put(s.timeSec.toDouble())
                            put(s.xNorm.toDouble())
                            put(s.tiltDeg.toDouble())
                            put(s.distanceKm)
                            put(if (s.nitroActive) 1 else 0)
                        }
                    )
                }
                put("samples", arr)
            }
            fileForUser(userId).writeText(root.toString())
            true
        } catch (_: Exception) {
            false
        }
    }
}
