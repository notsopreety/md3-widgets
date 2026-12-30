@file:OptIn(ExperimentalMaterial3Api::class)

package dev.md3.widgets.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.md3.widgets.R
import dev.md3.widgets.apps.Apps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** All installed apps in a sheet, under [none] for not choosing any. Icons are read as they scroll into view. */
@Composable
fun AppPicker(close: () -> Unit, none: String? = null, choose: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val apps by produceState(emptyList<Pair<String, String>>()) { value = withContext(Dispatchers.IO) { Apps.list(context) } }
    var search by remember { mutableStateOf("") }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(stringResource(R.string.choose_app), Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            label = { Text(stringResource(R.string.search_apps)) }, singleLine = true, shape = RoundedCornerShape(16.dp),
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (none != null && search.isBlank()) item(key = "") {
                Text(none, Modifier.fillMaxWidth().clickable { choose(""); close() }.padding(horizontal = 24.dp, vertical = 20.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(apps.filter { it.second.contains(search.trim(), ignoreCase = true) }, key = { it.first }) { (id, name) ->
                Row(
                    Modifier.fillMaxWidth().clickable { choose(id); close() }.padding(horizontal = 24.dp, vertical = 8.dp).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val icon by produceState<Bitmap?>(null, id) { value = withContext(Dispatchers.IO) { Apps.load(context, id)?.picture } }
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))) {
                        icon?.let { Image(it.asImageBitmap(), null, Modifier.size(44.dp)) }
                    }
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
