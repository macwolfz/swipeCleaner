package com.example.swipeimages

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.permission_title), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.permission_body))
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) { Text(stringResource(R.string.permission_grant)) }
    }
}

@Composable
fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.loading_photos))
    }
}

@Composable
fun NoPhotosScreen(filterActive: Boolean, onShowAll: () -> Unit, onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (filterActive) {
            Text(stringResource(R.string.no_photos_seen_all), fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(onClick = onShowAll) { Text(stringResource(R.string.no_photos_show_all)) }
        } else {
            Text(stringResource(R.string.no_photos_none_here))
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onHome) { Text(stringResource(R.string.back_to_home)) }
    }
}

@Composable
fun DoneScreen(
    pendingCount: Int,
    isDuplicateMode: Boolean,
    onReview: () -> Unit,
    onStartOver: () -> Unit,
    onHome: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val heading = if (isDuplicateMode) {
            stringResource(R.string.done_duplicates_heading)
        } else {
            stringResource(R.string.done_photos_heading)
        }
        Text(heading, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.done_marked_for_deletion, pendingCount))
        Spacer(modifier = Modifier.height(24.dp))
        if (pendingCount > 0) {
            Button(onClick = onReview) { Text(stringResource(R.string.done_review_and_delete, pendingCount)) }
            Spacer(modifier = Modifier.height(12.dp))
        }
        OutlinedButton(onClick = onStartOver) { Text(stringResource(R.string.start_over)) }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onHome) { Text(stringResource(R.string.back_to_home)) }
    }
}

@Composable
fun SwipeScreen(
    viewModel: PhotoSwipeViewModel,
    onOpenReview: () -> Unit,
    onHome: () -> Unit
) {
    val dropBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredCategoryId by remember { mutableStateOf<String?>(null) }
    var showEditCategories by remember { mutableStateOf(false) }
    var showOtherPicker by remember { mutableStateOf(false) }

    if (showEditCategories) {
        CategoryConfigDialog(
            allBuckets = viewModel.allBuckets,
            initiallySelected = viewModel.pinnedCategories,
            onDismiss = { showEditCategories = false },
            onConfirm = { selected ->
                showEditCategories = false
                viewModel.setPinnedCategories(selected)
            }
        )
    }

    if (showOtherPicker) {
        val remaining = viewModel.allBuckets.filterNot { bucket ->
            viewModel.pinnedCategories.any { it.id == bucket.id }
        }
        OtherCategoryPicker(
            buckets = remaining,
            onDismiss = { showOtherPicker = false },
            onSelect = { bucket ->
                showOtherPicker = false
                viewModel.queueCategoryMove(bucket)
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onHome) { Text(stringResource(R.string.home_button)) }
            Text(stringResource(R.string.photos_left, viewModel.remainingCount))
            TextButton(onClick = onOpenReview) {
                Text(stringResource(R.string.trash_count, viewModel.pendingDelete.size))
            }
        }

        Text(
            text = when {
                viewModel.isDuplicateMode.value -> stringResource(R.string.possible_duplicates)
                else -> viewModel.selectedBucket.value?.name ?: stringResource(R.string.all_photos)
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (viewModel.pendingMoves.isNotEmpty()) {
            Text(
                text = stringResource(R.string.queued_to_file, viewModel.pendingMoves.size),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!viewModel.isDuplicateMode.value) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clickable { viewModel.setShowOnlyUnseen(!viewModel.showOnlyUnseen.value) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = viewModel.showOnlyUnseen.value,
                    onCheckedChange = { viewModel.setShowOnlyUnseen(it) }
                )
                Text(stringResource(R.string.only_unseen))
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            val next = viewModel.photos.getOrNull(viewModel.currentIndex.value + 1)
            if (next != null) {
                AsyncImage(
                    model = next,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .alpha(0.5f)
                )
            }

            val current = viewModel.currentPhoto
            if (current != null) {
                SwipeCard(
                    uri = current,
                    dropTargets = dropBounds,
                    onHoverChange = { id -> hoveredCategoryId = id },
                    onSwipedLeft = { viewModel.markCurrentForDeletion() },
                    onSwipedRight = { viewModel.keepCurrent() },
                    onDroppedOnCategory = { categoryId ->
                        hoveredCategoryId = null
                        if (categoryId == OTHER_CATEGORY_ID) {
                            showOtherPicker = true
                        } else {
                            val bucket = viewModel.pinnedCategories.find { it.id == categoryId }
                            if (bucket != null) viewModel.queueCategoryMove(bucket)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (next != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(28.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.next_photo), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        AsyncImage(
                            model = next,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                }

                if (viewModel.isDuplicateMode.value) {
                    val referenceUri = viewModel.duplicateReference[current]
                    if (referenceUri != null) {
                        var showLargePreview by remember(referenceUri) { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(28.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(8.dp)
                                .pointerInput(referenceUri) {
                                    detectTapGestures(
                                        onPress = {
                                            showLargePreview = true
                                            try {
                                                awaitRelease()
                                            } finally {
                                                showLargePreview = false
                                            }
                                        }
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stringResource(R.string.similar_to_hold), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            AsyncImage(
                                model = referenceUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }

                        if (showLargePreview) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = referenceUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OutlinedButton(onClick = { viewModel.markCurrentForDeletion() }) {
                Text(stringResource(R.string.swipe_delete))
            }
            Button(onClick = { viewModel.keepCurrent() }) {
                Text(stringResource(R.string.swipe_keep))
            }
        }

        CategoryDropBar(
            pinned = viewModel.pinnedCategories,
            boundsMap = dropBounds,
            hoveredId = hoveredCategoryId,
            onEditClick = { showEditCategories = true },
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

@Composable
fun ReviewScreen(
    viewModel: PhotoSwipeViewModel,
    onClose: () -> Unit,
    onConfirmDelete: (List<Uri>) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
            Text(stringResource(R.string.marked_for_deletion_count, viewModel.pendingDelete.size))
        }

        if (viewModel.pendingDelete.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.nothing_marked))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp)
            ) {
                items(viewModel.pendingDelete) { uri ->
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .aspectRatio(1f)
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                        )
                        TextButton(
                            onClick = { viewModel.unmarkFromReview(uri) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text("✕", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirmDelete(viewModel.pendingDelete.toList()) },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Text(stringResource(R.string.move_to_trash, viewModel.pendingDelete.size))
            }
        }
    }
}
