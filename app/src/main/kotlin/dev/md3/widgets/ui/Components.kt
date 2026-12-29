@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import dev.md3.widgets.R

/*
 * The app's building blocks. Surfaces are told apart by fill and radius, never by lines:
 * the page is `surface`, cards `surfaceContainer`, and content is always the `on*` colour
 * of what it sits on.
 */

val CardShape = RoundedCornerShape(32.dp)

/** An edge-to-edge list, kept to a readable width on tablets and unfolded phones. */
@Composable
fun Screen(content: LazyListScope.() -> Unit) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                contentPadding = PaddingValues(
                    start = insets.calculateStartPadding(direction) + 16.dp,
                    end = insets.calculateEndPadding(direction) + 16.dp,
                    top = insets.calculateTopPadding() + 16.dp,
                    bottom = insets.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            StatusShade()
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = CardShape, color = color, contentColor = contentColorFor(color)) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

/** The large round button of a screen's header. */
@Composable
fun HeaderButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.size(56.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(painterResource(icon), description, Modifier.size(26.dp))
    }
}

/** A Material shape filled with [color], with an optional icon in its middle. */
@Composable
fun ShapeBadge(
    shape: RoundedPolygon,
    color: Color,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    iconSize: Dp = 28.dp,
) {
    Box(modifier.clip(shape.toShape()).background(color), contentAlignment = Alignment.Center) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(iconSize), tint = contentColorFor(color))
    }
}

/** Rows that belong together: large outer corners, a small gap between rows. */
@Composable
fun RowGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(CardShape),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        content = content,
    )
}

@Composable
fun GroupRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    shape: RoundedPolygon,
    onClick: (() -> Unit)? = null,
) = GroupRow(title, subtitle, onClick) {
    ShapeBadge(shape, MaterialTheme.colorScheme.secondaryContainer, Modifier.size(48.dp), icon, 24.dp)
}

/** The same with a symbol of the widgets' icon font. */
@Composable
fun GroupRow(symbol: Char, title: String, subtitle: String, shape: RoundedPolygon, onClick: (() -> Unit)? = null) =
    GroupRow(title, subtitle, onClick) {
        SymbolBadge(symbol, shape, MaterialTheme.colorScheme.secondaryContainer)
    }

@Composable
fun SymbolBadge(symbol: Char, shape: RoundedPolygon, color: Color, modifier: Modifier = Modifier, size: Dp = 48.dp) =
    Box(modifier.size(size).clip(shape.toShape()).background(color), Alignment.Center) {
        Text(symbol.toString(), color = contentColorFor(color), fontSize = (size.value / 2).sp, fontFamily = symbolFont())
    }

/** A title, what it means, and a switch; the whole line is the target. */
@Composable
fun SwitchLine(title: String, hint: String, on: Boolean, put: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = put).heightIn(min = 48.dp),
    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(on, null)
}

@Composable
fun symbolFont(filled: Boolean = false): FontFamily {
    val assets = LocalContext.current.assets
    return symbols.getOrPut(filled) {
        FontFamily(Font("fonts/material_symbols.ttf", assets, variationSettings = FontVariation.Settings(FontVariation.Setting("FILL", if (filled) 1f else 0f))))
    }
}

private val symbols = HashMap<Boolean, FontFamily>()

/** The top of a page: the way back, and its name. */
@Composable
fun PageTitle(text: String, onBack: () -> Unit) = Column {
    HeaderButton(R.drawable.rounded_arrow_back, stringResource(R.string.back), onBack)
    Text(text, Modifier.padding(start = 8.dp, top = 24.dp).semantics { heading() }, style = MaterialTheme.typography.displaySmall)
}

@Composable
private fun GroupRow(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    badge: @Composable () -> Unit,
) {
    val content = @Composable {
        Row(
            Modifier.heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            badge()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onClick != null) Icon(painterResource(R.drawable.rounded_arrow_forward), null)
        }
    }
    val corner = RoundedCornerShape(6.dp)
    val color = MaterialTheme.colorScheme.surfaceContainer
    if (onClick != null) {
        Surface(onClick, Modifier.fillMaxWidth(), shape = corner, color = color, content = content)
    } else {
        Surface(Modifier.fillMaxWidth(), shape = corner, color = color, content = content)
    }
}
