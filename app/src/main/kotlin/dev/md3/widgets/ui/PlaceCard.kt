@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Granter
import dev.md3.widgets.R
import dev.md3.widgets.engine.Need
import dev.md3.widgets.widget.Config
import dev.md3.widgets.widget.Place
import dev.md3.widgets.widget.Updater
import dev.md3.widgets.widget.WeatherStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

/** Where the weather is for: here, or in a city. Nothing goes online until one of them is chosen. */
@Composable
fun PlaceCard(granter: Granter, version: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unknown = stringResource(R.string.city_unknown)
    val offline = stringResource(R.string.weather_offline)
    fun report() = WeatherStore.latest(context)?.let { "${it.city}, ${it.temperature}${it.unit}" }
    var follows by remember(version) { mutableStateOf(WeatherStore.follows(context)) }
    var city by remember { mutableStateOf(WeatherStore.city(context)) }
    var units by remember { mutableStateOf(Config.units(context)) }
    var result by remember(version) { mutableStateOf(report()) }
    var busy by remember { mutableStateOf(false) }

    fun redraw() = Updater.refresh(context, { _, spec -> Need.WEATHER in spec.needs })
    fun fetch() {
        if (!WeatherStore.ready(context)) return redraw()
        busy = true
        scope.launch {
            result = withContext(Dispatchers.IO) {
                try {
                    if (WeatherStore.fetch(context)) report() else unknown
                } catch (_: IOException) {
                    offline
                } catch (_: JSONException) {
                    offline
                }
            }
            redraw()
            busy = false
        }
    }
    fun follow(on: Boolean) {
        if (on && !Place.allowed(context)) return granter.ask(listOf(Place.PERMISSION)) { if (Place.allowed(context)) follow(true) }
        WeatherStore.follow(context, on)
        follows = on
        result = null
        fetch()
    }
    ExpressiveCard {
        SwitchLine(stringResource(R.string.my_location), stringResource(R.string.my_location_hint), follows) { if (!busy) follow(it) }
        AnimatedVisibility(!follows) {
            Column {
                fun save() {
                    if (busy) return
                    WeatherStore.setCity(context, city)
                    result = null
                    fetch()
                }
                OutlinedTextField(
                    city, { city = it }, Modifier.fillMaxWidth().padding(top = 12.dp), label = { Text(stringResource(R.string.city)) },
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions { save() },
                )
                FilledTonalButton(::save, enabled = !busy, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.save)) }
            }
        }
        if (busy) LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 16.dp))
        else Text(result ?: stringResource(R.string.city_hint), Modifier.padding(top = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.units), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
        ButtonRow(Config.Units.entries.map { it to stringResource(it.label) }, units) {
            units = it
            Config.put(context, it)
            WeatherStore.forget(context)
            if (!busy) fetch()
        }
    }
}
