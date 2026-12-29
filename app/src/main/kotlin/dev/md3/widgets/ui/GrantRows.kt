@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.md3.widgets.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.md3.widgets.Granter
import dev.md3.widgets.R
import dev.md3.widgets.engine.Sym
import dev.md3.widgets.widget.Grant

/** Every permission and whether it is given. [version] changes whenever that may have. */
@Composable
fun GrantRows(granter: Granter, version: Int) {
    val context = LocalContext.current
    RowGroup {
        Grant.entries.forEach { grant ->
            // On older versions of Android some need no asking.
            if (grant == Grant.NOTIFICATIONS && grant.permission == null) return@forEach
            val given = remember(version) { grant.granted(context) }
            Surface(Modifier.fillMaxWidth(), RoundedCornerShape(6.dp), MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    Modifier.heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
                ) {
                    SymbolBadge(
                        grant.symbol, if (given) MaterialShapes.Cookie9Sided else MaterialShapes.Circle,
                        if (given) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(grant.title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(grant.hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val allowed = stringResource(R.string.allowed)
                    val name = stringResource(grant.title)
                    val allow = stringResource(R.string.allow)
                    AnimatedContent(given, label = "grant") { done ->
                        if (done) SymbolBadge(
                            Sym.check, MaterialShapes.Sunny, MaterialTheme.colorScheme.primary, Modifier.semantics { contentDescription = allowed }, 36.dp,
                        ) else FilledTonalButton(
                            { grant.ask(context, granter) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.semantics { contentDescription = "$allow: $name" },
                        ) { Text(allow) }
                    }
                }
            }
        }
    }
}
