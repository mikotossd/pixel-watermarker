package com.pixelwatermarker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pixelwatermarker.app.R
import com.pixelwatermarker.app.model.LogoVariant
import com.pixelwatermarker.app.model.WatermarkStyle

/** Two-way Material 3 segmented control for the watermark layout. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyleSelector(
    selected: WatermarkStyle,
    onSelect: (WatermarkStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        WatermarkStyle.FLOATING to R.string.style_floating,
        WatermarkStyle.FOOTER to R.string.style_footer,
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (style, labelRes) ->
            SegmentedButton(
                selected = selected == style,
                onClick = { onSelect(style) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Pick between the single colour G mark and Google's four colour mark. */
@Composable
fun LogoSelector(
    selected: LogoVariant,
    onSelect: (LogoVariant) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LogoChip(
            labelRes = R.string.logo_solid,
            iconRes = R.drawable.ic_google_g_mono,
            selected = selected == LogoVariant.SOLID,
            onClick = { onSelect(LogoVariant.SOLID) },
        )
        LogoChip(
            labelRes = R.string.logo_color,
            iconRes = R.drawable.ic_google_g_color,
            selected = selected == LogoVariant.COLOR,
            onClick = { onSelect(LogoVariant.COLOR) },
        )
    }
}

@Composable
private fun LogoChip(
    labelRes: Int,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(labelRes)) },
        leadingIcon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (iconRes == R.drawable.ic_google_g_color) Color.Unspecified else LocalContentColor.current,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}
