@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.md3.widgets.BuildConfig
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.update.AppUpdate
import dev.md3.widgets.update.Trouble
import dev.md3.widgets.update.Version

/** Opens a page in the browser. */
fun browse(context: Context, page: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, page.toUri()))
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.no_app, android.widget.Toast.LENGTH_SHORT).show()
    }
}

/** Installs, or first leads to where Android wants the user to allow that. */
private fun install(context: Context) {
    if (AppUpdate.mayInstall(context)) return AppUpdate.install(context)
    android.widget.Toast.makeText(context, R.string.update_permission, android.widget.Toast.LENGTH_LONG).show()
    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()))
}

private val Badges = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Sunny, MaterialShapes.Clover8Leaf)

@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val latest = AppUpdate.latest
    Screen {
        item { PageTitle(stringResource(R.string.updates), onBack) }
        AppUpdate.trouble?.let { trouble ->
            item(key = "trouble") {
                RowGroup { GroupRow(Sym.error, stringResource(R.string.update_failed), stringResource(trouble.text), MaterialShapes.Cookie6Sided) }
            }
        }
        item(key = "state") {
            AnimatedContent(latest?.tag, label = "version") { tag -> if (tag == null || latest == null) UpToDate() else Offer(latest) }
        }
        AppUpdate.versions.forEach { version ->
            item(key = version.tag) {
                ExpressiveCard {
                    Text(version.title.ifEmpty { version.tag }, style = MaterialTheme.typography.titleLarge)
                    Text(version.date, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Notes(version.notes)
                }
            }
        }
        item(key = "automatic") {
            ExpressiveCard {
                SwitchLine(stringResource(R.string.update_automatic), stringResource(R.string.update_automatic_hint), AppUpdate.automatic) { AppUpdate.setAutomatic(context, it) }
            }
        }
    }
}

private val Trouble.text get() = when (this) {
    Trouble.OFFLINE -> R.string.update_offline
    Trouble.BUSY -> R.string.update_busy
    Trouble.BROKEN -> R.string.update_broken
    Trouble.DAMAGED -> R.string.update_damaged
    Trouble.REFUSED -> R.string.update_refused
}

@Composable
private fun UpToDate() = ExpressiveCard {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        MorphBadge(Badges, MaterialTheme.colorScheme.primaryContainer, Modifier.size(72.dp)) { Symbol(Sym.check, size = 32) }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.up_to_date), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.version_is, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (AppUpdate.checked > 0) Text(
                if (System.currentTimeMillis() - AppUpdate.checked < DateUtils.MINUTE_IN_MILLIS) stringResource(R.string.update_checked_now)
                else stringResource(R.string.update_checked, DateUtils.getRelativeTimeSpanString(AppUpdate.checked, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Button({ AppUpdate.check(context, true) }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 56.dp), enabled = !AppUpdate.checking, shapes = ButtonDefaults.shapes()) {
        AnimatedContent(AppUpdate.checking, label = "checking") { checking ->
            if (checking) LoadingIndicator(Modifier.size(32.dp)) else Text(stringResource(R.string.update_check), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Offer(version: Version) = ExpressiveCard(color = MaterialTheme.colorScheme.primaryContainer) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        MorphBadge(Badges, MaterialTheme.colorScheme.primary, Modifier.size(72.dp)) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimary) { Symbol(Sym.system_update, size = 32) }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.update_ready), style = MaterialTheme.typography.bodyMedium)
            Text(version.number, style = MaterialTheme.typography.displaySmall)
            Text(
                listOf(stringResource(R.string.update_from, BuildConfig.VERSION_NAME), if (version.size > 0) Formatter.formatShortFileSize(context, version.size) else "").filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    val progress = AppUpdate.progress
    AnimatedContent(progress != null || AppUpdate.installing, Modifier.padding(top = 16.dp), label = "download") { busy ->
        if (busy) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The share arrives in steps; the bar flows between them.
            val shown by animateFloatAsState(progress ?: 1f, ProgressIndicatorDefaults.ProgressAnimationSpec, label = "share")
            LinearWavyProgressIndicator({ shown }, Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (progress == null || progress >= 1f) stringResource(R.string.update_installing) else stringResource(R.string.update_downloading, (progress * 100).toInt()),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                )
                if (progress != null && progress < 1f) TextButton({ AppUpdate.cancel() }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) }
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ if (version.apk != null) install(context) else browse(context, version.page) }, modifier = Modifier.weight(1f).heightIn(min = 56.dp), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.update_install), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton({ browse(context, version.page) }, modifier = Modifier.heightIn(min = 56.dp), shapes = ButtonDefaults.shapes()) { Text("GitHub") }
        }
    }
}

/** On the first page, while there is something newer. */
@Composable
fun UpdateCard(open: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = AppUpdate.news ?: return
    val later = stringResource(R.string.later)
    PressCard(open, modifier.fillMaxWidth(), MaterialTheme.colorScheme.tertiaryContainer) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            SymbolBadge(Sym.system_update, MaterialShapes.Cookie9Sided, MaterialTheme.colorScheme.tertiary, size = 52.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.update_ready), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.version_is, version.number), style = MaterialTheme.typography.bodyMedium)
            }
            IconButton({ AppUpdate.hide(context) }, Modifier.semantics { contentDescription = later }) { Symbol(Sym.close) }
        }
    }
}

/** The little Markdown that release notes use: headings, lists, bold words and links. */
@Composable
private fun Notes(text: String) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val lines = remember(text) { text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("<!--") } }
    lines.forEach { line ->
        when {
            line.startsWith("#") -> Text(line.trimStart('#', ' '), Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            line.startsWith("- ") || line.startsWith("* ") -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", color = MaterialTheme.colorScheme.primary)
                Text(marked(line.drop(2)), style = MaterialTheme.typography.bodyMedium)
            }
            else -> Text(marked(line), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun marked(line: String): AnnotatedString = buildAnnotatedString {
    line.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1").replace("`", "").split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}
