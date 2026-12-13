package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AchievementCatalog
import com.example.model.AchievementMetric
import com.example.model.AchievementSpec
import com.example.model.CarSpec
import com.example.model.DailyBonusClock
import com.example.model.DailyClaimResult
import com.example.model.DailyRewardCatalog
import com.example.model.LeaderboardEntry
import com.example.model.NeonUnderglowPreset
import com.example.model.PlayerProfile
import com.example.model.RaceRun
import com.example.model.UpgradeStat
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureProfileInitialized(userId: String, displayName: String?): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName?.trim()?.take(24).takeUnless { it.isNullOrBlank() } ?: "Apex Driver"
                val initialProfile = mapOf(
                    "userId" to uid,
                    "driverName" to safeName,
                    "coins" to 250L,
                    "highScore" to 0L,
                    "totalRuns" to 0L,
                    "totalDistanceKm" to 0.0,
                    "selectedCarId" to "spectre_gt",
                    "unlockedCarIds" to listOf("spectre_gt"),
                    "engineLevel" to 1L,
                    "nitroLevel" to 1L,
                    "magnetLevel" to 1L,
                    "handlingLevel" to 1L,
                    "neonColorId" to "electric_cyan",
                    "unlockedNeonIds" to listOf("electric_cyan"),
                    "loginStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "totalNearMisses" to 0L,
                    "claimedAchievementIds" to emptyList<String>(),
                    "equippedBadgeId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(initialProfile).await()
            } else {
                // Backfill tuning/neon/daily streak/achievement fields seamlessly for pre-existing profiles
                val updates = mutableMapOf<String, Any>()
                if (!snapshot.contains("handlingLevel")) updates["handlingLevel"] = 1L
                if (!snapshot.contains("neonColorId")) updates["neonColorId"] = "electric_cyan"
                if (!snapshot.contains("unlockedNeonIds")) updates["unlockedNeonIds"] = listOf("electric_cyan")
                if (!snapshot.contains("loginStreak")) updates["loginStreak"] = 0L
                if (!snapshot.contains("lastDailyClaimDay")) updates["lastDailyClaimDay"] = ""
                if (!snapshot.contains("totalNearMisses")) updates["totalNearMisses"] = 0L
                if (!snapshot.contains("claimedAchievementIds")) updates["claimedAchievementIds"] = emptyList<String>()
                if (!snapshot.contains("equippedBadgeId")) updates["equippedBadgeId"] = ""
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRecentRuns(userId: String): Flow<List<RaceRun>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RaceRun::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("bestScore", 0L)
                .orderBy("bestScore", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun recordCompletedRun(
        userId: String,
        score: Long,
        coinsEarned: Long,
        nearMisses: Long,
        maxCombo: Long,
        distanceKm: Double,
        carId: String
    ): Result<Boolean> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeScore = score.coerceIn(0L, 100_000_000L)
            val safeCoins = coinsEarned.coerceIn(0L, 1_000_000L)
            val safeNearMisses = nearMisses.coerceAtLeast(0L)
            val safeMaxCombo = maxCombo.coerceIn(1L, 50L)
            val safeDist = distanceKm.coerceAtLeast(0.0)

            val userRef = db.collection("users").document(uid)
            val runRef = userRef.collection("runs").document()
            val leaderRef = db.collection("leaderboard").document(uid)

            val isNewHighScore = db.runTransaction { tx ->
                val profileSnap = tx.get(userRef)
                val leaderSnap = tx.get(leaderRef)

                val prevHigh = (profileSnap.get("highScore") as? Number)?.toLong() ?: 0L
                val driverName = (profileSnap.getString("driverName") ?: "Apex Driver").take(24)
                val newHigh = maxOf(prevHigh, safeScore)
                val beatRecord = safeScore > prevHigh

                val runPayload = mapOf(
                    "userId" to uid,
                    "score" to safeScore,
                    "coinsEarned" to safeCoins,
                    "nearMisses" to safeNearMisses,
                    "maxCombo" to safeMaxCombo,
                    "distanceKm" to safeDist,
                    "carId" to carId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                tx.set(runRef, runPayload)

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to FieldValue.increment(safeCoins),
                        "highScore" to newHigh,
                        "totalRuns" to FieldValue.increment(1L),
                        "totalDistanceKm" to FieldValue.increment(safeDist),
                        "totalNearMisses" to FieldValue.increment(safeNearMisses),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (!leaderSnap.exists()) {
                    tx.set(
                        leaderRef,
                        mapOf(
                            "userId" to uid,
                            "driverName" to driverName,
                            "bestScore" to safeScore,
                            "carId" to carId,
                            "distanceKm" to safeDist,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val prevLeaderBest = (leaderSnap.get("bestScore") as? Number)?.toLong() ?: 0L
                    if (safeScore > prevLeaderBest) {
                        tx.update(
                            leaderRef,
                            mapOf(
                                "driverName" to driverName,
                                "bestScore" to safeScore,
                                "carId" to carId,
                                "distanceKm" to safeDist,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                beatRecord
            }.await()

            Result.success(isNewHighScore)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun grantRewardedCoins(userId: String, amount: Long): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(amount > 0L)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "coins" to FieldValue.increment(amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockAndSelectCar(userId: String, car: CarSpec): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = (snap.get("coins") as? Number)?.toLong() ?: 0L
                val unlocked = (snap.get("unlockedCarIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.toMutableList()
                    ?: mutableListOf("spectre_gt")

                if (unlocked.contains(car.id)) {
                    tx.update(
                        userRef,
                        mapOf(
                            "selectedCarId" to car.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    if (coins < car.price) {
                        throw IllegalStateException("Insufficient coins")
                    }
                    unlocked.add(car.id)
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to (coins - car.price),
                            "unlockedCarIds" to unlocked.distinct(),
                            "selectedCarId" to car.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectCar(userId: String, carId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "selectedCarId" to carId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockOrSelectNeon(userId: String, neon: NeonUnderglowPreset): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = (snap.get("coins") as? Number)?.toLong() ?: 0L
                val unlocked = (snap.get("unlockedNeonIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.toMutableList()
                    ?: mutableListOf("electric_cyan")

                if (unlocked.contains(neon.id)) {
                    tx.update(
                        userRef,
                        mapOf(
                            "unlockedNeonIds" to unlocked.distinct(),
                            "neonColorId" to neon.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (neon.streakRewardDay != null) {
                    throw IllegalStateException("Earn this rare neon via Day ${neon.streakRewardDay} login streak!")
                } else if (neon.price == 0L) {
                    unlocked.add(neon.id)
                    tx.update(
                        userRef,
                        mapOf(
                            "unlockedNeonIds" to unlocked.distinct(),
                            "neonColorId" to neon.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    if (coins < neon.price) throw IllegalStateException("Insufficient coins")
                    unlocked.add(neon.id)
                    tx.update(
                        userRef,
                        mapOf(
                            "coins" to (coins - neon.price),
                            "unlockedNeonIds" to unlocked.distinct(),
                            "neonColorId" to neon.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginBonus(userId: String): Result<DailyClaimResult> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val today = DailyBonusClock.todayKey()
            val yesterday = DailyBonusClock.yesterdayKey()
            val userRef = db.collection("users").document(uid)

            val claimResult = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lastClaimDay = snap.getString("lastDailyClaimDay") ?: ""
                if (lastClaimDay == today) {
                    throw IllegalStateException("Daily bonus already claimed today.")
                }

                val prevStreak = (snap.get("loginStreak") as? Number)?.toLong() ?: 0L
                val nextStreak = if (lastClaimDay == yesterday) (prevStreak + 1L).coerceAtMost(3650L) else 1L
                val cycleDay = (((nextStreak - 1L) % 7L) + 1L).toInt()
                val reward = DailyRewardCatalog.forCycleDay(cycleDay)

                val currentCoins = (snap.get("coins") as? Number)?.toLong() ?: 0L
                val unlockedNeons = (snap.get("unlockedNeonIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.toMutableList()
                    ?: mutableListOf("electric_cyan")

                var newlyUnlockedNeon: String? = null
                var bonusCoins = reward.coins
                val rareNeonId = reward.rareNeonId
                if (rareNeonId != null) {
                    if (!unlockedNeons.contains(rareNeonId)) {
                        unlockedNeons.add(rareNeonId)
                        newlyUnlockedNeon = rareNeonId
                    } else {
                        bonusCoins += 400L
                    }
                }

                val updateMap = mutableMapOf<String, Any>(
                    "coins" to (currentCoins + bonusCoins),
                    "loginStreak" to nextStreak,
                    "lastDailyClaimDay" to today,
                    "unlockedNeonIds" to unlockedNeons.distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (newlyUnlockedNeon != null) {
                    updateMap["neonColorId"] = newlyUnlockedNeon
                }

                tx.update(userRef, updateMap)

                DailyClaimResult(
                    newStreak = nextStreak,
                    coinsAwarded = bonusCoins,
                    unlockedNeonId = newlyUnlockedNeon
                )
            }.await()

            Result.success(claimResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimAchievementReward(userId: String, achievement: AchievementSpec): Result<Long> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val awarded = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val claimed = (snap.get("claimedAchievementIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.toMutableList()
                    ?: mutableListOf()
                if (claimed.contains(achievement.id)) {
                    throw IllegalStateException("Achievement reward already claimed.")
                }

                val progress = metricProgressFromSnapshot(snap, achievement.metric)
                if (progress < achievement.targetValue) {
                    throw IllegalStateException("Achievement milestone not yet reached.")
                }

                claimed.add(achievement.id)
                val currentCoins = (snap.get("coins") as? Number)?.toLong() ?: 0L
                val equippedBadge = snap.getString("equippedBadgeId") ?: ""

                val updateMap = mutableMapOf<String, Any>(
                    "coins" to (currentCoins + achievement.rewardCoins),
                    "claimedAchievementIds" to claimed.distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (equippedBadge.isBlank()) {
                    updateMap["equippedBadgeId"] = achievement.id
                }
                tx.update(userRef, updateMap)
                achievement.rewardCoins
            }.await()
            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun equipDriverBadge(userId: String, badgeId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (badgeId.isNotEmpty()) {
                    val spec = AchievementCatalog.byId(badgeId)
                        ?: throw IllegalArgumentException("Invalid driver badge.")
                    val progress = metricProgressFromSnapshot(snap, spec.metric)
                    if (progress < spec.targetValue) {
                        throw IllegalStateException("Unlock this badge before equipping it.")
                    }
                }
                tx.update(
                    userRef,
                    mapOf(
                        "equippedBadgeId" to badgeId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun metricProgressFromSnapshot(snap: DocumentSnapshot, metric: AchievementMetric): Double = when (metric) {
        AchievementMetric.DISTANCE_KM -> (snap.get("totalDistanceKm") as? Number)?.toDouble() ?: 0.0
        AchievementMetric.HIGH_SCORE -> (snap.get("highScore") as? Number)?.toDouble() ?: 0.0
        AchievementMetric.NEAR_MISSES -> (snap.get("totalNearMisses") as? Number)?.toDouble() ?: 0.0
        AchievementMetric.TOTAL_RUNS -> (snap.get("totalRuns") as? Number)?.toDouble() ?: 0.0
    }

    suspend fun upgradeStat(userId: String, stat: UpgradeStat): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val fieldName = when (stat) {
                UpgradeStat.ENGINE -> "engineLevel"
                UpgradeStat.NITRO -> "nitroLevel"
                UpgradeStat.HANDLING -> "handlingLevel"
                UpgradeStat.MAGNET -> "magnetLevel"
            }
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = (snap.get("coins") as? Number)?.toLong() ?: 0L
                val currentLevel = (snap.get(fieldName) as? Number)?.toLong() ?: 1L
                if (currentLevel >= 5L) throw IllegalStateException("Max level reached")
                val cost = upgradeCostForLevel(currentLevel)
                if (coins < cost) throw IllegalStateException("Insufficient coins")
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - cost),
                        fieldName to (currentLevel + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDriverName(userId: String, newName: String): Result<Unit> {
        val trimmed = newName.trim().take(24)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val leaderRef = db.collection("leaderboard").document(uid)
            db.runTransaction { tx ->
                val leaderSnap = tx.get(leaderRef)
                tx.update(
                    userRef,
                    mapOf(
                        "driverName" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (leaderSnap.exists()) {
                    tx.update(
                        leaderRef,
                        mapOf(
                            "driverName" to trimmed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    companion object {
        fun upgradeCostForLevel(currentLevel: Long): Long = when (currentLevel) {
            1L -> 300L
            2L -> 650L
            3L -> 1200L
            4L -> 2200L
            else -> Long.MAX_VALUE
        }
    }
}
