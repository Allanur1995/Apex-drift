package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AppLanguage(val code: String, val label: String) {
    TK("tk", "Türkmençe"),
    EN("en", "English")
}

enum class UpgradeStat {
    ENGINE,
    NITRO,
    HANDLING,
    MAGNET
}

enum class WeatherMode(val id: String) {
    DYNAMIC("dynamic"),
    SUNSET("sunset"),
    NIGHT("night"),
    RAIN("rain")
}

enum class HudLayoutStyle(val id: String) {
    MINIMALIST("minimalist"),
    DIGITAL_GAUGE("digital_gauge"),
    CLASSIC_ANALOG("classic_analog");

    companion object {
        fun byId(id: String): HudLayoutStyle = entries.firstOrNull { it.id == id } ?: DIGITAL_GAUGE
    }
}

enum class TrophyTier(val accentColor: Color) {
    BRONZE(Color(0xFFCD7F32)),
    SILVER(Color(0xFFE0E6F2)),
    GOLD(Color(0xFFFFB800)),
    PLATINUM(Color(0xFF00E5FF))
}

enum class AchievementMetric {
    DISTANCE_KM,
    HIGH_SCORE,
    NEAR_MISSES,
    TOTAL_RUNS
}

data class AchievementSpec(
    val id: String,
    val titleTk: String,
    val titleEn: String,
    val descTk: String,
    val descEn: String,
    val badgeTitleTk: String,
    val badgeTitleEn: String,
    val trophyTitleTk: String,
    val trophyTitleEn: String,
    val metric: AchievementMetric,
    val targetValue: Double,
    val rewardCoins: Long,
    val tier: TrophyTier
) {
    fun currentProgress(profile: PlayerProfile): Double = when (metric) {
        AchievementMetric.DISTANCE_KM -> profile.totalDistanceKm
        AchievementMetric.HIGH_SCORE -> profile.highScore.toDouble()
        AchievementMetric.NEAR_MISSES -> profile.totalNearMisses.toDouble()
        AchievementMetric.TOTAL_RUNS -> profile.totalRuns.toDouble()
    }

    fun isUnlocked(profile: PlayerProfile): Boolean = currentProgress(profile) >= targetValue
}

