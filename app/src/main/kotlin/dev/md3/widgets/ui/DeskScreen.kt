@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Launches
import dev.md3.widgets.R
import dev.md3.widgets.engine.Languages
import dev.md3.widgets.engine.Need
import dev.md3.widgets.engine.Note
import dev.md3.widgets.engine.Occasion
import dev.md3.widgets.engine.Task
import dev.md3.widgets.widget.Desk
import dev.md3.widgets.widget.GithubSource
import dev.md3.widgets.widget.LightSource
import dev.md3.widgets.widget.TranslationSource
import dev.md3.widgets.widget.Updater
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

private val FieldShape = RoundedCornerShape(16.dp)

@Composable
fun DeskScreen(page: String, back: () -> Unit) {
    // Notes are read and written on one page: the list, or the note in question.
    var note by rememberSaveable { mutableStateOf(page.substringAfter("note:", "").toLongOrNull()) }
    val leave = { if (note != null && page == "notes") note = null else back() }
    androidx.activity.compose.BackHandler(note != null && page == "notes") { note = null }
    val title = when (page.substringBefore(':')) {
        "tasks" -> R.string.tasks
        "dates" -> R.string.dates
        "translate" -> R.string.translator
        "github" -> R.string.github
        "home" -> R.string.home
        else -> R.string.notes
    }
    val context = LocalContext.current
    var tasks by remember { mutableStateOf(Desk.tasks(context)) }
    var dates by remember { mutableStateOf(Desk.occasions(context)) }
    var notes by remember { mutableStateOf(Desk.notes(context)) }
    Screen {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HeaderButton(R.drawable.rounded_arrow_back, stringResource(R.string.back), leave)
                Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            }
        }
        val open = note
        when {
            title == R.string.tasks -> tasks(tasks.open, { Desk.put(context, it); tasks = Desk.tasks(context) }) { Desk.finish(context, it.id); tasks = Desk.tasks(context) }
            title == R.string.dates -> dates(dates) { Desk.saveOccasions(context, it); dates = it }
            title == R.string.translator -> item { TranslatorCard() }
            title == R.string.github -> item { GithubCard(back) }
            title == R.string.home -> item { HomeCard() }
            open != null -> item(key = "note/$open") {
                NoteCard(
                    notes.firstOrNull { it.id == open } ?: Note(if (open == 0L) System.currentTimeMillis() else open, "", ""),
                    { Desk.put(context, it); notes = Desk.notes(context); leave() }, { Desk.drop(context, it.id); notes = Desk.notes(context); leave() },
                )
            }
            else -> {
                item(key = "new") { Wide(stringResource(R.string.new_note)) { note = 0 } }
                items(notes, { it.id }) { one ->
                    ExpressiveCard(Modifier.animateItem()) {
                        Text(one.title.ifBlank { stringResource(R.string.untitled) }, style = MaterialTheme.typography.titleMedium)
                        if (one.text.isNotBlank()) Text(one.text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                        FilledTonalButton({ note = one.id }, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.change)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Wide(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, shapes = ButtonDefaults.shapes(), enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(label) }

/** A text field; a [ready] one can be typed into as soon as the page opens. */
@Composable
private fun Field(
    label: String, value: String, put: (String) -> Unit, lines: Int = 1, type: KeyboardType = KeyboardType.Text, hint: String? = null,
    ready: Boolean = false, done: (() -> Unit)? = null,
) {
    val focus = remember { FocusRequester() }
    if (ready) LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value, put, Modifier.fillMaxWidth().focusRequester(focus), label = { Text(label) }, shape = FieldShape, singleLine = lines == 1, minLines = lines,
        supportingText = hint?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            capitalization = if (type == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None, keyboardType = type,
            imeAction = if (done != null) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions { done?.invoke() },
    )
}

private fun LocalDate.long() = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@Composable
private fun DateDialog(start: LocalDate, close: () -> Unit, pick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = start.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        close,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { pick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                close()
            }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.done)) }
        },
        dismissButton = { TextButton(close, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state) }
}

private fun LazyListScope.tasks(all: List<Task>, put: (Task) -> Unit, finish: (Task) -> Unit) {
    item(key = "add") {
        var text by rememberSaveable { mutableStateOf("") }
        fun add() {
            if (text.isBlank()) return
            put(Task(System.currentTimeMillis(), text.trim(), null))
            text = ""
        }
        ExpressiveCard {
            Field(stringResource(R.string.add_task), text, { text = it }, ready = true, done = ::add)
            FilledTonalButton(::add, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 8.dp), enabled = text.isNotBlank()) { Text(stringResource(R.string.add)) }
        }
    }
    items(all, { it.id }) { task -> TaskCard(task, put, finish) }
}

@Composable
private fun LazyItemScope.TaskCard(task: Task, put: (Task) -> Unit, finish: (Task) -> Unit) = ExpressiveCard(Modifier.animateItem()) {
    var picking by remember { mutableStateOf(false) }
    Text(task.text, style = MaterialTheme.typography.titleMedium)
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton({ finish(task) }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.done)) }
        TextButton({ picking = true }, shapes = ButtonDefaults.shapes()) {
            Text(task.due?.let { stringResource(R.string.due_on, it.long()) } ?: stringResource(R.string.due))
        }
    }
    if (picking) DateDialog(task.due ?: LocalDate.now(), { picking = false }) { put(task.copy(due = it)) }
}

