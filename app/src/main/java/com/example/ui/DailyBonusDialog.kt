package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.DailyBonusClock
import com.example.model.DailyClaimResult
import com.example.model.DailyRewardCatalog
import com.example.model.DailyRewardSpec
import com.example.model.LocalizedStrings
import com.example.model.NeonCatalog
import com.example.model.PlayerProfile
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CarbonMidnight
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.IceWhite
import com.example.ui.theme.PitCardBorder
import com.example.ui.theme.PitSlate
import com.example.ui.theme.SteelGray

@Composable
fun DailyStreakBannerCard(
    profile: PlayerProfile,
    strings: LocalizedStrings,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { DailyBonusClock.todayKey() }
    val yesterday = remember { DailyBonusClock.yesterdayKey() }
    val claimedToday = profile.lastDailyClaimDay == today
    val effectiveStreak = if (claimedToday || profile.lastDailyClaimDay == yesterday) profile.loginStreak else 0L
    val cyclePos = if (claimedToday) {
        (((effectiveStreak - 1L).coerceAtLeast(0L) % 7L) + 1L).toInt()
    } else {
        ((effectiveStreak % 7L) + 1L).toInt()
    }
    val nextReward = DailyRewardCatalog.forCycleDay(cyclePos)
    val rareNeon = nextReward.rareNeonId?.let { NeonCatalog.byId(it) }
    val accent = if (!claimedToday) ChampionshipGold else EmeraldShield

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_bonus_banner"),
        shape = MaterialTheme.shapes.medium,
        color = PitSlate.copy(alpha = 0.88f),
        border = BorderStroke(if (!claimedToday) 1.5.dp else 1.dp, accent.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (!claimedToday) Icons.Rounded.CardGiftcard else Icons.Rounded.LocalFireDepartment,
                        contentDescription = strings.dailyLoginTitle,
                        tint = accent
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!claimedToday) strings.dailyClaimReady else strings.dailyClaimedToday,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val rewardSummary = if (rareNeon != null) {
                    val neonName = if (language == AppLanguage.TK) rareNeon.nameTk else rareNeon.nameEn
                    "+${nextReward.coins} • $neonName"
                } else {
                    "+${nextReward.coins} COINS"
                }
                Text(
                    text = "${strings.dailyDayLabel} $cyclePos • $rewardSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = if (!claimedToday) ChampionshipGold else AsphaltDeep,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "${effectiveStreak}d",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!claimedToday) CarbonMidnight else EmeraldShield,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun DailyLoginBonusDialog(
    profile: PlayerProfile,
    strings: LocalizedStrings,
    language: AppLanguage,
    lastClaimResult: DailyClaimResult?,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { DailyBonusClock.todayKey() }
    val yesterday = remember { DailyBonusClock.yesterdayKey() }
    val claimedToday = profile.lastDailyClaimDay == today
    val activeStreak = if (claimedToday || profile.lastDailyClaimDay == yesterday) profile.loginStreak else 0L
    val completedDaysInCycle = if (activeStreak == 0L) 0 else (((activeStreak - 1L) % 7L) + 1L).toInt()
    val claimableDay = if (claimedToday) -1 else ((activeStreak % 7L) + 1L).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PitSlate,
        titleContentColor = IceWhite,
        textContentColor = SteelGray,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dailyLoginTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampionshipGold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$activeStreak ${strings.dailyStreakBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.dailyLoginSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelGray
                )

                if (lastClaimResult != null) {
                    val unlockedNeon = lastClaimResult.unlockedNeonId?.let { NeonCatalog.byId(it) }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = EmeraldShield.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, EmeraldShield)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = EmeraldShield)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "+${lastClaimResult.coinsAwarded} COINS",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampionshipGold,
                                    fontWeight = FontWeight.Bold
                                )
                                if (unlockedNeon != null) {
                                    val neonName = if (language == AppLanguage.TK) unlockedNeon.nameTk else unlockedNeon.nameEn
                                    Text(
                                        text = neonName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = unlockedNeon.color
                                    )
                                }
                            }
                        }
                    }
                }

                // Days 1..3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyRewardCatalog.days.subList(0, 3).forEach { spec ->
                        DailyDayTile(
                            spec = spec,
                            strings = strings,
                            language = language,
                            isClaimed = spec.day <= completedDaysInCycle && (claimedToday || spec.day < claimableDay),
                            isClaimableNow = spec.day == claimableDay,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Days 4..6
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyRewardCatalog.days.subList(3, 6).forEach { spec ->
                        DailyDayTile(
                            spec = spec,
                            strings = strings,
                            language = language,
                            isClaimed = spec.day <= completedDaysInCycle && (claimedToday || spec.day < claimableDay),
                            isClaimableNow = spec.day == claimableDay,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Day 7 Jackpot Wide Card
                val day7 = DailyRewardCatalog.days[6]
                val day7Claimed = claimedToday && completedDaysInCycle == 7
                val day7Claimable = claimableDay == 7
                val day7Neon = day7.rareNeonId?.let { NeonCatalog.byId(it) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        day7Claimable -> ChampionshipGold.copy(alpha = 0.22f)
                        day7Claimed -> EmeraldShield.copy(alpha = 0.14f)
                        else -> AsphaltDeep
                    },
                    border = BorderStroke(
                        width = if (day7Claimable) 1.5.dp else 1.dp,
                        color = when {
                            day7Claimable -> ChampionshipGold
                            day7Claimed -> EmeraldShield
                            else -> PitCardBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (day7Neon != null) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(day7Neon.color.copy(alpha = 0.2f))
                                    .border(2.dp, day7Neon.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(day7Neon.color)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.dailyDayLabel} 7 JACKPOT",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampionshipGold
                            )
                            if (day7Neon != null) {
                                Text(
                                    text = if (language == AppLanguage.TK) day7Neon.nameTk else day7Neon.nameEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = day7Neon.color
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (day7Claimed) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldShield, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+${day7.coins}", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onClaim,
                enabled = !claimedToday,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("claim_daily_bonus_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampionshipGold,
                    contentColor = CarbonMidnight,
                    disabledContainerColor = AsphaltDeep,
                    disabledContentColor = SteelGray
                )
            ) {
                Text(
                    text = if (!claimedToday) strings.dailyClaimButton else strings.dailyClaimedToday,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = ElectricCyan)
            }
        }
    )
}

@Composable
private fun DailyDayTile(
    spec: DailyRewardSpec,
    strings: LocalizedStrings,
    language: AppLanguage,
    isClaimed: Boolean,
    isClaimableNow: Boolean,
    modifier: Modifier = Modifier
) {
    val rareNeon = spec.rareNeonId?.let { NeonCatalog.byId(it) }
    val borderColor = when {
        isClaimableNow -> ChampionshipGold
        isClaimed -> EmeraldShield
        rareNeon != null -> rareNeon.color.copy(alpha = 0.55f)
        else -> PitCardBorder
    }

    Surface(
        modifier = modifier.height(92.dp),
        shape = MaterialTheme.shapes.small,
        color = when {
            isClaimableNow -> ChampionshipGold.copy(alpha = 0.18f)
            isClaimed -> EmeraldShield.copy(alpha = 0.14f)
            else -> AsphaltDeep
        },
        border = BorderStroke(if (isClaimableNow) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${strings.dailyDayLabel} ${spec.day}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isClaimableNow) ChampionshipGold else SteelGray
            )
            if (isClaimed) {
                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldShield, modifier = Modifier.size(22.dp))
            } else if (rareNeon != null) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(rareNeon.color.copy(alpha = 0.25f))
                        .border(1.5.dp, rareNeon.color, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(rareNeon.color)
                    )
                }
            } else {
                Icon(Icons.Rounded.MonetizationOn, null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
            }
            Text(
                text = if (rareNeon != null) "+${spec.coins}★" else "+${spec.coins}",
                style = MaterialTheme.typography.labelLarge,
                color = if (rareNeon != null) rareNeon.color else IceWhite,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
