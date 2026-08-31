package com.example.swipeimages

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/**
 * A single draggable photo card.
 * - Drag right past the threshold: keep.
 * - Drag left past the threshold: mark for deletion.
 * - Drag down onto one of [dropTargets]' bounds and release: file into that category
 *   (or open the picker if the target key is [OTHER_CATEGORY_ID]).
 * - Anything else: snaps back to center.
 */
@Composable
fun SwipeCard(
    uri: Uri,
    dropTargets: Map<String, Rect>,
    onHoverChange: (String?) -> Unit,
    onSwipedLeft: () -> Unit,
    onSwipedRight: () -> Unit,
    onDroppedOnCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetX = remember(uri) { Animatable(0f) }
    val offsetY = remember(uri) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var widthPx by remember { mutableStateOf(1f) }
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                widthPx = it.size.width.toFloat().coerceAtLeast(1f)
                originInRoot = it.positionInRoot()
                sizePx = it.size
            }
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                rotationZ = (offsetX.value / widthPx) * 20f
            }
            .pointerInput(uri) {
                // Anchored once at drag start (when the card hasn't moved yet, so this is
                // unambiguous), then tracked via the same deltas that drive the visible motion.
                var fingerInRoot = Offset.Zero
                fun hoveredTarget(): Map.Entry<String, Rect>? {
                    return dropTargets.entries.firstOrNull { it.value.contains(fingerInRoot) }
                }
                detectDragGestures(
                    onDragStart = { startPosition ->
                        fingerInRoot = originInRoot + startPosition
                    },
                    onDragEnd = {
                        val hit = hoveredTarget()

                        when {
                            hit != null && hit.key == OTHER_CATEGORY_ID -> {
                                scope.launch { offsetX.animateTo(0f, spring()) }
                                scope.launch { offsetY.animateTo(0f, spring()) }
                                onDroppedOnCategory(OTHER_CATEGORY_ID)
                            }
                            hit != null -> {
                                val categoryId = hit.key
                                scope.launch {
                                    offsetY.animateTo(sizePx.height.toFloat() * 1.3f, tween(220))
                                    onDroppedOnCategory(categoryId)
                                }
                            }
                            else -> {
                                val threshold = widthPx * 0.33f
                                val value = offsetX.value
                                when {
                                    value > threshold -> {
                                        scope.launch {
                                            offsetX.animateTo(widthPx * 1.3f, tween(220))
                                            onSwipedRight()
                                        }
                                    }
                                    value < -threshold -> {
                                        scope.launch {
                                            offsetX.animateTo(-widthPx * 1.3f, tween(220))
                                            onSwipedLeft()
                                        }
                                    }
                                    else -> scope.launch { offsetX.animateTo(0f, spring()) }
                                }
                                scope.launch { offsetY.animateTo(0f, spring()) }
                            }
                        }
                        onHoverChange(null)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        fingerInRoot += dragAmount
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount.x) }
                        scope.launch { offsetY.snapTo(offsetY.value + dragAmount.y) }
                        onHoverChange(hoveredTarget()?.key)
                    }
                )
            }
            .padding(8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.DarkGray)
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        val threshold = (widthPx * 0.33f).coerceAtLeast(1f)
        val fraction = (offsetX.value / threshold).coerceIn(-1f, 1f)
        if (fraction > 0.05f) {
            SwipeLabel(stringResource(R.string.label_keep), Color(0xFF2ECC71), fraction, Alignment.TopStart)
        } else if (fraction < -0.05f) {
            SwipeLabel(stringResource(R.string.label_delete), Color(0xFFE74C3C), -fraction, Alignment.TopEnd)
        }
    }
}

@Composable
private fun BoxScope.SwipeLabel(text: String, color: Color, alpha: Float, alignment: Alignment) {
    Box(
        modifier = Modifier
            .align(alignment)
            .padding(20.dp)
            .graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) }
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(text = text, color = Color.White, fontSize = 18.sp)
    }
}
