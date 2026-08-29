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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/**
 * A single draggable photo card. Drag right past the threshold to keep,
 * drag left past the threshold to mark for deletion. Releasing before the
 * threshold snaps the card back to center.
 */
@Composable
fun SwipeCard(
    uri: Uri,
    onSwipedLeft: () -> Unit,
    onSwipedRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetX = remember(uri) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var widthPx by remember { mutableStateOf(1f) }

    Box(
        modifier = modifier
            .onGloballyPositioned { widthPx = it.size.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = offsetX.value
                rotationZ = (offsetX.value / widthPx) * 20f
            }
            .pointerInput(uri) {
                detectDragGestures(
                    onDragEnd = {
                        val threshold = widthPx * 0.33f
                        val value = offsetX.value
                        scope.launch {
                            when {
                                value > threshold -> {
                                    offsetX.animateTo(widthPx * 1.3f, tween(220))
                                    onSwipedRight()
                                }
                                value < -threshold -> {
                                    offsetX.animateTo(-widthPx * 1.3f, tween(220))
                                    onSwipedLeft()
                                }
                                else -> offsetX.animateTo(0f, spring())
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount.x) }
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
            SwipeLabel("KEEP", Color(0xFF2ECC71), fraction, Alignment.TopStart)
        } else if (fraction < -0.05f) {
            SwipeLabel("DELETE", Color(0xFFE74C3C), -fraction, Alignment.TopEnd)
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
