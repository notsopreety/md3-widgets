@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.md3.widgets.AboutActivity
import dev.md3.widgets.BuildConfig
import dev.md3.widgets.UpdateActivity
import dev.md3.widgets.update.AppUpdate
import dev.md3.widgets.DeskActivity
import dev.md3.widgets.Granter
import dev.md3.widgets.R
import dev.md3.widgets.ThemeMode
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Setting
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.engine.Tint
import dev.md3.widgets.engine.Wallpaper
import dev.md3.widgets.engine.range
import dev.md3.widgets.engine.toggle
import dev.md3.widgets.widget.Config
import dev.md3.widgets.widget.GithubSource
import dev.md3.widgets.widget.LightSource
import dev.md3.widgets.widget.LyricsSource
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WebJob
import dev.md3.widgets.widget.WidgetStore

@Composable
fun SettingsScreen(granter: Granter, version: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    Screen {
        item {
            PageTitle(stringResource(R.string.settings), onBack)
        }
        item { SectionHeader(stringResource(R.string.appearance)) }
        item { ThemeCard() }
        item { SourceCard() }
        item { PaletteCard() }
        item {
            RowGroup {
                GroupRow(
                    R.drawable.rounded_wallpaper,
                    stringResource(R.string.wallpaper),
                    stringResource(R.string.wallpaper_description),
                    MaterialShapes.Cookie9Sided,
                ) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                    } catch (_: ActivityNotFoundException) {
                        // Some ROMs ship without a wallpaper picker; there is nothing to open.
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.widget_colours)) }
        item { ColoursCard() }
        item { CommonCard(LOOK) }
        item { SectionHeader(stringResource(R.string.glass)) }
        item { BackdropCard() }
        item { CommonCard(GLASS) }
        item { SectionHeader(stringResource(R.string.behaviour)) }
        item { BehaviourCard() }
        item { SectionHeader(stringResource(R.string.ai)) }
        item { MindCard() }
        item { SectionHeader(stringResource(R.string.opens)) }
        item { SlotRows() }
        item { NotesCard() }
        item { SectionHeader(stringResource(R.string.weather)) }
        item { PlaceCard(granter, version) }
        item { SectionHeader(stringResource(R.string.you)) }
        item { YouCard() }
        item { SectionHeader(stringResource(R.string.goals)) }
        item { CommonCard(GOALS) }
        item { SectionHeader(stringResource(R.string.connections)) }
        item { LyricsCard() }
        item { Connections(version) }
        item { SectionHeader(stringResource(R.string.permissions)) }
        item { GrantRows(granter, version) }
        item { SectionHeader(stringResource(R.string.about)) }
        item {
            RowGroup {
                val news = AppUpdate.latest
                GroupRow(
                    Sym.system_update, stringResource(R.string.updates),
                    if (news == null) stringResource(R.string.version_is, BuildConfig.VERSION_NAME) else stringResource(R.string.update_to, news.number), MaterialShapes.Cookie9Sided,
                ) { context.startActivity(Intent(context, UpdateActivity::class.java)) }
                GroupRow(Sym.info, stringResource(R.string.about), stringResource(R.string.about_hint), MaterialShapes.Clover4Leaf) {
                    context.startActivity(Intent(context, AboutActivity::class.java))
                }
            }
        }
    }
}

@Composable
private fun ThemeCard() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(ThemeMode.saved(context)) }
    ExpressiveCard {
        Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
        ButtonRow(ThemeMode.entries.map { it to stringResource(it.label) }, selected) {
            selected = it
            ThemeMode.save(context, it)
        }
    }
}

@Composable
private fun SourceCard() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(Config.colours(context)) }
    ExpressiveCard {
        Text(stringResource(R.string.colours_from), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.colours_from_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ButtonRow(Config.Colours.entries.map { it to stringResource(it.label) }, selected) {
            selected = it
            Wallpaper.choose(context, it)
            Updater.refresh(context, moving = false)
        }
    }
}

@Composable
private fun ColoursCard() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(WidgetStore.scheme(context)) }
    ExpressiveCard {
        Text(stringResource(R.string.widget_colours_hint), style = MaterialTheme.typography.bodyMedium)
        SchemePicker(selected) {
            selected = it
            WidgetStore.putScheme(context, it)
            Updater.refresh(context)
        }
    }
}

/** Settings every widget has of its own too; here they are set for all that were not told otherwise. */
@Composable
private fun CommonCard(settings: List<Setting>) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    fun put(setting: Setting, value: Any) {
        WidgetStore.putCommon(context, setting.key, value)
        if (setting.key == "dailyGoal") WidgetStore.putCommon(context, "waterGoal", value)
        version++
    }
    Surface(Modifier.fillMaxWidth(), CardShape, MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(vertical = 8.dp)) {
            settings.forEach { setting ->
                val saved = remember(version) { WidgetStore.common(context, setting.key) }
                when (setting) {
                    is Setting.Toggle -> ToggleRow(setting, saved as? Boolean ?: setting.default) { put(setting, it) }
                    is Setting.Range -> RangeRow(setting, saved as? Int ?: setting.default) { put(setting, it) }
                    else -> Unit
                }
            }
        }
    }
}

