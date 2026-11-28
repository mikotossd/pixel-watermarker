package com.pixelwatermarker.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixelwatermarker.app.ui.EditorScreen
import com.pixelwatermarker.app.ui.EditorViewModel
import com.pixelwatermarker.app.ui.HomeScreen
import com.pixelwatermarker.app.ui.PickImageWithLocation
import com.pixelwatermarker.app.ui.SnackAction
import com.pixelwatermarker.app.ui.theme.PixelWatermarkTheme

class MainActivity : ComponentActivity() {

    private val incomingPhoto = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A share into a cold start arrives on the activity intent, not onNewIntent.
        incomingPhoto.value = intent.extractImageUri()
            ?: savedInstanceState?.getString(KEY_INCOMING)?.let(Uri::parse)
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

/** Reads the shared picture from ACTION_SEND / ACTION_SEND_MULTIPLE / ACTION_VIEW. */
private fun Intent?.extractImageUri(): Uri? {
    if (this == null) return null
    val clipUri = clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    return when (action) {
        Intent.ACTION_SEND -> {
            @Suppress("DEPRECATION")
            when (val stream = getParcelableExtra<android.os.Parcelable>(Intent.EXTRA_STREAM)) {
                is Uri -> stream
                is ArrayList<*> -> stream.firstNotNullOfOrNull { it as? Uri }
                else -> clipUri
            }
        }
        Intent.ACTION_SEND_MULTIPLE -> {
            @Suppress("DEPRECATION")
            val list = getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            list?.firstOrNull() ?: clipUri
        }
        Intent.ACTION_VIEW -> data ?: clipUri
        else -> null
    }
}

@Composable
private fun AppRoot(viewModel: EditorViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var shareAfterSave by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    val picker = rememberLauncherForActivityResult(PickImageWithLocation()) { uri ->
        if (uri != null) viewModel.openPhoto(uri)
    }
    val pickPhoto: () -> Unit = { picker.launch(Unit) }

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

    LaunchedEffect(state.snack) {
        val snack = state.snack ?: return@LaunchedEffect
        val actionLabel = when (snack.action) {
            SnackAction.OPEN -> context.getString(R.string.action_open)
            SnackAction.SAVE_ANYWAY -> context.getString(R.string.action_save_anyway)
            SnackAction.UNDO_RESET -> context.getString(R.string.action_undo)
            null -> null
        }
        val result = snackbarHostState.showSnackbar(
            message = snack.text,
            actionLabel = actionLabel,
            withDismissAction = snack.action == null,
            duration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            when (snack.action) {
                SnackAction.OPEN -> state.savedUri?.let { openImage(context, it) }
                SnackAction.SAVE_ANYWAY -> viewModel.save(force = true)
                SnackAction.UNDO_RESET -> viewModel.undoReset()
                null -> Unit
            }
        }
        viewModel.consumeSnack()
    }

    LaunchedEffect(state.savedUri) {
        val saved = state.savedUri ?: return@LaunchedEffect
        if (shareAfterSave) {
            shareAfterSave = false
            shareImage(context, saved)
        }
    }

    if (!state.hasPhoto) {
        Box(Modifier.fillMaxSize()) {
            HomeScreen(
                onPickPhoto = pickPhoto,
                onAbout = { showAbout = true },
            )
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
            onTextColorChange = viewModel::setTextColor,
            onLeftTitleChange = viewModel::setLeftTitle,
            onLeftSubtitleChange = viewModel::setLeftSubtitle,
            onRightTitleChange = viewModel::setRightTitle,
            onRightSubtitleChange = viewModel::setRightSubtitle,
            onReset = viewModel::resetToPhotoData,
            onSave = { viewModel.save() },
            onShare = {
                shareAfterSave = true
                viewModel.save(force = true)
            },
        )
    }

    if (showAbout) {
        AboutDialog(version = versionName, onDismiss = { showAbout = false })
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

@Composable
private fun AboutDialog(version: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.about_version, version),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.about_settings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}
