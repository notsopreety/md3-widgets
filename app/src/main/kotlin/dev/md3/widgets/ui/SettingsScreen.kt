@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.md3.widgets.BuildConfig
import dev.md3.widgets.R
import dev.md3.widgets.ThemeMode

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
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                ToggleButton(
                    checked = selected == mode,
                    onCheckedChange = {
                        selected = mode
                        ThemeMode.save(context, mode)
                    },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                ) {
                    Text(stringResource(mode.label), maxLines = 1)
                }
            }
        }
    }
}
