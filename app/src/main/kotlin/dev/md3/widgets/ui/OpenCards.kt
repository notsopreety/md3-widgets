package dev.md3.widgets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Launches
import dev.md3.widgets.R
import dev.md3.widgets.apps.Apps

/** Who answers when a widget's AI button is tapped, and where. */
@Composable
fun MindCard() {
    val context = LocalContext.current
    var mind by remember { mutableStateOf(Launches.mind(context)) }
    var web by remember { mutableStateOf(Launches.mindOnWeb(context)) }
    var picking by remember { mutableStateOf(false) }
    val other = remember(mind, picking) { Apps.load(context, Launches.mindApp(context))?.name }
    ExpressiveCard {
        Text(stringResource(R.string.mind), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.mind_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.padding(vertical = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val all = listOf("phone" to stringResource(R.string.mind_phone)) + Launches.Mind.entries.map { it.key to it.label } +
                ("app" to (other?.takeIf { mind == "app" } ?: stringResource(R.string.mind_other)))
            all.forEach { (key, name) ->
                FilterChip(mind == key, {
                    if (key == "app") picking = true else { mind = key; Launches.putMind(context, key) }
                }, { Text(name) }, Modifier.semantics { role = Role.RadioButton })
            }
        }
        ButtonRow(listOf(false to stringResource(R.string.mind_in_app), true to stringResource(R.string.mind_on_web)), web) {
            web = it
            Launches.putMindOnWeb(context, it)
        }
    }
    if (picking) AppPicker({ picking = false }) { mind = "app"; Launches.putMind(context, "app", it) }
}

/** Which weather, health, clock app and so on the widgets open. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SlotRows() {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var picking by remember { mutableStateOf<Launches.Slot?>(null) }
    val shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Cookie6Sided, MaterialShapes.Sunny)
    RowGroup {
        Launches.Slot.entries.forEachIndexed { i, slot ->
            val name = remember(version) { Apps.load(context, Launches.chosen(context, slot))?.name }
            GroupRow(slot.symbol, stringResource(slot.label), name ?: stringResource(R.string.automatic), shapes[i % shapes.size]) { picking = slot }
        }
    }
    picking?.let { slot -> AppPicker({ picking = null }, stringResource(R.string.automatic)) { Launches.choose(context, slot, it); version++ } }
}

/** Whether notes are written here or in Google Keep. */
@Composable
fun NotesCard() {
    val context = LocalContext.current
    var keep by remember { mutableStateOf(Launches.keep(context)) }
    ExpressiveCard {
        Text(stringResource(R.string.notes_in), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(if (keep && !Launches.has(context, Launches.KEEP)) R.string.keep_missing else R.string.notes_in_hint),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ButtonRow(listOf(false to stringResource(R.string.notes_here), true to "Google Keep"), keep) {
            keep = it
            Launches.putKeep(context, it)
        }
    }
}
