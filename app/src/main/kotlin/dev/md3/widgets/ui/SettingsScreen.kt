@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.md3.widgets.engine.Need
import dev.md3.widgets.BuildConfig
import dev.md3.widgets.R
import dev.md3.widgets.ThemeMode
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WeatherStore
import dev.md3.widgets.widget.WidgetStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Screen {
        item {
            HeaderButton(R.drawable.rounded_arrow_back, stringResource(R.string.back), onBack)
            Text(
                stringResource(R.string.settings),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(start = 8.dp, top = 24.dp).semantics { heading() },
            )
        }
        item { SectionHeader(stringResource(R.string.appearance)) }
        item { ThemeCard() }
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
        item { SectionHeader(stringResource(R.string.weather)) }
        item { WeatherCard() }
        item { SectionHeader(stringResource(R.string.about)) }
        item {
            RowGroup {
                GroupRow(
                    R.drawable.rounded_info,
                    stringResource(R.string.version),
                    BuildConfig.VERSION_NAME,
                    MaterialShapes.Clover4Leaf,
                )
                GroupRow(
                    R.drawable.rounded_phone_android,
                    stringResource(R.string.android_version),
                    stringResource(R.string.android_version_value, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
                    MaterialShapes.Cookie7Sided,
                )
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

/** The city for the clocks that show the weather. Nothing goes online while it is empty. */
@Composable
private fun WeatherCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unknown = stringResource(R.string.city_unknown)
    val offline = stringResource(R.string.weather_offline)
    var city by remember { mutableStateOf(WeatherStore.city(context)) }
    var result by remember { mutableStateOf(WeatherStore.latest(context)?.let { "${it.city}, ${it.temperature}°" }) }
    var busy by remember { mutableStateOf(false) }
    fun save() {
        if (busy) return
        WeatherStore.setCity(context, city)
        result = null
        if (city.isBlank()) return Updater.refresh(context, { _, spec -> Need.WEATHER in spec.needs })
        busy = true
        scope.launch {
            result = withContext(Dispatchers.IO) {
                try {
                    if (WeatherStore.fetch(context)) {
                        WeatherStore.latest(context)?.let { "${it.city}, ${it.temperature}°" }
                    } else {
                        unknown
                    }
                } catch (_: IOException) {
                    offline
                } catch (_: JSONException) {
                    offline
                }
            }
            Updater.refresh(context, { _, spec -> Need.WEATHER in spec.needs })
            busy = false
        }
    }
    ExpressiveCard {
        OutlinedTextField(
            city, { city = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.city)) },
            singleLine = true, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions { save() },
            supportingText = { Text(result ?: stringResource(R.string.city_hint)) },
        )
        FilledTonalButton(
            onClick = ::save, enabled = !busy, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 8.dp),
        ) { Text(stringResource(R.string.save)) }
    }
}