object AchievementCatalog {
    val allAchievements: List<AchievementSpec> = listOf(
        AchievementSpec(
            id = "drift_rookie_5km",
            titleTk = "Ilkinji 5 KM Drift",
            titleEn = "5 KM Highway Drifter",
            descTk = "Jemi 5.0 km şaýolda sürmek",
            descEn = "Drive 5.0 km cumulative highway distance",
            badgeTitleTk = "Şaýol Sürüjisi",
            badgeTitleEn = "Street Drifter",
            trophyTitleTk = "Bürünç Tigir Kubogy",
            trophyTitleEn = "Bronze Wheel Trophy",
            metric = AchievementMetric.DISTANCE_KM,
            targetValue = 5.0,
            rewardCoins = 300L,
            tier = TrophyTier.BRONZE
        ),
        AchievementSpec(
            id = "drift_pro_25km",
            titleTk = "25 KM Gije Ýaryşçysy",
            titleEn = "25 KM Night Runner",
            descTk = "Jemi 25.0 km drift aralygyny geçmek",
            descEn = "Reach 25.0 km total drift distance",
            badgeTitleTk = "Gije Apex",
            badgeTitleEn = "Midnight Apex",
            trophyTitleTk = "Kümüş Asfalt Kubogy",
            trophyTitleEn = "Silver Asphalt Trophy",
            metric = AchievementMetric.DISTANCE_KM,
            targetValue = 25.0,
            rewardCoins = 750L,
            tier = TrophyTier.SILVER
        ),
        AchievementSpec(
            id = "drift_legend_75km",
            titleTk = "75 KM Gözýetim Rowany",
            titleEn = "75 KM Horizon Chaser",
            descTk = "Jemi 75.0 km ýokary tizlikli aralyk",
            descEn = "Clock 75.0 km across highway runs",
            badgeTitleTk = "Gözýetim Rowany",
            badgeTitleEn = "Horizon Legend",
            trophyTitleTk = "Altyn Drift Kubogy",
            trophyTitleEn = "Gold Drift Trophy",
            metric = AchievementMetric.DISTANCE_KM,
            targetValue = 75.0,
            rewardCoins = 1600L,
            tier = TrophyTier.GOLD
        ),
        AchievementSpec(
            id = "drift_immortal_150km",
            titleTk = "150 KM Asfalt Ägirdi",
            titleEn = "150 KM Asphalt Immortal",
            descTk = "Jemi 150.0 km drift aralygyny tamamlamak",
            descEn = "Master 150.0 km total highway distance",
            badgeTitleTk = "Apex Ägirdi",
            badgeTitleEn = "Apex Immortal",
            trophyTitleTk = "Platina Grand Prix Kubogy",
            trophyTitleEn = "Platinum Grand Prix Cup",
            metric = AchievementMetric.DISTANCE_KM,
            targetValue = 150.0,
            rewardCoins = 3500L,
            tier = TrophyTier.PLATINUM
        ),
        AchievementSpec(
            id = "overtake_ace_25",
            titleTk = "25 Ýakyn Geçiş",
            titleEn = "25 Close Overtakes",
            descTk = "Ulaglaryň deňinden 25 gezek ýakyn geçmek",
            descEn = "Score 25 near-miss overtakes",
            badgeTitleTk = "Ýiti Kölege",
            badgeTitleEn = "Razor Shadow",
            trophyTitleTk = "Bürünç Refleks Kubogy",
            trophyTitleEn = "Bronze Reflex Medal",
            metric = AchievementMetric.NEAR_MISSES,
            targetValue = 25.0,
            rewardCoins = 400L,
            tier = TrophyTier.BRONZE
        ),
        AchievementSpec(
            id = "overtake_master_100",
            titleTk = "100 Şaýol Ussady",
            titleEn = "100 Near-Miss Ace",
            descTk = "Jemi 100 sany ýakyn geçiş etmek",
            descEn = "Pull off 100 near-miss overtakes",
            badgeTitleTk = "Trafik Fantomy",
            badgeTitleEn = "Traffic Phantom",
            trophyTitleTk = "Altyn Overtake Kubogy",
            trophyTitleEn = "Gold Overtake Trophy",
            metric = AchievementMetric.NEAR_MISSES,
            targetValue = 100.0,
            rewardCoins = 1100L,
            tier = TrophyTier.GOLD
        ),
        AchievementSpec(
            id = "score_titan_15k",
            titleTk = "15,000 Utuk Rekordy",
            titleEn = "15,000 Score Titan",
            descTk = "Bir ýaryşda 15,000 utuk toplamak",
            descEn = "Hit 15,000 points in a single run",
            badgeTitleTk = "Turbo Titan",
            badgeTitleEn = "Turbo Titan",
            trophyTitleTk = "Kümüş Nitro Kubogy",
            trophyTitleEn = "Silver Nitro Cup",
            metric = AchievementMetric.HIGH_SCORE,
            targetValue = 15000.0,
            rewardCoins = 900L,
            tier = TrophyTier.SILVER
        ),
        AchievementSpec(
            id = "veteran_15_runs",
            titleTk = "15 Ýaryş Weterany",
            titleEn = "15-Run Grid Veteran",
            descTk = "Jemi 15 sany ýaryşy tamamlamak",
            descEn = "Complete 15 highway races",
            badgeTitleTk = "Start Weterany",
            badgeTitleEn = "Grid Veteran",
            trophyTitleTk = "Bürünç Weteran Kubogy",
            trophyTitleEn = "Bronze Veteran Shield",
            metric = AchievementMetric.TOTAL_RUNS,
            targetValue = 15.0,
            rewardCoins = 600L,
            tier = TrophyTier.BRONZE
        )
    )

    fun byId(id: String): AchievementSpec? = allAchievements.firstOrNull { it.id == id }
}

data class NeonUnderglowPreset(
    val id: String,
    val nameTk: String,
    val nameEn: String,
    val color: Color,
    val price: Long,
    val streakRewardDay: Int? = null
)