/** One palette for the app and all widgets that have none of their own. */
@Composable
private fun PaletteCard() {
    val context = LocalContext.current
    val (key, hue) = Wallpaper.tint
    fun put(key: String, hue: Int) {
        Wallpaper.paint(context, key, hue)
        Updater.refresh(context, moving = false)
    }
    ExpressiveCard {
        Text(stringResource(R.string.palette), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.palette_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PalettePicker(key, hue, stringResource(R.string.automatic)) { put(it, hue) }
        if (key == Tint.CUSTOM) RangeRow(range("hue", stringResource(R.string.hue), 200, 0, 350, 10, "°"), hue) { put(key, it) }
    }
}

private val GLASS = listOf(
    toggle("glass", "Liquid glass", false), range("blur", "Blur radius", 2, 0, 30, 1, " dp"), range("bendHeight", "Refraction height", 24, 4, 60, 2, " dp"),
    range("bend", "Refraction amount", 52, 0, 120, 4, " dp"), range("prism", "Chromatic aberration", 50, 0, 100, 5, "%"),
    range("clear", "Clearness", 70, 10, 100, 10, "%"), toggle("fluid", "Ripple when tapped", true),
)

private val LOOK = listOf(toggle("shadow", "Shadow", false), toggle("tint", "See-through background", false))

private val GOALS = listOf(
    range("goal", "Steps a day", 8000, 1000, 30000, 500), range("sleepGoal", "Sleep, hours", 8, 4, 12, 1),
    range("moveGoal", "Minutes of exercise a day", 30, 10, 180, 5), range("burnGoal", "Active calories a day", 400, 100, 2000, 50),
    range("dailyGoal", "Glasses of water a day", 8, 1, 12, 1),
    range("bedHour", "Bedtime, hour", 23, 0, 23, 1), range("bedMinute", "Bedtime, minute", 0, 0, 55, 5),
)

@Composable
private fun BehaviourCard() {
    val context = LocalContext.current
    var motion by remember { mutableStateOf(Config.motion(context)) }
    var hours by remember { mutableStateOf(Config.hours(context)) }
    ExpressiveCard {
        Text(stringResource(R.string.motion), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.motion_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ButtonRow(Config.Motion.entries.map { it to stringResource(it.label) }, motion) {
            motion = it
            Config.put(context, it)
        }
        Text(stringResource(R.string.hours), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.titleMedium)
        ButtonRow(Config.Hours.entries.map { it to stringResource(it.label) }, hours) {
            hours = it
            Config.put(context, it)
        }
    }
}

/** What the widgets call the user, and whose GitHub activity they show. */
@Composable
fun YouCard() {
    val context = LocalContext.current
    var name by remember { mutableStateOf(Config.name(context)) }
    var login by remember { mutableStateOf(GithubSource.login(context)) }
    fun saveLogin() {
        if (login.trim() == GithubSource.login(context)) return
        GithubSource.setLogin(context, login)
        if (login.isNotBlank()) WebJob.Feed.GITHUB.now(context)
        Updater.news(context, Need.GITHUB)
    }
    // Also when the user just leaves.
    val save by rememberUpdatedState(::saveLogin)
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { save() }
    DisposableEffect(Unit) { onDispose { save() } }
    ExpressiveCard {
        OutlinedTextField(
            name, { name = it; Config.putName(context, it) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.your_name)) },
            singleLine = true, shape = RoundedCornerShape(16.dp), supportingText = { Text(stringResource(R.string.your_name_hint)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            login, { login = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text(stringResource(R.string.github_user)) },
            singleLine = true, shape = RoundedCornerShape(16.dp), supportingText = { Text(stringResource(R.string.need_github_hint)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions { saveLogin(); defaultKeyboardAction(ImeAction.Done) },
        )
    }
}

@Composable
fun LyricsCard() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(WidgetStore.common(context, LyricsSource.SETTING) == true) }
    ExpressiveCard {
        SwitchLine(stringResource(R.string.lyrics), stringResource(R.string.lyrics_hint), on) {
            on = it
            WidgetStore.putCommon(context, LyricsSource.SETTING, it)
            Updater.refresh(context, { _, spec -> Need.LYRICS in spec.needs })
        }
    }
}

@Composable
private fun Connections(version: Int) {
    val context = LocalContext.current
    val home = remember(version) { LightSource.address(context) }
    RowGroup {
        GroupRow(Sym.home_iot_device, stringResource(R.string.home), home.ifEmpty { stringResource(R.string.not_connected) }, MaterialShapes.Cookie6Sided) {
            context.startActivity(DeskActivity.intent(context, "home"))
        }
    }
}
