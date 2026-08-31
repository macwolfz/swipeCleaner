package com.example.swipeimages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Sentinel key used in the bounds map for the "Other" chip. */
const val OTHER_CATEGORY_ID = "__other__"

@Composable
fun CategoryDropBar(
    pinned: List<PhotoBucket>,
    boundsMap: MutableMap<String, Rect>,
    hoveredId: String?,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (pinned.isEmpty()) {
            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Text(stringResource(R.string.choose_quick_categories))
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEditClick) { Text(stringResource(R.string.edit)) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pinned.forEach { bucket ->
                CategoryChip(
                    label = bucket.name,
                    highlighted = hoveredId == bucket.id,
                    modifier = Modifier.weight(1f),
                    onPositioned = { rect -> boundsMap[bucket.id] = rect }
                )
            }
            CategoryChip(
                label = stringResource(R.string.other),
                highlighted = hoveredId == OTHER_CATEGORY_ID,
                modifier = Modifier.weight(1f),
                onPositioned = { rect -> boundsMap[OTHER_CATEGORY_ID] = rect }
            )
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onPositioned: (Rect) -> Unit
) {
    val scale by animateFloatAsState(if (highlighted) 1.08f else 1f, label = "chipScale")
    Box(
        modifier = modifier
            .height(92.dp)
            .onGloballyPositioned { coordinates -> onPositioned(coordinates.boundsInRoot()) }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp),
            color = if (highlighted) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