object NeonCatalog {
    val allNeons: List<NeonUnderglowPreset> = listOf(
        NeonUnderglowPreset("electric_cyan", "Elektrik Sian", "Electric Cyan", Color(0xFF00E5FF), 0L),
        NeonUnderglowPreset("crimson_pulse", "Gyzyl Puls", "Crimson Pulse", Color(0xFFFF2A54), 200L),
        NeonUnderglowPreset("toxic_emerald", "Zümerret", "Toxic Emerald", Color(0xFF00E676), 300L),
        NeonUnderglowPreset("solar_gold", "Altyn Şöhle", "Solar Gold", Color(0xFFFFB800), 450L),
        NeonUnderglowPreset("ultraviolet", "Ultramelewşe", "Ultraviolet", Color(0xFFB388FF), 600L),
        NeonUnderglowPreset("hyper_orange", "Narynç Ot", "Hyper Orange", Color(0xFFFF6D00), 700L),
        NeonUnderglowPreset("ice_prism", "Buz Ak", "Ice Prism", Color(0xFFF4F7FC), 850L),
        NeonUnderglowPreset("phantom_magenta", "Fantom Purpur (Seýrek)", "Phantom Magenta (Rare)", Color(0xFFFF00C8), 0L, streakRewardDay = 3),
        NeonUnderglowPreset("aurora_plasma", "Awroa Plazma (Seýrek)", "Aurora Plasma (Rare)", Color(0xFF00FFA3), 0L, streakRewardDay = 5),
        NeonUnderglowPreset("hypernova_prism", "Gipernowa Altyn (Seýrek)", "Hypernova Prism (Rare)", Color(0xFFFFEA00), 0L, streakRewardDay = 7)
    )

    fun byId(id: String): NeonUnderglowPreset = allNeons.firstOrNull { it.id == id } ?: allNeons.first()
}

data class DailyRewardSpec(
    val day: Int,
    val coins: Long,
    val rareNeonId: String? = null
)

object DailyRewardCatalog {
    val days: List<DailyRewardSpec> = listOf(
        DailyRewardSpec(day = 1, coins = 150L),
        DailyRewardSpec(day = 2, coins = 250L),
        DailyRewardSpec(day = 3, coins = 300L, rareNeonId = "phantom_magenta"),
        DailyRewardSpec(day = 4, coins = 450L),
        DailyRewardSpec(day = 5, coins = 600L, rareNeonId = "aurora_plasma"),
        DailyRewardSpec(day = 6, coins = 850L),
        DailyRewardSpec(day = 7, coins = 1500L, rareNeonId = "hypernova_prism")
    )

    fun forCycleDay(day1To7: Int): DailyRewardSpec {
        val idx = ((day1To7 - 1).coerceIn(0, 6))
        return days[idx]
    }
}

enum class SynthTrack(val index: Int, val title: String, val bpm: Int) {
    NEON_HORIZON(0, "Neon Horizon", 126),
    MIDNIGHT_TURBO(1, "Midnight Turbo", 132),
    RAINY_CYBERWAY(2, "Rainy Cyberway", 120);

    companion object {
        fun byIndex(idx: Int): SynthTrack = entries.firstOrNull { it.index == idx } ?: NEON_HORIZON
    }
}

data class DailyClaimResult(
    val newStreak: Long,
    val coinsAwarded: Long,
    val unlockedNeonId: String?
)

object DailyBonusClock {
    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }
}

data class CarSpec(
    val id: String,
    val name: String,
    val taglineTk: String,
    val taglineEn: String,
    val price: Long,
    val baseSpeedRating: Int, // 1..10
    val handlingRating: Int,  // 1..10
    val nitroRating: Int,     // 1..10
    val bodyPrimary: Color,
    val bodySecondary: Color,
    val accentGlow: Color,
    val headlightTint: Color,
    val speedMultiplier: Float,
    val steerSpeedMultiplier: Float,
    val nitroDurationMultiplier: Float
)

