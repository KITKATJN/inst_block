package app.blockerator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.blockerator.R
import app.blockerator.ui.AppCard
import app.blockerator.ui.EmojiBadge
import app.blockerator.ui.SectionLabel
import app.blockerator.ui.SettingsValues
import app.blockerator.ui.UiState
import app.blockerator.ui.theme.Brand
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    values: SettingsValues,
    onChange: (SettingsValues) -> Unit,
    permissionsOk: Boolean,
    onPermissions: () -> Unit,
    appsCount: Int,
    onApps: () -> Unit,
    showLanguage: Boolean,
    onLanguage: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(stringResource(R.string.settings), onBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            AppCard {
                SwitchRow(
                    stringResource(R.string.settings_protection),
                    stringResource(R.string.settings_protection_body),
                    values.enabled,
                ) { onChange(values.copy(enabled = it)) }
            }
            Spacer(Modifier.height(12.dp))
            NavRow("📱", Brand.Violet, stringResource(R.string.apps_title_short),
                pluralStringResource(R.plurals.apps_blocking, appsCount, appsCount), onApps)

            SectionLabel(stringResource(R.string.settings_limits), Modifier.padding(top = 12.dp))
            AppCard {
                SliderRow(stringResource(R.string.settings_free), values.freeMinutes, 1..60, 1) {
                    onChange(values.copy(freeMinutes = it))
                }
                Divider()
                SliderRow(stringResource(R.string.settings_step), values.stepMinutes, 1..30, 1) {
                    onChange(values.copy(stepMinutes = it))
                }
                Divider()
                SliderRow(stringResource(R.string.settings_goal), values.goalMinutes, 5..180, 5) {
                    onChange(values.copy(goalMinutes = it))
                }
            }
            Spacer(Modifier.height(12.dp))
            LadderCard(UiState.ladder(values.freeMinutes, values.stepMinutes), values.freeMinutes)

            SectionLabel(stringResource(R.string.settings_friction), Modifier.padding(top = 12.dp))
            AppCard {
                SliderRow(
                    stringResource(R.string.settings_pause), values.pauseSeconds, 0..30, 1,
                    format = { if (it == 0) stringResource(R.string.off) else stringResource(R.string.seconds_short, it) },
                ) { onChange(values.copy(pauseSeconds = it)) }
                Divider()
                SwitchRow(
                    stringResource(R.string.settings_strict),
                    stringResource(R.string.settings_strict_body),
                    values.strict,
                ) { onChange(values.copy(strict = it)) }
                Divider()
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = values.replacement,
                    onValueChange = { onChange(values.copy(replacement = it.take(80))) },
                    label = { Text(stringResource(R.string.settings_replacement)) },
                    placeholder = { Text(stringResource(R.string.settings_replacement_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionLabel(stringResource(R.string.settings_app), Modifier.padding(top = 12.dp))
            NavRow(
                if (permissionsOk) "✅" else "⚠️",
                if (permissionsOk) Brand.Mint else Brand.Coral,
                stringResource(R.string.settings_permissions),
                stringResource(if (permissionsOk) R.string.settings_permissions_ok else R.string.settings_permissions_missing),
                onPermissions,
            )
            if (showLanguage) {
                Spacer(Modifier.height(12.dp))
                NavRow("🌐", Brand.Sky, stringResource(R.string.settings_language),
                    stringResource(R.string.settings_language_body), onLanguage)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NavRow(emoji: String, tint: androidx.compose.ui.graphics.Color, title: String, body: String, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji, tint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Int,
    range: IntRange,
    step: Int,
    format: @Composable (Int) -> String = { stringResource(R.string.minutes_short, it) },
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(format(value), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
    // Continuous track (no tick marks); values are snapped to the step in onValueChange.
    Slider(
        value = value.coerceIn(range).toFloat(),
        onValueChange = { v ->
            val snapped = range.first + ((v - range.first) / step).roundToInt() * step
            if (snapped != value) onChange(snapped.coerceIn(range))
        },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
    )
}
