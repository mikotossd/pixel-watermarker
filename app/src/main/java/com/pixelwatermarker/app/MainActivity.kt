package com.pixelwatermarker.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixelwatermarker.app.ui.EditorScreen
import com.pixelwatermarker.app.ui.EditorViewModel
import com.pixelwatermarker.app.ui.HomeScreen
import com.pixelwatermarker.app.ui.theme.PixelWatermarkTheme
import android.widget.Toast

class MainActivity : ComponentActivity() {

    private val incomingPhoto = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingPhoto.value = savedInstanceState?.getString(KEY_INCOMING)?.let(Uri::parse)
        setContent {
            PixelWatermarkTheme {
                val viewModel: EditorViewModel = viewModel()
                LaunchedEffect(incomingPhoto.value) {
                    incomingPhoto.value?.let { uri ->
                        viewModel.openPhoto(uri)
                        incomingPhoto.value = null
                    }
                }
                AppRoot(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingPhoto.value = intent.extractImageUri()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        incomingPhoto.value?.let { outState.putString(KEY_INCOMING, it.toString()) }
    }

    private companion object {
        const val KEY_INCOMING = "incoming_photo"
    }
}

/** Handles ACTION_SEND / ACTION_SEND_MULTIPLE from the gallery and camera apps. */
private fun Intent?.extractImageUri(): Uri? {
    if (this == null) return null
    return when (action) {
        Intent.ACTION_SEND -> {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        Intent.ACTION_SEND_MULTIPLE -> {
            @Suppress("DEPRECATION")
            getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()
        }
        Intent.ACTION_VIEW -> data
        else -> null
    }
}

@Composable
private fun AppRoot(viewModel: EditorViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var shareAfterSave by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.openPhoto(uri)
    }
    val pickPhoto: () -> Unit = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // GPS tags inside photos are redacted until this permission is granted, so ask once
    // per session and re-read the metadata when the user allows it.
    var askedForLocation by remember { mutableStateOf(false) }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) viewModel.refreshMetadata() }
    LaunchedEffect(state.hasPhoto) {
        if (!state.hasPhoto || askedForLocation) return@LaunchedEffect
        askedForLocation = true
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.refreshMetadata()
        } else {
            locationLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
        }
    }

    LaunchedEffect(state.savedUri) {
        val saved = state.savedUri ?: return@LaunchedEffect
        if (shareAfterSave) {
            shareAfterSave = false
            shareImage(context, saved)
        } else {
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.action_saved),
                actionLabel = context.getString(R.string.action_open),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) openImage(context, saved)
        }
        viewModel.consumeSaved()
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        shareAfterSave = false
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    if (!state.hasPhoto) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
            HomeScreen(onPickPhoto = pickPhoto)
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
    } else {
        EditorScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onBack = viewModel::closePhoto,
            onPickAnother = pickPhoto,
            onStyleChange = viewModel::setStyle,
            onLogoChange = viewModel::setLogo,
            onModelChange = viewModel::setModel,
            onSignatureChange = viewModel::setSignature,
            onLeftTitleChange = viewModel::setLeftTitle,
            onLeftSubtitleChange = viewModel::setLeftSubtitle,
            onRightTitleChange = viewModel::setRightTitle,
            onRightSubtitleChange = viewModel::setRightSubtitle,
            onReset = viewModel::resetToPhotoData,
            onSave = viewModel::save,
            onShare = {
                shareAfterSave = true
                viewModel.save()
            },
        )
    }
}

private fun shareImage(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, null))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.error_save, Toast.LENGTH_SHORT).show()
    }
}

private fun openImage(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "image/jpeg")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.error_save, Toast.LENGTH_SHORT).show()
    }
}
