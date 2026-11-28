package com.pixelwatermarker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkStyle
import com.pixelwatermarker.app.ui.components.LogoSelector
import com.pixelwatermarker.app.ui.components.StyleSelector

/**
 * The only screen that matters: preview on top, a short list of choices below,
 * one primary action at the bottom. Nothing is hidden behind menus.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onLeftTitleChange: (String) -> Unit,
    onLeftSubtitleChange: (String) -> Unit,
    onRightTitleChange: (String) -> Unit,
    onRightSubtitleChange: (String) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.editor_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                onShare = onShare,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            PreviewPane(
                state = state,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            ControlsPane(
                state = state,
                onStyleChange = onStyleChange,
                onLogoChange = onLogoChange,
                onModelChange = onModelChange,
                onSignatureChange = onSignatureChange,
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
    onStyleChange: (WatermarkStyle) -> Unit,
    onLogoChange: (LogoVariant) -> Unit,
    onModelChange: (String) -> Unit,
    onSignatureChange: (String) -> Unit,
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
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            SectionLabel(text = stringResource(R.string.editor_style))
            Spacer(Modifier.height(8.dp))
            StyleSelector(selected = state.spec.style, onSelect = onStyleChange)
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (state.spec.style == WatermarkStyle.FLOATING) {
                        R.string.style_floating_desc
                    } else {
                        R.string.style_footer_desc
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(16.dp))
            SectionLabel(text = stringResource(R.string.editor_logo))
            Spacer(Modifier.height(8.dp))
            LogoSelector(selected = state.spec.logo, onSelect = onLogoChange)

            Spacer(Modifier.height(16.dp))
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

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
) {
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
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SaveBar(saving: Boolean, enabled: Boolean, onSave: () -> Unit, onShare: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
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
            FilledTonalIconButton(
                onClick = onShare,
                enabled = enabled && !saving,
                modifier = Modifier.size(54.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.action_share),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
