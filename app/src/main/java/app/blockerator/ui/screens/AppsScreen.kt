package app.blockerator.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.blockerator.R
import app.blockerator.data.Prefs
import app.blockerator.guard.AppInfo
import app.blockerator.guard.InstalledApps
import app.blockerator.ui.BigButton
import app.blockerator.ui.SectionLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app's real icon, or its first letter in a circle while loading / if it has none. */
@Composable
fun AppIcon(pkg: String, label: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(InstalledApps.cachedIcon(pkg), pkg) {
        if (value == null) value = withContext(Dispatchers.IO) { InstalledApps.icon(context, pkg) }
    }
    val shape = RoundedCornerShape(size * 0.28f)
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size).clip(shape))
    } else {
        Box(
            Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Up to [max] icons overlapping like a stack of cards, for compact summaries. */
@Composable
fun AppIconStack(apps: List<AppInfo>, max: Int = 4, size: Dp = 36.dp) {
    // Negative spacing overlaps the icons like a hand of cards (and, unlike
    // Modifier.offset, the row really gets narrower).
    Row(horizontalArrangement = Arrangement.spacedBy(-10.dp)) {
        apps.take(max).forEach { app ->
            Box(
                Modifier
                    .clip(RoundedCornerShape(size * 0.32f))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(2.dp)
            ) { AppIcon(app.pkg, app.label, size) }
        }
    }
}

/**
 * Search + three sections (blocking / often distracting / everything else).
 * [apps] is null while the installed-app list is still loading.
 */
@Composable
fun AppPicker(
    apps: List<AppInfo>?,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.apps_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (apps == null) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }
        val visible = apps.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
        val blocking = visible.filter { it.pkg in selected }
        val suggested = visible.filter { it.pkg !in selected && it.pkg in Prefs.SUGGESTED }
        val rest = visible.filter { it.pkg !in selected && it.pkg !in Prefs.SUGGESTED }
        // Read texts here: the LazyColumn builder below is not a composable context.
        val blockingTitle = stringResource(R.string.apps_selected)
        val suggestedTitle = stringResource(R.string.apps_suggested)
        val allTitle = stringResource(R.string.apps_all)
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            section(blockingTitle, blocking, selected, onToggle)
            section(suggestedTitle, suggested, selected, onToggle)
            section(allTitle, rest, selected, onToggle)
        }
    }
}

private fun LazyListScope.section(
    title: String,
    apps: List<AppInfo>,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    if (apps.isEmpty()) return
    item(key = "header-$title") { SectionLabel(title, Modifier.padding(start = 20.dp, top = 12.dp)) }
    items(apps, key = { "$title-${it.pkg}" }) { app ->
        val on = app.pkg in selected
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (on) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.background)
                .clickable { onToggle(app.pkg, !on) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.pkg, app.label)
            Spacer(Modifier.width(14.dp))
            Text(app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = on, onCheckedChange = { onToggle(app.pkg, it) })
        }
    }
}

/** Full-screen version, opened from Home or Settings. */
@Composable
fun AppsScreen(
    apps: List<AppInfo>?,
    selected: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(stringResource(R.string.apps_title_short), onBack)
        Text(
            stringResource(R.string.apps_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        )
        AppPicker(apps, selected, onToggle, Modifier.weight(1f))
        Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            BigButton(
                if (selected.isEmpty()) stringResource(R.string.apps_none)
                else pluralStringResource(R.plurals.apps_done, selected.size, selected.size),
                onBack,
                enabled = selected.isNotEmpty(),
            )
        }
    }
}

@Composable
fun BlockedAppsRow(apps: List<AppInfo>, onEdit: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppIconStack(apps)
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                pluralStringResource(R.plurals.apps_blocking, apps.size, apps.size),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                apps.joinToString(", ") { it.label },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // The whole row is clickable; the chevron just says so.
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.apps_edit),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
