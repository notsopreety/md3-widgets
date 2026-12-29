@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)

package dev.md3.widgets.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import kotlinx.coroutines.delay

/** Where a card and the page it opens share an element; null outside of the main screen. */
class Shared(val scope: SharedTransitionScope, val visibility: AnimatedVisibilityScope)

val LocalShared = compositionLocalOf<Shared?> { null }

private val Travel = BoundsTransform { _, _ -> spring(dampingRatio = 0.82f, stiffness = 380f, visibilityThreshold = Rect(1f, 1f, 1f, 1f)) }

/** The same card on two screens: it grows from one into the other. [key] names it. */
@Composable
fun Modifier.shared(key: String?, corner: Dp): Modifier {
    val shared = LocalShared.current
    if (shared == null || key == null) return this
    return with(shared.scope) {
        this@shared.sharedBounds(
            rememberSharedContentState(key), shared.visibility, boundsTransform = Travel,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit, Alignment.Center),
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(corner)),
        )
    }
}

/** A card that gives way under the finger: its corners tighten and it shrinks a little, on a spring. */
@Composable
fun PressCard(
    onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainer, corner: Dp = 28.dp, content: @Composable () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val radius by animateDpAsState(if (pressed) corner * 0.55f else corner, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
    val size = animateFloatAsState(if (pressed) 0.97f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "size")
    Surface(
        onClick, modifier.graphicsLayer { scaleX = size.value; scaleY = size.value }, shape = RoundedCornerShape(radius.coerceAtLeast(0.dp)),
        color = color, contentColor = contentColorFor(color), interactionSource = touch, content = content,
    )
}

/** A badge that turns slowly and changes from one Material shape into the next. */
@Composable
fun MorphBadge(shapes: List<RoundedPolygon>, color: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    val morphs = remember(shapes) { shapes.indices.map { Morph(shapes[it].normalized(), shapes[(it + 1) % shapes.size].normalized()) } }
    var step by remember { mutableIntStateOf(0) }
    val share = remember { Animatable(0f) }
    LaunchedEffect(morphs) {
        while (true) {
            delay(1400)
            share.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 120f))
            step = (step + 1) % morphs.size
            share.snapTo(0f)
        }
    }
    val turn = rememberInfiniteTransition(label = "turn").animateFloat(0f, 360f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "turn")
    val path = remember { android.graphics.Path() }
    Box(
        modifier.drawBehind {
            // Read while drawing, so only this layer is painted anew.
            path.rewind()
            val shape = morphs[step].toPath(share.value, path).asComposePath()
            shape.transform(Matrix().apply { scale(size.width, size.height) })
            rotate(turn.value) { drawPath(shape, color) }
        },
        Alignment.Center, content = content,
    )
}

/** A small word on a card, such as "New". */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiaryContainer) =
    Surface(modifier, CircleShape, color, contentColorFor(color)) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
