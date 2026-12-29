@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.os.Build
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.md3.widgets.BuildConfig
import dev.md3.widgets.Category
import dev.md3.widgets.Library
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym

private const val SOURCE = "https://github.com/notsopreety/md3-widgets"

/** Who made this, from what, and where to turn to. */
@Composable
fun AboutScreen(onBack: () -> Unit, onOpenUpdates: () -> Unit) {
    val context = LocalContext.current
    fun open(page: String): () -> Unit = { browse(context, page) }
    Screen {
        item { PageTitle(stringResource(R.string.about), onBack) }
        item {
            ExpressiveCard(color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    MorphBadge(
                        remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Cookie12Sided, MaterialShapes.Flower, MaterialShapes.Sunny) },
                        MaterialTheme.colorScheme.primary, Modifier.padding(top = 12.dp, bottom = 16.dp).size(136.dp),
                    ) { Icon(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(112.dp), tint = MaterialTheme.colorScheme.onPrimary) }
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.version_is, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceEvenly) {
                        Figure("${Library.size}", stringResource(R.string.figure_widgets))
                        Figure("${Category.entries.size}", stringResource(R.string.figure_categories))
                        Figure("0", stringResource(R.string.figure_ads))
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.developer)) }
        item {
            ExpressiveCard {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                    MorphBadge(remember { listOf(MaterialShapes.Cookie7Sided, MaterialShapes.Cookie4Sided, MaterialShapes.Clover8Leaf) }, MaterialTheme.colorScheme.tertiaryContainer, Modifier.size(72.dp)) {
                        Text("SB", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Samir Badaila", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.developer_role), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
                    Button(open("https://github.com/notsopreety"), modifier = Modifier.weight(1f).heightIn(min = 48.dp), shapes = ButtonDefaults.shapes()) { Text("GitHub") }
                    OutlinedButton(open("https://www.samirbadaila.com.np"), modifier = Modifier.weight(1f).heightIn(min = 48.dp), shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.website)) }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.project)) }
        item {
            RowGroup {
                GroupRow(Sym.system_update, stringResource(R.string.updates), stringResource(R.string.updates_hint), MaterialShapes.Cookie9Sided, onOpenUpdates)
                GroupRow(Sym.code, stringResource(R.string.source), stringResource(R.string.source_hint), MaterialShapes.Cookie4Sided, open(SOURCE))
                GroupRow(Sym.star, stringResource(R.string.star), stringResource(R.string.star_hint), MaterialShapes.Sunny, open(SOURCE))
                GroupRow(Sym.bug_report, stringResource(R.string.report), stringResource(R.string.report_hint), MaterialShapes.Clover4Leaf, open("$SOURCE/issues"))
                GroupRow(Sym.widgets, stringResource(R.string.all_widgets), stringResource(R.string.all_widgets_hint), MaterialShapes.Gem, open("$SOURCE/blob/main/WIDGETS.md"))
            }
        }
        item { SectionHeader(stringResource(R.string.thanks)) }
        item {
            RowGroup {
                GroupRow(Sym.palette, "Material 3 Expressive", stringResource(R.string.thanks_material), MaterialShapes.Flower, open("https://m3.material.io"))
                GroupRow(Sym.partly_cloudy_day, "Open-Meteo", stringResource(R.string.thanks_weather), MaterialShapes.Sunny, open("https://open-meteo.com"))
                GroupRow(Sym.lyrics, "LRCLIB · MyMemory", stringResource(R.string.thanks_services), MaterialShapes.Cookie6Sided, open("https://lrclib.net"))
            }
        }
        item { SectionHeader(stringResource(R.string.fine_print)) }
        item {
            RowGroup {
                GroupRow(Sym.shield, stringResource(R.string.privacy), stringResource(R.string.privacy_hint), MaterialShapes.Cookie9Sided)
                GroupRow(Sym.gavel, stringResource(R.string.licence), stringResource(R.string.licence_hint), MaterialShapes.Pentagon, open("https://www.gnu.org/licenses/gpl-3.0.html"))
                GroupRow(
                    Sym.android, stringResource(R.string.android_version), stringResource(R.string.android_version_value, Build.VERSION.RELEASE, Build.VERSION.SDK_INT), MaterialShapes.Clover4Leaf,
                )
            }
        }
    }
}

@Composable
private fun Figure(number: String, label: String) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(number, style = MaterialTheme.typography.headlineMedium)
    Text(label, style = MaterialTheme.typography.bodyMedium)
}