private fun LazyListScope.dates(all: List<Occasion>, save: (List<Occasion>) -> Unit) {
    item(key = "add") {
        var title by rememberSaveable { mutableStateOf("") }
        var date by rememberSaveable { mutableStateOf<LocalDate?>(null) }
        var yearly by rememberSaveable { mutableStateOf(false) }
        var picking by remember { mutableStateOf(false) }
        ExpressiveCard {
            Field(stringResource(R.string.date_name), title, { title = it })
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton({ picking = true }, shapes = ButtonDefaults.shapes()) { Text(date?.long() ?: stringResource(R.string.pick_date)) }
                FilterChip(yearly, { yearly = !yearly }, { Text(stringResource(R.string.every_year)) })
            }
            Wide(stringResource(R.string.add_date), title.isNotBlank() && date != null) {
                save(all + Occasion(System.currentTimeMillis(), title.trim(), date!!, yearly))
                title = ""
                date = null
            }
        }
        if (picking) DateDialog(date ?: LocalDate.now(), { picking = false }) { date = it }
    }
    items(all.sortedBy { it.next(LocalDate.now()) }, { it.id }) { one ->
        ExpressiveCard(Modifier.animateItem()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(one.title, style = MaterialTheme.typography.titleMedium)
                    Text(one.next(LocalDate.now()).long(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton({ save(all - one) }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.remove)) }
            }
        }
    }
}

@Composable
private fun NoteCard(note: Note, save: (Note) -> Unit, remove: (Note) -> Unit) = ExpressiveCard {
    var title by rememberSaveable { mutableStateOf(note.title) }
    var text by rememberSaveable { mutableStateOf(note.text) }
    Field(stringResource(R.string.note_title), title, { title = it }, ready = note.title.isEmpty() && note.text.isEmpty())
    Field(stringResource(R.string.note_text), text, { text = it }, lines = 6, hint = stringResource(R.string.note_hint))
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ save(note.copy(title = title.trim(), text = text.trimEnd())) }, shapes = ButtonDefaults.shapes(), enabled = title.isNotBlank() || text.isNotBlank()) {
            Text(stringResource(R.string.save))
        }
        TextButton({ remove(note) }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.remove)) }
    }
    val context = LocalContext.current
    if (Launches.has(context, Launches.KEEP)) FilledTonalButton({
        try {
            context.startActivity(Launches.toKeep(title.trim(), text.trimEnd()))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }, shapes = ButtonDefaults.shapes(), enabled = title.isNotBlank() || text.isNotBlank()) { Text(stringResource(R.string.send_to_keep)) }
}

@Composable
private fun TranslatorCard() = ExpressiveCard {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var now by remember { mutableStateOf(TranslationSource.read(context, emptyList())) }
    var text by rememberSaveable { mutableStateOf(now.text) }
    var busy by remember { mutableStateOf(false) }
    Languages(stringResource(R.string.from), listOf("auto") + Languages.all.keys, now.from) { now = now.copy(from = it) }
    Languages(stringResource(R.string.to), Languages.all.keys.toList(), now.to) { now = now.copy(to = it) }
    Field(stringResource(R.string.text), text, { text = it.take(500) }, lines = 3, hint = stringResource(R.string.translate_hint), ready = true)
    Wide(stringResource(R.string.translate), !busy && text.isNotBlank()) {
        busy = true
        scope.launch {
            now = withContext(Dispatchers.IO) { TranslationSource.translate(context, now.copy(text = text.trim())) }
            busy = false
        }
    }
    val shown = if (now.failed) stringResource(R.string.translate_failed) else now.result
    if (shown.isNotEmpty()) Text(shown, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineSmall)
    if (now.result.isNotEmpty() && !now.failed) FilledTonalButton(
        { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, now.result))) } }, shapes = ButtonDefaults.shapes(), modifier = Modifier.padding(top = 8.dp),
    ) { Text(stringResource(R.string.copy)) }
}

@Composable
private fun Languages(label: String, codes: List<String>, chosen: String, put: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(codes.sortedBy { it != chosen }, { it }) { code -> FilterChip(code == chosen, { put(code) }, { Text(Languages.name(code)) }) }
    }
}

@Composable
private fun GithubCard(back: () -> Unit) = ExpressiveCard {
    val context = LocalContext.current
    var login by rememberSaveable { mutableStateOf(GithubSource.login(context)) }
    fun save() {
        GithubSource.setLogin(context, login)
        dev.md3.widgets.widget.WebJob.Feed.GITHUB.now(context)
        Updater.news(context, Need.GITHUB)
        back()
    }
    Field(stringResource(R.string.user_name), login, { login = it }, type = KeyboardType.Ascii, hint = stringResource(R.string.need_github_hint), ready = true, done = ::save)
    Wide(stringResource(R.string.save), onClick = ::save)
}

@Composable
private fun HomeCard() = ExpressiveCard {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by rememberSaveable { mutableStateOf(LightSource.address(context)) }
    val token = rememberTextFieldState(LightSource.token(context))
    // How many lamps were found, or why it did not work.
    var found by remember { mutableStateOf<Int?>(null) }
    var problem by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Field(stringResource(R.string.address), address, { address = it }, type = KeyboardType.Uri, hint = "http://homeassistant.local:8123")
    OutlinedSecureTextField(
        token, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.token)) }, shape = FieldShape,
        supportingText = { Text(
                found?.let { pluralStringResource(R.plurals.connected, it, it) }
                    ?: if (problem.isEmpty()) stringResource(R.string.home_hint) else stringResource(R.string.connect_failed, problem),
            ) },
    )
    Wide(stringResource(R.string.save), !busy) {
        busy = true
        LightSource.connect(context, address, token.text.toString())
        scope.launch {
            found = null
            withContext(Dispatchers.IO) {
                try {
                    LightSource.fetch(context)
                    found = LightSource.read(context, emptyList()).orEmpty().size
                } catch (e: IOException) {
                    problem = e.message.orEmpty()
                } catch (e: JSONException) {
                    problem = e.message.orEmpty()
                }
            }
            Updater.news(context, Need.LIGHTS)
            busy = false
        }
    }
}
