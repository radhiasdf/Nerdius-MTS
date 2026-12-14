package com.nerdius.game.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val DOOR_LEFT = "GUI/door/left.webp"
private const val DOOR_RIGHT = "GUI/door/right.webp"
private const val LOADER = "character/nerd-loading/strip.webp"
private const val LOADER_FRAMES = 6

/** Decodes the door and loader art early so the first transition doesn't wait on disk. */
@Composable
fun WarmUpBattleDoors() {
    rememberAssetBitmap(DOOR_LEFT)
    rememberAssetBitmap(DOOR_RIGHT)
    rememberAssetBitmap(LOADER)
}

/**
 * The battle entrance: two iron doors slide shut over the screen ([progress] 0 = open, 1 = shut)
 * and the Nerdius loader spins on the seam while the battle loads. Blocks touches while shown.
 */
@Composable
fun BattleDoorTransition(progress: () -> Float) {
    val left = rememberAssetBitmap(DOOR_LEFT)
    val right = rememberAssetBitmap(DOOR_RIGHT)
    val loader = rememberAssetBitmap(LOADER)
    val spin = rememberInfiniteTransition(label = "loader")
    val frame by spin.animateFloat(
        0f, LOADER_FRAMES.toFloat(), infiniteRepeatable(tween(LOADER_FRAMES * 120, easing = LinearEasing)), label = "frame",
    )

    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progress()
            val half = size.width / 2f
            val shift = (1f - p) * half
            // Darken the screen behind the doors as they close.
            drawRect(Color.Black.copy(alpha = 0.45f * p))
            drawDoor(left, x = -shift, width = half, showRightEdge = true)
            drawDoor(right, x = half + shift, width = half, showRightEdge = false)
            // Soft shadow where the doors meet.
            if (p > 0.95f) {
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f), Color.Transparent),
                        startX = half - 10.dp.toPx(), endX = half + 10.dp.toPx(),
                    ),
                    topLeft = Offset(half - 10.dp.toPx(), 0f),
                    size = Size(20.dp.toPx(), size.height),
                )
            }
        }

        if (loader != null) {
            Canvas(
                Modifier
                    .align(Alignment.Center)
                    .size(120.dp)
                    .graphicsLayer {
                        // Fade the loader in once the doors are nearly shut.
                        val p = progress()
                        alpha = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
                    },
            ) {
                val frameSize = loader.height
                val i = frame.toInt().coerceIn(0, LOADER_FRAMES - 1)
                drawImage(
                    loader,
                    srcOffset = IntOffset(i * frameSize, 0),
                    srcSize = IntSize(frameSize, frameSize),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                )
            }
        }
    }
}

/** Draws one door filling the screen height, cropped on the side away from the seam. */
private fun DrawScope.drawDoor(image: ImageBitmap?, x: Float, width: Float, showRightEdge: Boolean) {
    if (image == null) {
        drawRect(Color(0xFF8FA9BF), topLeft = Offset(x, 0f), size = Size(width, size.height))
        return
    }
    val scale = size.height / image.height
    val srcW = (width / scale).roundToInt().coerceAtMost(image.width)
    val srcX = if (showRightEdge) image.width - srcW else 0
    drawImage(
        image,
        srcOffset = IntOffset(srcX, 0),
        srcSize = IntSize(srcW, image.height),
        dstOffset = IntOffset(x.roundToInt(), 0),
        dstSize = IntSize(width.roundToInt() + 1, size.height.roundToInt()),
    )
}
