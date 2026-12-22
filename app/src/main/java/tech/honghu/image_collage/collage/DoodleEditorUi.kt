package tech.honghu.image_collage.collage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tech.honghu.image_collage.R

private val DoodleBlue = Color(0xFF3D8BFF)
private val DoodlePanelBg = Color(0xFF111111)

@Composable
fun DoodleToolbar(
    tool: DoodleTool,
    color: Int,
    sizeIndex: Int,
    canUndo: Boolean,
    canRedo: Boolean,
    canClear: Boolean,
    onTool: (DoodleTool) -> Unit,
    onColor: (Int) -> Unit,
    onSize: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(DoodlePanelBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tool == DoodleTool.BRUSH) {
                TextPalette.colors.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(swatch), RoundedCornerShape(4.dp))
                            .border(
                                width = if (color == swatch) 3.dp else 1.dp,
                                color = if (color == swatch) DoodleBlue else Color(0x55FFFFFF),
                                shape = RoundedCornerShape(4.dp),
                            )
                            .clickable { onColor(swatch) },
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DoodleIcon(
                iconRes = R.mipmap.doodle_eraser,
                selected = tool == DoodleTool.ERASER,
                enabled = true,
                contentDescription = stringResource(R.string.mosaic_eraser),
                onClick = { onTool(DoodleTool.ERASER) },
            )
            Spacer(Modifier.size(20.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DoodleIcon(
                    iconRes = R.mipmap.doodle,
                    selected = tool == DoodleTool.BRUSH,
                    enabled = true,
                    contentDescription = stringResource(R.string.more_doodle),
                    onClick = { onTool(DoodleTool.BRUSH) },
                )
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 3.dp)
                        .background(if (tool == DoodleTool.BRUSH) DoodleBlue else Color.Transparent),
                )
            }
            Spacer(Modifier.weight(1f))
            if (tool == DoodleTool.ERASER) {
                DoodleIcon(
                    iconRes = R.mipmap.doodle_clear,
                    selected = false,
                    enabled = canClear,
                    contentDescription = stringResource(R.string.mosaic_clear),
                    onClick = onClear,
                )
                Spacer(Modifier.size(16.dp))
            }
            DoodleIcon(
                iconRes = R.mipmap.doodle_undo,
                selected = false,
                enabled = canUndo,
                contentDescription = stringResource(R.string.mosaic_undo),
                onClick = onUndo,
            )
            Spacer(Modifier.size(16.dp))
            DoodleIcon(
                iconRes = R.mipmap.doodle_redo,
                selected = false,
                enabled = canRedo,
                contentDescription = stringResource(R.string.mosaic_redo),
                onClick = onRedo,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tool == DoodleTool.BRUSH) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(color), RoundedCornerShape(2.dp)),
                )
            }
            Spacer(Modifier.weight(1f))
            DoodleGeometry.visibleSizeIndices(tool).forEach { index ->
                val selected = index == sizeIndex
                val diameter = (8 + DoodleGeometry.factors[index] * 1.4f).dp
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { onSize(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(diameter)) {
                        drawCircle(color = if (selected) Color(color) else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DoodleIcon(
    iconRes: Int,
    selected: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        modifier = Modifier
            .size(32.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
        colorFilter = ColorFilter.tint(if (selected) DoodleBlue else Color.White),
    )
}
