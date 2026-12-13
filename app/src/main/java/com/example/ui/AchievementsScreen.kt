package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AchievementCatalog
import com.example.model.AchievementMetric
import com.example.model.AchievementSpec
import com.example.model.AppLanguage
import com.example.model.LocalizedStrings
import com.example.model.PlayerProfile
import com.example.model.TrophyTier
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CarbonMidnight
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.IceWhite
import com.example.ui.theme.PitCardBorder
import com.example.ui.theme.PitSlate
import com.example.ui.theme.SteelGray
import java.util.Locale

@Composable
fun TrophiesTab(
    profile: PlayerProfile,
    strings: LocalizedStrings,
    language: AppLanguage,
    onClaimAchievement: (AchievementSpec) -> Unit,
    onEquipBadge: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val achievements = AchievementCatalog.allAchievements
    val unlockedCount = remember(profile) {
        achievements.count { it.isUnlocked(profile) }
    }
    val equippedBadge = remember(profile.equippedBadgeId) {
        if (profile.equippedBadgeId.isBlank()) null else AchievementCatalog.byId(profile.equippedBadgeId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonMidnight),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            TopProfileBar(
                profile = profile,
                language = language,
                onOpenSettings = onOpenSettings
            )

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = strings.achievementsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = IceWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.achievementsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelGray
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = PitSlate,
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ChampionshipGold.copy(alpha = 0.14f),
                                        ElectricCyan.copy(alpha = 0.08f),
                                        PitSlate
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrophyStatBlock(
                                    label = strings.trophiesUnlocked,
                                    value = "$unlockedCount / ${achievements.size}",
                                    accent = ChampionshipGold
                                )
                                TrophyStatBlock(
                                    label = strings.distance,
                                    value = String.format(Locale.US, "%.1f km", profile.totalDistanceKm),
                                    accent = ElectricCyan
                                )
                                TrophyStatBlock(
                                    label = strings.nearMisses,
                                    value = "${profile.totalNearMisses}",
                                    accent = EmeraldShield
                                )
                            }

                            if (equippedBadge != null) {
                                val badgeName = if (language == AppLanguage.TK) equippedBadge.badgeTitleTk else equippedBadge.badgeTitleEn
                                Surface(
                                    shape = CircleShape,
                                    color = equippedBadge.tier.accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, equippedBadge.tier.accentColor.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MilitaryTech,
                                            contentDescription = null,
                                            tint = equippedBadge.tier.accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${strings.badgeEquipped}: $badgeName",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = IceWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        items(achievements, key = { it.id }) { spec ->
            val progress = spec.currentProgress(profile)
            val unlocked = progress >= spec.targetValue
            val claimed = profile.claimedAchievementIds.contains(spec.id)
            val isEquipped = profile.equippedBadgeId == spec.id

            AchievementCard(
                spec = spec,
                language = language,
                strings = strings,
                currentProgress = progress,
                unlocked = unlocked,
                claimed = claimed,
                isEquipped = isEquipped,
                onClaim = { onClaimAchievement(spec) },
                onEquipBadge = { onEquipBadge(if (isEquipped) "" else spec.id) }
            )
        }
    }
}

@Composable
private fun TrophyStatBlock(
    label: String,
    value: String,
    accent: Color
) {
    Column {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = SteelGray,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AchievementCard(
    spec: AchievementSpec,
    language: AppLanguage,
    strings: LocalizedStrings,
    currentProgress: Double,
    unlocked: Boolean,
    claimed: Boolean,
    isEquipped: Boolean,
    onClaim: () -> Unit,
    onEquipBadge: () -> Unit
) {
    val tierColor = spec.tier.accentColor
    val title = if (language == AppLanguage.TK) spec.titleTk else spec.titleEn
    val desc = if (language == AppLanguage.TK) spec.descTk else spec.descEn
    val badgeTitle = if (language == AppLanguage.TK) spec.badgeTitleTk else spec.badgeTitleEn
    val trophyTitle = if (language == AppLanguage.TK) spec.trophyTitleTk else spec.trophyTitleEn

    val ratio = (currentProgress / spec.targetValue).toFloat().coerceIn(0f, 1f)
    val progressLabel = when (spec.metric) {
        AchievementMetric.DISTANCE_KM -> String.format(Locale.US, "%.1f / %.0f km", currentProgress.coerceAtMost(spec.targetValue), spec.targetValue)
        AchievementMetric.HIGH_SCORE -> "%,d / %,d".format(currentProgress.toLong().coerceAtMost(spec.targetValue.toLong()), spec.targetValue.toLong())
        AchievementMetric.NEAR_MISSES, AchievementMetric.TOTAL_RUNS -> "${currentProgress.toLong().coerceAtMost(spec.targetValue.toLong())} / ${spec.targetValue.toLong()}"
    }

    val trophyIcon = when (spec.tier) {
        TrophyTier.PLATINUM -> Icons.Rounded.WorkspacePremium
        TrophyTier.GOLD -> Icons.Rounded.EmojiEvents
        TrophyTier.SILVER -> Icons.Rounded.MilitaryTech
        TrophyTier.BRONZE -> Icons.Rounded.EmojiEvents
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = PitSlate,
        border = BorderStroke(
            width = if (unlocked && !claimed) 1.5.dp else 1.dp,
            color = when {
                isEquipped -> ElectricCyan
                unlocked -> tierColor.copy(alpha = 0.75f)
                else -> PitCardBorder
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (unlocked) tierColor.copy(alpha = 0.18f) else AsphaltDeep,
                    border = BorderStroke(1.5.dp, if (unlocked) tierColor else PitCardBorder),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (unlocked) trophyIcon else Icons.Rounded.Lock,
                            contentDescription = trophyTitle,
                            tint = if (unlocked) tierColor else SteelGray,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = ChampionshipGold.copy(alpha = if (claimed) 0.12f else 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "+${spec.rewardCoins}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelGray
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$trophyTitle • $badgeTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) tierColor else SteelGray.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape),
                    color = if (unlocked) tierColor else ElectricCyan,
                    trackColor = CarbonMidnight
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) IceWhite else SteelGray
                )
            }

            if (unlocked) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!claimed) {
                        Button(
                            onClick = onClaim,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("claim_ach_${spec.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampionshipGold,
                                contentColor = CarbonMidnight
                            )
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.claimCash} +${spec.rewardCoins}", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = MaterialTheme.shapes.small,
                            color = EmeraldShield.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldShield.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldShield, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.claimedBadge, style = MaterialTheme.typography.labelLarge, color = EmeraldShield)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onEquipBadge,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("equip_badge_${spec.id}"),
                        border = BorderStroke(1.dp, if (isEquipped) ElectricCyan else tierColor.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isEquipped) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = if (isEquipped) ElectricCyan else IceWhite
                        )
                    ) {
                        Icon(Icons.Rounded.MilitaryTech, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isEquipped) strings.badgeEquipped else strings.equipBadge,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
