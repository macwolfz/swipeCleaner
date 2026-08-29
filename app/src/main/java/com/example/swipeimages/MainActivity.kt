package com.example.swipeimages

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val viewModel: PhotoSwipeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App(viewModel)
                }
            }
        }
    }
}

@Composable
fun App(viewModel: PhotoSwipeViewModel) {
    val context = LocalContext.current
    val requiredPermission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.loadPhotos(context.applicationContext)
        }
    }

    var lastSentToTrash by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onTrashHandled(lastSentToTrash)
        }
    }

    fun sendToTrash(uris: List<Uri>) {
        if (uris.isEmpty()) return
        lastSentToTrash = uris
        val pendingIntent = MediaStore.createTrashRequest(context.contentResolver, uris, true)
        trashLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
    }

    if (!hasPermission) {
        PermissionScreen(onRequestPermission = { permissionLauncher.launch(requiredPermission) })
        return
    }

    when (viewModel.screen.value) {
        AppScreen.LOADING -> LoadingScreen()
        AppScreen.NO_PHOTOS -> NoPhotosScreen()
        AppScreen.SWIPING -> SwipeScreen(
            viewModel = viewModel,
            onOpenReview = { viewModel.openReview() }
        )
        AppScreen.DONE -> DoneScreen(
            pendingCount = viewModel.pendingDelete.size,
            onReview = { viewModel.openReview() },
            onStartOver = { viewModel.loadPhotos(context.applicationContext) }
        )
        AppScreen.REVIEW -> ReviewScreen(
            viewModel = viewModel,
            onClose = { viewModel.closeReview() },
            onConfirmDelete = { uris -> sendToTrash(uris) }
        )
    }
}
