package com.pixelwatermarker.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkStyle
import com.pixelwatermarker.app.ui.components.LogoSelector
import com.pixelwatermarker.app.ui.components.StyleSelector
import com.pixelwatermarker.app.ui.components.TextColorRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The only screen that matters: preview on top, a short list of choices below,
 * one primary action at the bottom. Nothing is hidden behind menus.
 *
 * While the keyboard is open the preview folds away and the options take the whole
 * space above the keyboard, so a text field is never buried under it.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onPickAnother: () -> Unit,
    onStyleChange: (WatermarkStyle) -> Unit,
    onLogoChange: (LogoVariant) -> Unit,
    onModelChange: (String) -> Unit,
    onSignatureChange: (String) -> Unit,
    onTextColorChange: (Int) -> Unit,
    onLeftTitleChange: (String) -> Unit,
    onLeftSubtitleChange: (String) -> Unit,
    onRightTitleChange: (String) -> Unit,
    onRightSubtitleChange: (String) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val keyboardOpen = WindowInsets.isImeVisible
    var confirmDiscard by remember { mutableStateOf(false) }
    val attemptClose = { if (state.dirty) confirmDiscard = true else onBack() }
    BackHandler { attemptClose() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.editor_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = attemptClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onPickAnother) {
                        Icon(
                            painter = painterResource(R.drawable.ic_photo_library),
                            contentDescription = stringResource(R.string.action_pick_again),
                        )
                    }
                    IconButton(onClick = onShare, enabled = state.preview != null) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = stringResource(R.string.action_share),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            SaveBar(
                saving = state.saving,
                enabled = state.preview != null,
                onSave = onSave,
            )
        },
    ) { innerPadding ->
        if (confirmDiscard) {
            DiscardDialog(
                onDiscard = {
                    confirmDiscard = false
                    onBack()
                },
                onDismiss = { confirmDiscard = false },
            )
        }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            if (!keyboardOpen) {
                PreviewPane(
                    state = state,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            ControlsPane(
                state = state,
                modifier = if (keyboardOpen) {
                    Modifier.weight(1f)
                } else {
                    Modifier.heightIn(max = 400.dp)
                },
                onStyleChange = onStyleChange,
                onLogoChange = onLogoChange,
                onModelChange = onModelChange,
                onSignatureChange = onSignatureChange,
                onTextColorChange = onTextColorChange,
                onLeftTitleChange = onLeftTitleChange,
                onLeftSubtitleChange = onLeftSubtitleChange,
                onRightTitleChange = onRightTitleChange,
                onRightSubtitleChange = onRightSubtitleChange,
                onReset = onReset,
            )
        }
    }
}

@Composable
private fun DiscardDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_message)) },
        confirmButton = {
            TextButton(onClick = onDiscard) { Text(stringResource(R.string.discard_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.discard_cancel)) }
        },
    )
}

@Composable
private fun PreviewPane(state: EditorUiState, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val preview = state.preview
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
            }
        }
    }
}

@Composable
private fun ControlsPane(
    state: EditorUiState,
    modifier: Modifier = Modifier,
    onStyleChange: (WatermarkStyle) -> Unit,
    onLogoChange: (LogoVariant) -> Unit,
    onModelChange: (String) -> Unit,
    onSignatureChange: (String) -> Unit,
    onTextColorChange: (Int) -> Unit,
    onLeftTitleChange: (String) -> Unit,
    onLeftSubtitleChange: (String) -> Unit,
    onRightTitleChange: (String) -> Unit,
    onRightSubtitleChange: (String) -> Unit,
    onReset: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            StyleSelector(selected = state.spec.style, onSelect = onStyleChange)

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(text = stringResource(R.string.editor_logo))
                Spacer(Modifier.width(12.dp))
                LogoSelector(selected = state.spec.logo, onSelect = onLogoChange)
            }

            Spacer(Modifier.height(12.dp))
            if (state.spec.style == WatermarkStyle.FLOATING) {
                EditorField(
                    value = state.spec.model,
                    onValueChange = onModelChange,
                    label = stringResource(R.string.editor_model),
                )
                Spacer(Modifier.height(10.dp))
                EditorField(
                    value = state.spec.signature,
                    onValueChange = onSignatureChange,
                    label = stringResource(R.string.editor_signature),
                    placeholder = stringResource(R.string.editor_signature_hint),
                )
                Spacer(Modifier.height(10.dp))
                TextColorRow(color = state.spec.textColor, onColorChange = onTextColorChange)
            } else {
                SectionLabel(text = stringResource(R.string.editor_advanced))
                Spacer(Modifier.height(8.dp))
                EditorField(
                    value = state.spec.leftTitle,
                    onValueChange = onLeftTitleChange,
                    label = stringResource(R.string.editor_left_title),
                )
                Spacer(Modifier.height(10.dp))
                EditorField(
                    value = state.spec.leftSubtitle,
                    onValueChange = onLeftSubtitleChange,
                    label = stringResource(R.string.editor_left_subtitle),
                )
                Spacer(Modifier.height(10.dp))
                EditorField(
                    value = state.spec.rightTitle,
                    onValueChange = onRightTitleChange,
                    label = stringResource(R.string.editor_right_title),
                )
                Spacer(Modifier.height(10.dp))
                EditorField(
                    value = state.spec.rightSubtitle,
                    onValueChange = onRightSubtitleChange,
                    label = stringResource(R.string.editor_right_subtitle),
                )
            }

            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onReset) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_reset))
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Text field that pulls itself into view when focused, so the keyboard never hides the
 * field the user is typing into inside the scrollable options pane.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
) {
    val bringIntoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) ({ Text(placeholder) }) else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            imeAction = ImeAction.Done,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoView)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    scope.launch {
                        delay(120)
                        bringIntoView.bringIntoView()
                    }
                }
            },
    )
}

@Composable
private fun SaveBar(saving: Boolean, enabled: Boolean, onSave: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onSave,
                enabled = enabled && !saving,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_save),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}