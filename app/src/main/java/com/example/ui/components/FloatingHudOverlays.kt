package com.example.ui.components

import android.view.Choreographer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ColorFontInfo
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SaveBarBg

@Composable
fun FpsMonitorEffect(
    enabled: Boolean,
    onFpsUpdate: (Int) -> Unit,
) {
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val choreographer = Choreographer.getInstance()
        var frameCount = 0
        var lastTimeNs = System.nanoTime()
        var active = true
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                frameCount++
                val elapsed = frameTimeNanos - lastTimeNs
                if (elapsed >= 500_000_000L) {
                    val fps = (frameCount * 1_000_000_000.0 / elapsed).toInt().coerceIn(0, 144)
                    onFpsUpdate(fps)
                    frameCount = 0
                    lastTimeNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            active = false
            choreographer.removeFrameCallback(callback)
        }
    }
}

@Composable
fun FpsHudPill(
    fps: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SaveBarBg.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            fps >= 50 -> Color(0xFF34D399)
                            fps >= 30 -> Color(0xFFFBBF24)
                            else -> Color(0xFFF87171)
                        },
                    ),
            )
            Text(
                text = "$fps FPS",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = Color.White,
            )
        }
    }
}

@Composable
fun MacroRecordingPill(
    stepCount: Int,
    onOpenPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenPanel,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xE67F1D1D),
        border = BorderStroke(1.dp, Color(0xFFF87171)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                Icons.Outlined.FiberManualRecord,
                contentDescription = "Macro Recording",
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "REC ($stepCount)",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}

@Composable
fun ElementInspectorCard(
    info: ColorFontInfo,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SaveBarBg.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "<${info.tag}>  ${info.dimensions}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Dismiss inspector",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = "Font: ${info.fontFamily} · ${info.fontSize} · w${info.fontWeight}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = Color.White,
            )
            Text(
                text = "Color: ${info.color}  |  Bg: ${info.background}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = Color(0xFF94A3B8),
            )
        }
    }
}
