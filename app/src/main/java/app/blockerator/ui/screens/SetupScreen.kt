package app.blockerator.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.blockerator.R
import app.blockerator.guard.AppInfo
import app.blockerator.ui.AppCard
import app.blockerator.ui.BigButton
import app.blockerator.ui.EmojiBadge
import app.blockerator.ui.LadderRow
import app.blockerator.ui.PermissionState
import app.blockerator.ui.StepDots
import app.blockerator.ui.UiState
import app.blockerator.ui.theme.Brand

const val SETUP_WELCOME = 0
const val SETUP_APPS = 1
const val SETUP_LIMITS = 2
const val SETUP_PERMISSIONS = 3
const val SETUP_INVISIBLE = 4
private const val SETUP_STEPS = 5

data class SetupLimits(val free: Int, val step: Int, val goal: Int)

@Composable
fun SetupScreen(
    step: Int,
    onStep: (Int) -> Unit,
    apps: List<AppInfo>?,
    selectedApps: Set<String>,
    onToggleApp: (String, Boolean) -> Unit,
    limits: SetupLimits,
    onLimits: (SetupLimits) -> Unit,
    permissions: PermissionState,
    onAllowOverlay: () -> Unit,
    onAllowUsage: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onEnableProtection: () -> Unit,
    hidingSpot: String,
    onShuffle: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (step > SETUP_WELCOME) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onStep(step - 1) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                }
                Spacer(Modifier.weight(1f))
                StepDots(SETUP_STEPS, step, Modifier.padding(end = 20.dp))
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it * dir / 3 } + fadeOut())
            },
            label = "setup",
            modifier = Modifier.weight(1f),
        ) { current ->
            when (current) {
                SETUP_WELCOME -> WelcomeStep(onNext = { onStep(SETUP_APPS) })
                SETUP_APPS -> AppsStep(apps, selectedApps, onToggleApp, onNext = { onStep(SETUP_LIMITS) })
                SETUP_LIMITS -> LimitsStep(limits, onLimits, onNext = { onStep(SETUP_PERMISSIONS) })
                SETUP_PERMISSIONS -> PermissionsStep(
                    permissions, onAllowOverlay, onAllowUsage, onOpenAppInfo, onEnableProtection
                )
                else -> InvisibleStep(hidingSpot, onShuffle, onFinish)
            }
        }
    }
}

@Composable
private fun StepPage(
    bottom: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            content()
            Spacer(Modifier.height(24.dp))
        }
        Box(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) { bottom() }
    }
}

// ---------- 1. Welcome ----------

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    StepPage(bottom = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BigButton(stringResource(R.string.welcome_cta), onNext)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.welcome_private),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(Brand.hero)
                .padding(vertical = 36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(96.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Text("⏳", fontSize = 48.sp) }
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Feature("🧮", Brand.Violet, R.string.welcome_f1_title, R.string.welcome_f1_body)
        Feature("🌬️", Brand.Sky, R.string.welcome_f2_title, R.string.welcome_f2_body)
        Feature("📕", Brand.Amber, R.string.welcome_f3_title, R.string.welcome_f3_body)
    }
}

