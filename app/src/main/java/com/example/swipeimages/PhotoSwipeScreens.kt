package com.example.swipeimages

import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Swipe Photos needs access to your photos", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text("This is only used to show your photos in the app. Nothing is uploaded anywhere.")
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRequestPermission) { Text("Grant access") }
    }
}

@Composable
fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading photos...")
    }
}

@Composable
fun NoPhotosScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No photos found on this device.")
    }
}

@Composable
fun DoneScreen(pendingCount: Int, onReview: () -> Unit, onStartOver: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("You've gone through all your photos!", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("$pendingCount marked for deletion.")
        Spacer(modifier = Modifier.height(24.dp))
        if (pendingCount > 0) {
            Button(onClick = onReview) { Text("Review & delete ($pendingCount)") }
            Spacer(modifier = Modifier.height(12.dp))
        }
        OutlinedButton(onClick = onStartOver) { Text("Start over") }
    }
}

@Composable
fun SwipeScreen(viewModel: PhotoSwipeViewModel, onOpenReview: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${viewModel.remainingCount} left")
            TextButton(onClick = onOpenReview) {
                Text("Trash (${viewModel.pendingDelete.size})")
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
                    onSwipedLeft = { viewModel.markCurrentForDeletion() },
                    onSwipedRight = { viewModel.keepCurrent() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OutlinedButton(onClick = { viewModel.markCurrentForDeletion() }) {
                Text("✕ Delete")
            }
            Button(onClick = { viewModel.keepCurrent() }) {
                Text("✓ Keep")
            }
        }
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
            TextButton(onClick = onClose) { Text("Close") }
            Text("${viewModel.pendingDelete.size} marked for deletion")
        }

        if (viewModel.pendingDelete.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Nothing marked for deletion.")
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
                Text("Move ${viewModel.pendingDelete.size} photos to Trash")
            }
        }
    }
}
