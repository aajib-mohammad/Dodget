package com.daysdots.app.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.toHexRgb
import com.daysdots.app.ui.theme.LocalGlassPalette

private val RAINBOW_STOPS = listOf(
    Color(0xFFFF4B4B),
    Color(0xFFFFC145),
    Color(0xFF4CE07F),
    Color(0xFF4CC9F0),
    Color(0xFF5B7FFF),
    Color(0xFFC084FC),
    Color(0xFFFF4BA8),
    Color(0xFFFF4B4B)
)

@Composable
fun CustomColorPicker(
    initialColorArgb: Int,
    label: String,
    onColorCommitted: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColorArgb or (0xFF shl 24), it) }
    }

    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColorArgb) { mutableFloatStateOf(initialHsv[2]) }

    val currentArgb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    val currentColor = Color(currentArgb)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceContainer)
            .border(1.dp, palette.outline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(currentColor)
                        .border(1.dp, palette.outline, CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
            }
            Text(
                text = currentArgb.toHexRgb(),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text("Hue", fontSize = 11.sp, color = palette.textMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(RAINBOW_STOPS))
            )
            SimpleSlider(
                value = hue,
                onValueChange = { hue = it },
                onValueChangeFinished = {
                    onColorCommitted(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                },
                valueRange = 0f..360f,
                activeColor = Color.Transparent,
                inactiveColor = Color.Transparent,
                thumbColor = currentColor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Saturation", fontSize = 11.sp, color = palette.textMuted)
                SimpleSlider(
                    value = sat,
                    onValueChange = { sat = it },
                    onValueChangeFinished = {
                        onColorCommitted(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    valueRange = 0f..1f,
                    activeColor = currentColor,
                    inactiveColor = palette.outline,
                    thumbColor = currentColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Brightness", fontSize = 11.sp, color = palette.textMuted)
                SimpleSlider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = {
                        onColorCommitted(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    valueRange = 0.05f..1f,
                    activeColor = currentColor,
                    inactiveColor = palette.outline,
                    thumbColor = currentColor
                )
            }
        }
    }
}
