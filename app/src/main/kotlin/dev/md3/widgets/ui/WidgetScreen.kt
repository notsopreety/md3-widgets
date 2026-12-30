@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.md3.widgets.R
import dev.md3.widgets.apps.Apps
import dev.md3.widgets.engine.Contact
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import dev.md3.widgets.engine.Values
import dev.md3.widgets.widget.Setup
import dev.md3.widgets.widget.WidgetStore
import kotlin.math.roundToInt

/** What a widget's page can do; the activity knows how. */
class WidgetActions(
    val back: () -> Unit,
    val add: () -> Unit,
    /** Takes it off the home screen. */
    val remove: () -> Unit,
    val reset: () -> Unit,
    val put: (Setting, Any) -> Unit,
    /** Lets the user choose a picture or a contact for a setting. */
    val pick: (Setting) -> Unit,
    /** What the widget still lacks. */
    val setups: List<Setup>,
    val grant: (Setup) -> Unit,
)

/** The settings of one widget, built from its schema, under a preview that stays in view. [modifier] is for the preview. */
@Composable
fun WidgetScreen(scope: WidgetStore.Scope, values: Values, version: Int, changed: Boolean, actions: WidgetActions, modifier: Modifier = Modifier) {
    val minute by rememberMinute()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
            val preview = @Composable { place: Modifier ->
                Surface(place.then(modifier), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                    if (values.bool("glass")) BackdropBehind(values.int("shift"))
                    WidgetPreview(scope, version, minute, Modifier.padding(20.dp).fillMaxSize(), tile = true, seconds = true)
                }
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        PageHeader(scope, actions)
                        preview(Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp))
                    }
                    Options(scope, values, changed, actions, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                val tall = (maxHeight * 0.32f).coerceIn(160.dp, 320.dp)
                Column(Modifier.padding(horizontal = 16.dp).widthIn(max = 600.dp).align(Alignment.TopCenter)) {
                    PageHeader(scope, actions)
                    preview(Modifier.fillMaxWidth().height(tall))
                    Options(scope, values, changed, actions, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PageHeader(scope: WidgetStore.Scope, actions: WidgetActions) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeaderButton(R.drawable.rounded_arrow_back, stringResource(R.string.back), actions.back)
        Column {
            Text(
                scope.spec.name, style = MaterialTheme.typography.headlineSmall, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(if (scope.widgetId == null) R.string.scope_kind else R.string.scope_placed),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Options(scope: WidgetStore.Scope, values: Values, changed: Boolean, actions: WidgetActions, modifier: Modifier) {
    val groups = scope.spec.settings.filter { it.visible(values) }.groupBy { it.group }
    LazyColumn(
        modifier, contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (scope.widgetId == null) item(key = "add") { AddButton(actions.add) }
        actions.setups.forEach { setup ->
            item(key = "setup/${setup.title}") { Hint(setup) { actions.grant(setup) } }
        }
        if (values.bool("glass") && !Backdrop.ready) item(key = "backdrop") { BackdropCard() }
        groups.forEach { (name, settings) -> group(name, settings, values, actions) }
        if (scope.widgetId != null) item(key = "remove") {
            FilledTonalButton(
                actions.remove, modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 56.dp).animateItem(), shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
            ) {
                Symbol(Sym.delete)
                Text(stringResource(R.string.remove_from_home), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        if (changed) item(key = "reset") {
            TextButton(actions.reset, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 12.dp).animateItem()) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}

private fun LazyListScope.group(name: String, settings: List<Setting>, values: Values, actions: WidgetActions) {
    val put = actions.put
    item(key = "group/$name") { SectionHeader(name) }
    settings.forEachIndexed { i, setting ->
        item(key = setting.key, contentType = setting::class) {
            val top = if (i == 0) 28.dp else 6.dp
            val bottom = if (i == settings.lastIndex) 28.dp else 6.dp
            Surface(
                Modifier.fillMaxWidth().animateItem(), RoundedCornerShape(top, top, bottom, bottom),
                MaterialTheme.colorScheme.surfaceContainer,
            ) {
                when (setting) {
                    is Setting.Toggle -> ToggleRow(setting, values.bool(setting.key)) { put(setting, it) }
                    is Setting.Choice -> ChoiceRow(setting, values.choice(setting.key), values.hue()) { put(setting, it) }
                    is Setting.Range -> RangeRow(setting, values.int(setting.key)) { put(setting, it) }
                    is Setting.Photo -> PickRow(setting.label, null, values.text(setting.key).isNotEmpty(), { actions.pick(setting) }) { put(setting, "") }
                    is Setting.App -> AppRow(setting, values.text(setting.key)) { put(setting, it) }
                    is Setting.Contact -> Contact.of(values.text(setting.key)).let { chosen ->
                        PickRow(setting.label, chosen?.name, chosen != null, { actions.pick(setting) }) { put(setting, "") }
                    }
                    is Setting.Input -> InputRow(setting, values.text(setting.key)) { put(setting, it) }
                }
            }
        }
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    Button(onClick, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Icon(painterResource(R.drawable.rounded_add_to_home_screen), null, Modifier.size(24.dp))
        Text(stringResource(R.string.add_to_home), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Hint(setup: Setup, onClick: () -> Unit) = Box(Modifier.padding(top = 9.dp)) {
    RowGroup { GroupRow(setup.symbol, stringResource(setup.title), stringResource(setup.hint), MaterialShapes.Cookie9Sided, onClick) }
}

private val row = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)

@Composable
internal fun ToggleRow(setting: Setting.Toggle, on: Boolean, put: (Boolean) -> Unit) = Row(
    Modifier.toggleable(on, role = Role.Switch, onValueChange = put).then(row).heightIn(min = 40.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
) {
    Text(setting.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    Switch(on, null)
}

@Composable
private fun ChoiceRow(setting: Setting.Choice, selected: String, hue: Int, put: (String) -> Unit) = Column(row) {
    Text(setting.label, style = MaterialTheme.typography.titleMedium)
    if (setting.key == "palette") return@Column PalettePicker(selected, hue, onSelect = put)
    if (setting.key == WidgetStore.SCHEME) return@Column SchemePicker(selected, put)
    val short = setting.options.size <= 3 && setting.options.all { it.second.length <= 10 }
    if (short) {
        ButtonRow(setting.options, selected, put)
    } else {
        FlowRow(Modifier.selectableGroup().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            setting.options.forEach { (value, name) ->
                FilterChip(
                    selected == value, { put(value) }, { Text(name) },
                    Modifier.semantics { role = Role.RadioButton },
                )
            }
        }
    }
}

/** Up to three options as one connected group of buttons. */
@Composable
fun <T> ButtonRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { i, (value, name) ->
            ToggleButton(
                checked = selected == value,
                onCheckedChange = { onSelect(value) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.RadioButton },
            ) { Text(name, maxLines = 1) }
        }
    }
}

@Composable
internal fun RangeRow(setting: Setting.Range, value: Int, put: (Int) -> Unit) = Column(row) {
    // The thumb follows the finger; only whole steps are saved.
    var position by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val label = "$value${setting.unit}"
    Row {
        Text(setting.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(
        value = position,
        onValueChange = {
            position = it
            val step = setting.min + ((it - setting.min) / setting.step).roundToInt() * setting.step
            if (step != value) put(step.coerceAtMost(setting.max))
        },
        valueRange = setting.min.toFloat()..setting.max.toFloat(),
        modifier = Modifier.semantics {
            contentDescription = setting.label
            stateDescription = label
        },
    )
}

@Composable
private fun AppRow(setting: Setting.App, id: String, put: (String) -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val app = remember(id) { Apps.load(context, id) }
    PickRow(setting.label, app?.name, id.isNotEmpty(), { open = true }) { put("") }
    if (open) AppPicker({ open = false }, choose = put)
}

/** [detail] says what is chosen. */
@Composable
private fun PickRow(label: String, detail: String?, chosen: Boolean, pick: () -> Unit, remove: () -> Unit) = Row(
    row, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (chosen) TextButton(remove, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.remove)) }
    FilledTonalButton(pick, shapes = ButtonDefaults.shapes()) { Text(stringResource(if (chosen) R.string.change else R.string.choose)) }
}

@Composable
private fun InputRow(setting: Setting.Input, value: String, put: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        text, { text = it; put(it) }, row, label = { Text(setting.label) }, singleLine = true, shape = RoundedCornerShape(16.dp),
    )
}
