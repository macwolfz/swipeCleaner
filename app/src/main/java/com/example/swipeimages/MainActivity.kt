package com.example.swipeimages

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: PhotoSwipeViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val languageCode = PhotoPrefs.getLanguage(newBase)
        val context = if (languageCode != null) applyLocale(newBase, languageCode) else newBase
        super.attachBaseContext(context)
    }

    private fun applyLocale(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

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
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var showLanguageDialog by remember { mutableStateOf(false) }
    if (showLanguageDialog) {
        LanguageDialog(
            onDismiss = { showLanguageDialog = false },
            onSelect = { code ->
                showLanguageDialog = false
                PhotoPrefs.setLanguage(context, code)
                activity?.recreate()
            }
        )
    }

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
            viewModel.loadHomeData()
        }
    }

    // --- Trash flow (swipe left, confirmed in the Review screen) ---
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

    // --- Move-into-category flow (queued while swiping, flushed as one batch so there's
    // only a single "allow modify" prompt instead of one per photo) ---
    var lastMoveBatch by remember { mutableStateOf<List<PendingMove>>(emptyList()) }
    val writeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val batch = lastMoveBatch
        lastMoveBatch = emptyList()
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch(Dispatchers.IO) {
                batch.forEach { move ->
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.RELATIVE_PATH, move.bucket.relativePath)
                    }
                    runCatching { context.contentResolver.update(move.uri, values, null, null) }
                }
            }
            viewModel.clearPendingMoves(batch)
        }
    }

    fun flushPendingMoves() {
        val batch = viewModel.pendingMoves.toList()
        if (batch.isEmpty()) return
        lastMoveBatch = batch
        val pendingIntent = MediaStore.createWriteRequest(context.contentResolver, batch.map { it.uri })
        writeLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
    }

    LaunchedEffect(viewModel.screen.value) {
        val onFlushableScreen = viewModel.screen.value == AppScreen.DONE || viewModel.screen.value == AppScreen.HOME
        if (onFlushableScreen && viewModel.pendingMoves.isNotEmpty()) {
            flushPendingMoves()
        }
    }

    if (!hasPermission) {
        PermissionScreen(onRequestPermission = { permissionLauncher.launch(requiredPermission) })
        return
    }

    when (viewModel.screen.value) {
        AppScreen.HOME -> HomeScreen(
            onAllPhotos = { viewModel.selectAllPhotos() },
            onChooseFolder = { viewModel.openFolderPicker() },
            onFindDuplicates = { viewModel.startDuplicateScan() },
            onOpenLanguage = { showLanguageDialog = true }
        )
        AppScreen.FOLDER_PICKER -> FolderPickerScreen(
            buckets = viewModel.allBuckets,
            onSelect = { bucket -> viewModel.selectFolder(bucket) },
            onBack = { viewModel.goHome() }
        )
        AppScreen.LOADING -> LoadingScreen()
        AppScreen.NO_PHOTOS -> NoPhotosScreen(
            filterActive = viewModel.showOnlyUnseen.value,
            onShowAll = { viewModel.setShowOnlyUnseen(false) },
            onHome = { viewModel.goHome() }
        )
        AppScreen.SWIPING -> SwipeScreen(
            viewModel = viewModel,
            onOpenReview = { viewModel.openReview() },
            onHome = { viewModel.goHome() }
        )
        AppScreen.DONE -> DoneScreen(
            pendingCount = viewModel.pendingDelete.size,
            isDuplicateMode = viewModel.isDuplicateMode.value,
            onReview = { viewModel.openReview() },
            onStartOver = {
                if (viewModel.isDuplicateMode.value) viewModel.startDuplicateScan() else viewModel.loadPhotos()
            },
            onHome = { viewModel.goHome() }
        )
        AppScreen.REVIEW -> ReviewScreen(
            viewModel = viewModel,
            onClose = { viewModel.closeReview() },
            onConfirmDelete = { uris -> sendToTrash(uris) }
        )
        AppScreen.SCANNING_DUPLICATES -> DuplicateScanningScreen(
            current = viewModel.scanProgress.value.first,
            total = viewModel.scanProgress.value.second
        )
        AppScreen.NO_DUPLICATES -> NoDuplicatesScreen(
            onHome = { viewModel.goHome() }
        )
        AppScreen.DUPLICATES_SUMMARY -> DuplicatesSummaryScreen(
            groupCount = viewModel.duplicateGroupCount.value,
            extraCount = viewModel.photos.size,
            onStartReview = { viewModel.beginDuplicateReview() },
            onHome = { viewModel.goHome() }
        )
    }
}
