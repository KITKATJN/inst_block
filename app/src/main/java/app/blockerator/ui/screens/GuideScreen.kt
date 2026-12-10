package app.blockerator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.blockerator.R
import app.blockerator.guard.AppInfo
import app.blockerator.ui.AppCard
import app.blockerator.ui.EmojiBadge
import app.blockerator.ui.SectionLabel
import app.blockerator.ui.theme.Brand

val CHECKLIST = listOf(
    "off_home" to R.string.check_off_home,
    "folder" to R.string.check_folder,
    "notifications" to R.string.check_notifications,
    "logout" to R.string.check_logout,
    "grayscale" to R.string.check_grayscale,
    "charger" to R.string.check_charger,
)

@Composable
fun GuideScreen(
    checked: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    apps: List<AppInfo>,
    onNotifications: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(stringResource(R.string.guide_title), onBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Text(
                stringResource(R.string.guide_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Law(1, "🙈", Brand.Amber, R.string.guide_1_title, R.string.guide_1_body)
            Law(2, "🌫️", Brand.Sky, R.string.guide_2_title, R.string.guide_2_body)
            Law(3, "🧮", Brand.Violet, R.string.guide_3_title, R.string.guide_3_body)
            Law(4, "🔗", Brand.Coral, R.string.guide_4_title, R.string.guide_4_body)

            SectionLabel(stringResource(R.string.guide_checklist), Modifier.padding(top = 12.dp))
            AppCard {
                val done = CHECKLIST.count { it.first in checked }
                Text(
                    "$done / ${CHECKLIST.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                CHECKLIST.forEach { (key, label) ->
                    val isChecked = key in checked
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggle(key, !isChecked) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = { onToggle(key, it) })
                        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if (apps.isNotEmpty()) {
                SectionLabel(stringResource(R.string.guide_silence), Modifier.padding(top = 12.dp))
                AppCard {
                    apps.forEach { app ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app.pkg, app.label)
                            Spacer(Modifier.width(14.dp))
                            Text(app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            FilledTonalButton(onClick = { onNotifications(app.pkg) }, shape = RoundedCornerShape(14.dp)) {
                                Text("🔕  " + stringResource(R.string.guide_notifications_short))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Law(number: Int, emoji: String, tint: Color, title: Int, body: Int) {
    AppCard(Modifier.padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji, tint)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    stringResource(R.string.guide_law, number),
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                )
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
