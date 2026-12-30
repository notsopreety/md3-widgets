package dev.md3.widgets.ui

import android.graphics.Bitmap
import android.graphics.Rect
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.md3.widgets.R
import dev.md3.widgets.engine.Backdrop
import dev.md3.widgets.widget.Updater
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The picture that liquid glass bends. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BackdropCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) { Backdrop.put(context, uri) }
                Updater.refresh(context, moving = false)
            } catch (_: IOException) {
                Toast.makeText(context, R.string.backdrop_failed, Toast.LENGTH_SHORT).show()
            }
            busy = false
        }
    }
    ExpressiveCard {
        Text(stringResource(R.string.backdrop), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (Backdrop.ready) R.string.backdrop_set else if (Backdrop.stale) R.string.backdrop_stale else R.string.backdrop_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shapes = ButtonDefaults.shapes(), enabled = !busy) { Text(stringResource(R.string.choose)) }
            if (Backdrop.ready) TextButton({ Backdrop.drop(context); Updater.refresh(context, moving = false) }, shapes = ButtonDefaults.shapes(), enabled = !busy) { Text(stringResource(R.string.remove)) }
        }
    }
}

/** The middle of the wallpaper in its real size, so that a preview shows what the glass does to it. */
@Composable
fun BackdropBehind(shift: Int) = BoxWithConstraints(Modifier.fillMaxSize()) {
    if (!Backdrop.ready) return@BoxWithConstraints
    val context = LocalContext.current
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val picture by produceState<Bitmap?>(null, width, height, shift, Backdrop.version) {
        value = withContext(Dispatchers.IO) {
            val screen = Backdrop.screen(context)
            val left = (screen.width() - width) / 2
            val top = (screen.height() - height) / 2
            Backdrop.behind(context, Rect(left, top, left + width, top + height), shift, 1)
        }
    }
    picture?.let { Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
}
