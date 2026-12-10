package app.blockerator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.blockerator.R
import app.blockerator.ui.AppCard
import app.blockerator.ui.EmojiBadge
import app.blockerator.ui.HomeState
import app.blockerator.ui.Pill
import app.blockerator.ui.ProgressRing
import app.blockerator.ui.Protection
import app.blockerator.ui.WeekChart
import app.blockerator.ui.theme.Brand

@Composable
fun HomeScreen(
    state: HomeState,
    onSettings: () -> Unit,
    onFix: () -> Unit,
    onResume: () -> Unit,
    onShuffle: () -> Unit,
    onGuide: () -> Unit,
    onApps: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Header(state.protection, onSettings)
        Spacer(Modifier.height(20.dp))

        when (state.protection) {
            Protection.BROKEN -> {
                AlertCard("⚠️", R.string.fix_title, R.string.fix_body, R.string.fix_cta, onFix, error = true)
                Spacer(Modifier.height(16.dp))
            }
            Protection.PAUSED -> {
                AlertCard("⏸️", R.string.paused_title, R.string.paused_body, R.string.paused_cta, onResume, error = false)
                Spacer(Modifier.height(16.dp))
            }
            Protection.ON -> Unit
        }

        TodayHero(state)
        Spacer(Modifier.height(12.dp))
        BlockedAppsRow(state.apps, onApps)
        Spacer(Modifier.height(16.dp))
        StreakCard(state)
        Spacer(Modifier.height(16.dp))
        HidingSpotCard(state.hidingSpot, state.spotStale, onShuffle)
        Spacer(Modifier.height(16.dp))
        GuideCard(onGuide)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Header(protection: Protection, onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            val (text, dot, bg) = when (protection) {
                Protection.ON -> Triple(R.string.status_on, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
                Protection.PAUSED -> Triple(R.string.status_paused, Brand.Amber, MaterialTheme.colorScheme.tertiaryContainer)
                Protection.BROKEN -> Triple(R.string.status_off, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
            }
            Pill(stringResource(text), bg, MaterialTheme.colorScheme.onSurface, dot = dot)
        }
        FilledTonalIconButton(
            onClick = onSettings,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Icon(Icons.Rounded.Settings, stringResource(R.string.settings))
        }
    }
}

@Composable
private fun AlertCard(emoji: String, title: Int, body: Int, cta: Int, onClick: () -> Unit, error: Boolean) {
    val bg = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val fg = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
    AppCard(color = bg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = fg)
                Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = fg)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = fg, contentColor = bg),
        ) { Text(stringResource(cta)) }
    }
}

@Composable
private fun TodayHero(state: HomeState) {
    val progress = state.usedMinutes / state.goalMinutes.toFloat()
    val statusText = when {
        state.usedMinutes > state.goalMinutes -> R.string.today_over
        progress >= 0.75f -> R.string.today_close
        else -> R.string.today_ok
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brand.hero)
            .padding(22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = progress,
                modifier = Modifier.size(124.dp),
                color = if (state.usedMinutes > state.goalMinutes) Color(0xFFFFA8A8) else Color.White,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${state.usedMinutes}", style = MaterialTheme.typography.displaySmall, color = Color.White)
                    Text(
                        stringResource(R.string.today_of_goal, state.goalMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = Brand.onDarkMuted,
                    )
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.today_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Brand.onDarkMuted,
                )
                Text(stringResource(statusText), style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        stringResource(R.string.today_next_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Brand.onDarkMuted,
                    )
                    Text(
                        stringResource(R.string.today_next_at, state.nextChallengeAt),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Text(
                        stringResource(R.string.today_level, state.nextLevel, state.nextExample),
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.onDarkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakCard(state: HomeState) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge("🔥", Brand.Coral, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    pluralStringResource(R.plurals.streak_days, state.streak, state.streak),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    if (state.missedYesterday) stringResource(R.string.streak_never_miss_twice)
                    else stringResource(R.string.streak_sub, state.goalMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.week_title), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.minutes_short, state.goalMinutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        WeekChart(state.week, state.goalMinutes)
    }
}

@Composable
private fun GuideCard(onGuide: () -> Unit) {
    AppCard(onClick = onGuide) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge("📕", Brand.Violet)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.guide_card_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.guide_card_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