@Composable
private fun Feature(emoji: String, tint: Color, title: Int, body: Int) {
    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        EmojiBadge(emoji, tint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- 2. Apps ----------

@Composable
private fun AppsStep(
    apps: List<AppInfo>?,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onNext: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.apps_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
        AppPicker(apps, selected, onToggle, Modifier.weight(1f).padding(horizontal = 4.dp))
        Box(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            BigButton(
                if (selected.isEmpty()) stringResource(R.string.apps_none) else stringResource(R.string.next),
                onNext,
                enabled = selected.isNotEmpty(),
            )
        }
    }
}

// ---------- 3. Limits ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceRow(label: String, options: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { value ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(stringResource(R.string.minutes_short, value)) },
                shape = RoundedCornerShape(14.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun LimitsStep(limits: SetupLimits, onLimits: (SetupLimits) -> Unit, onNext: () -> Unit) {
    StepPage(bottom = { BigButton(stringResource(R.string.next), onNext) }) {
        Text(stringResource(R.string.limits_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.limits_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        ChoiceRow(stringResource(R.string.limits_free), listOf(3, 5, 10, 15, 20, 30), limits.free) {
            onLimits(limits.copy(free = it))
        }
        ChoiceRow(stringResource(R.string.limits_step), listOf(3, 5, 10, 15), limits.step) {
            onLimits(limits.copy(step = it))
        }
        ChoiceRow(stringResource(R.string.limits_goal), listOf(15, 20, 30, 45, 60), limits.goal) {
            onLimits(limits.copy(goal = it))
        }
        LadderCard(UiState.ladder(limits.free, limits.step), limits.free)
    }
}

@Composable
fun LadderCard(rows: List<LadderRow>, freeMinutes: Int) {
    AppCard {
        Text(stringResource(R.string.ladder_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        LadderLine(stringResource(R.string.ladder_free_range, freeMinutes), stringResource(R.string.ladder_free), MaterialTheme.colorScheme.secondary, 0)
        rows.forEach { row ->
            val text = if (row.times > 1) stringResource(R.string.ladder_times, row.example, row.times) else row.example
            LadderLine(stringResource(R.string.minutes_short, row.atMinutes), text, levelColor(row.level), row.level)
        }
        LadderLine("…", "", MaterialTheme.colorScheme.outline, -1)
    }
}

fun levelColor(level: Int): Color = when (level) {
    0 -> Brand.Mint
    1 -> Color(0xFF4DABF7)
    2 -> Brand.Violet
    3 -> Color(0xFFBE4BDB)
    4 -> Brand.Amber
    else -> Brand.Coral
}

@Composable
private fun LadderLine(time: String, text: String, color: Color, level: Int) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            time,
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        if (level > 0) {
            Text(
                stringResource(R.string.ladder_level_short, level),
                style = MaterialTheme.typography.labelMedium,
                color = color,
                modifier = Modifier.width(28.dp),
            )
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

// ---------- 4. Permissions ----------

@Composable
private fun PermissionsStep(
    state: PermissionState,
    onAllowOverlay: () -> Unit,
    onAllowUsage: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onEnable: () -> Unit,
) {
    val ready = state.overlay && state.usage
    StepPage(bottom = {
        BigButton(
            stringResource(if (ready) R.string.perm_cta else R.string.perm_cta_waiting),
            onEnable,
            enabled = ready,
        )
    }) {
        Text(stringResource(R.string.perm_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.perm_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        PermissionCard(1, "📲", R.string.perm_overlay_title, R.string.perm_overlay_body, state.overlay, onAllowOverlay)
        Spacer(Modifier.height(12.dp))
        PermissionCard(2, "📊", R.string.perm_usage_title, R.string.perm_usage_body, state.usage, onAllowUsage)
        AnimatedVisibility(state.showRestrictedHelp) {
            Column {
                Spacer(Modifier.height(16.dp))
                RestrictedHelp(onOpenAppInfo)
            }
        }
    }
}

@Composable
private fun PermissionCard(
    number: Int,
    emoji: String,
    title: Int,
    body: Int,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    val green = MaterialTheme.colorScheme.secondary
    AppCard(
        modifier = if (granted) Modifier.border(2.dp, green, MaterialTheme.shapes.large) else Modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                EmojiBadge(emoji, if (granted) green else Brand.Violet, 48.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.perm_step, number),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                )
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        if (granted) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.perm_granted),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        } else {
            BigButton(stringResource(R.string.perm_allow), onAllow, Modifier.height(50.dp))
        }
    }
}

@Composable
private fun RestrictedHelp(onOpenAppInfo: () -> Unit) {
    AppCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔓", fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.restricted_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.restricted_why),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Spacer(Modifier.height(12.dp))
        listOf(
            R.string.restricted_step1, R.string.restricted_step2,
            R.string.restricted_step3, R.string.restricted_step4,
        ).forEachIndexed { i, res ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onTertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(res),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onOpenAppInfo, shape = RoundedCornerShape(14.dp)) {
            Text(stringResource(R.string.restricted_open), color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.restricted_no_menu),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
        )
    }
}

// ---------- 5. Make it invisible ----------

@Composable
private fun InvisibleStep(spot: String, onShuffle: () -> Unit, onFinish: () -> Unit) {
    StepPage(bottom = {
        Column {
            BigButton(stringResource(R.string.invisible_finish), onFinish)
            TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.invisible_later))
            }
        }
    }) {
        Text(stringResource(R.string.invisible_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.invisible_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        HidingSpotCard(spot, stale = false, onShuffle = onShuffle)
    }
}

@Composable
fun HidingSpotCard(spot: String, stale: Boolean, onShuffle: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge("🙈", Brand.Amber)
            Spacer(Modifier.width(14.dp))
            Text(
                stringResource(R.string.invisible_spot_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(onClick = onShuffle, shape = RoundedCornerShape(14.dp)) {
                Text("🎲  " + stringResource(R.string.hide_shuffle))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            spot.ifEmpty { stringResource(R.string.hide_empty) },
            style = if (spot.isEmpty()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge,
            color = if (spot.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        if (stale) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.hide_stale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