object CarCatalog {
    val allCars: List<CarSpec> = listOf(
        CarSpec(
            id = "spectre_gt",
            name = "Spectre GT",
            taglineTk = "Başlangyç sport kupe • Deňagramly dolandyryş",
            taglineEn = "Street-tuned coupe • Balanced handling",
            price = 0L,
            baseSpeedRating = 6,
            handlingRating = 7,
            nitroRating = 6,
            bodyPrimary = Color(0xFF8FA3BF),
            bodySecondary = Color(0xFF2B384E),
            accentGlow = Color(0xFF00E5FF),
            headlightTint = Color(0xFFD6F9FF),
            speedMultiplier = 1.0f,
            steerSpeedMultiplier = 1.0f,
            nitroDurationMultiplier = 1.0f
        ),
        CarSpec(
            id = "crimson_v8",
            name = "Crimson V8",
            taglineTk = "Twin-Turbo V8 • Ýokary tizlenme we drift güýji",
            taglineEn = "Twin-Turbo V8 • Aggressive acceleration",
            price = 750L,
            baseSpeedRating = 8,
            handlingRating = 7,
            nitroRating = 8,
            bodyPrimary = Color(0xFFE62044),
            bodySecondary = Color(0xFF470B18),
            accentGlow = Color(0xFFFF9100),
            headlightTint = Color(0xFFFFF0D4),
            speedMultiplier = 1.09f,
            steerSpeedMultiplier = 1.06f,
            nitroDurationMultiplier = 1.15f
        ),
        CarSpec(
            id = "volt_apex",
            name = "Volt Apex",
            taglineTk = "Elektrik giperkar • Ýyldyrym ýaly öwrüm",
            taglineEn = "Electric hypercar • Razor-sharp lane agility",
            price = 1800L,
            baseSpeedRating = 9,
            handlingRating = 10,
            nitroRating = 9,
            bodyPrimary = Color(0xFF00B8D4),
            bodySecondary = Color(0xFF0A2438),
            accentGlow = Color(0xFF00E5FF),
            headlightTint = Color(0xFFE0FCFF),
            speedMultiplier = 1.16f,
            steerSpeedMultiplier = 1.22f,
            nitroDurationMultiplier = 1.25f
        ),
        CarSpec(
            id = "obsidian_f1",
            name = "Obsidian F1",
            taglineTk = "Karbon prototip • Iň ýokary tizlik rekordçysy",
            taglineEn = "Carbon prototype • Ultimate highway velocity",
            price = 4000L,
            baseSpeedRating = 10,
            handlingRating = 9,
            nitroRating = 10,
            bodyPrimary = Color(0xFF1D2432),
            bodySecondary = Color(0xFF090C12),
            accentGlow = Color(0xFFFFB800),
            headlightTint = Color(0xFFFFF6D6),
            speedMultiplier = 1.24f,
            steerSpeedMultiplier = 1.18f,
            nitroDurationMultiplier = 1.40f
        )
    )

    fun byId(id: String): CarSpec = allCars.firstOrNull { it.id == id } ?: allCars.first()
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverName: String = "Racer",
    val coins: Long = 250L,
    val highScore: Long = 0L,
    val totalRuns: Long = 0L,
    val totalDistanceKm: Double = 0.0,
    val selectedCarId: String = "spectre_gt",
    val unlockedCarIds: List<String> = listOf("spectre_gt"),
    val engineLevel: Long = 1L,
    val nitroLevel: Long = 1L,
    val magnetLevel: Long = 1L,
    val handlingLevel: Long = 1L,
    val neonColorId: String = "electric_cyan",
    val unlockedNeonIds: List<String> = listOf("electric_cyan"),
    val loginStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val totalNearMisses: Long = 0L,
    val claimedAchievementIds: List<String> = emptyList(),
    val equippedBadgeId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RaceRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val score: Long = 0L,
    val coinsEarned: Long = 0L,
    val nearMisses: Long = 0L,
    val maxCombo: Long = 1L,
    val distanceKm: Double = 0.0,
    val carId: String = "spectre_gt",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val driverName: String = "Racer",
    val bestScore: Long = 0L,
    val carId: String = "spectre_gt",
    val distanceKm: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
