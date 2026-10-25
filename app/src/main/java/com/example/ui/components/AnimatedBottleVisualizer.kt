package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AnimatedBottleVisualizer(
    totalMl: Int,
    targetMl: Int,
    completionPercent: Float,
    modifier: Modifier = Modifier
) {
    // Smooth fill level animation
    val animatedProgress by animateFloatAsState(
        targetValue = completionPercent.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "bottleFillAnimation"
    )

    // Continuous wave animation
    val infiniteTransition = rememberInfiniteTransition(label = "bottleAnimations")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    // Gentle rising bubbles animation
    val bubbleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubbleProgress"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val capColor = MaterialTheme.colorScheme.primaryContainer

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width = 175.dp, height = 245.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 165.dp, height = 240.dp)) {
            val canvasW = size.width
            val canvasH = size.height

            // Modern Hydro Flask / Sports Bottle Anatomy
            val handleW = 34.dp.toPx()
            val handleH = 14.dp.toPx()
            val handleTop = 4.dp.toPx()
            val handleLeft = (canvasW - handleW) / 2

            val capW = 50.dp.toPx()
            val capH = 16.dp.toPx()
            val capTop = handleTop + handleH + 2.dp.toPx()
            val capLeft = (canvasW - capW) / 2

            val collarW = 44.dp.toPx()
            val collarH = 8.dp.toPx()
            val collarTop = capTop + capH
            val collarLeft = (canvasW - collarW) / 2

            val shoulderH = 20.dp.toPx()
            val bodyLeft = 14.dp.toPx()
            val bodyRight = canvasW - 14.dp.toPx()
            val bodyTop = collarTop + collarH + shoulderH
            val bodyBottom = canvasH - 12.dp.toPx()
            val bodyW = bodyRight - bodyLeft
            val bodyH = bodyBottom - bodyTop
            val cornerRadius = 18.dp.toPx()

            // 1. Build Sleek Bottle Silhouette Path (Chilly's / Hydro Flask profile)
            val bottlePath = Path().apply {
                // Collar top-left
                moveTo(collarLeft, collarTop)
                lineTo(collarLeft, collarTop + collarH)

                // Smooth rounded left shoulder
                cubicTo(
                    collarLeft - 4.dp.toPx(), collarTop + collarH + shoulderH * 0.5f,
                    bodyLeft, bodyTop - shoulderH * 0.3f,
                    bodyLeft, bodyTop
                )

                // Straight modern cylindrical body on left
                lineTo(bodyLeft, bodyBottom - cornerRadius)

                // Bottom-left rounded corner
                quadraticTo(bodyLeft, bodyBottom, bodyLeft + cornerRadius, bodyBottom)

                // Bottom base
                lineTo(bodyRight - cornerRadius, bodyBottom)

                // Bottom-right rounded corner
                quadraticTo(bodyRight, bodyBottom, bodyRight, bodyBottom - cornerRadius)

                // Straight modern cylindrical body on right
                lineTo(bodyRight, bodyTop)

                // Smooth rounded right shoulder
                cubicTo(
                    bodyRight, bodyTop - shoulderH * 0.3f,
                    collarLeft + collarW + 4.dp.toPx(), collarTop + collarH + shoulderH * 0.5f,
                    collarLeft + collarW, collarTop + collarH
                )

                // Collar top-right
                lineTo(collarLeft + collarW, collarTop)
                close()
            }

            // 2. Translucent Glass Bottle Interior Tint
            drawPath(
                path = bottlePath,
                color = Color.White.copy(alpha = 0.12f)
            )

            // 3. Liquid Wave Fill (strictly clipped inside the sleek bottle silhouette)
            clipPath(bottlePath) {
                if (animatedProgress > 0.005f) {
                    val fillHeight = (bodyH + shoulderH * 0.8f) * animatedProgress
                    val liquidTopY = bodyBottom - fillHeight
                    val waveAmp = 5.dp.toPx() * (1f - (animatedProgress - 0.5f) * (animatedProgress - 0.5f) * 2f).coerceAtLeast(0.35f)

                    // Secondary Background Wave (Cyan glow)
                    val backWave = Path().apply {
                        moveTo(0f, canvasH)
                        lineTo(0f, liquidTopY)
                        val step = 4f
                        var x = 0f
                        while (x <= canvasW) {
                            val y = liquidTopY + waveAmp * sin((x / canvasW) * 2 * PI + wavePhase + 1.2).toFloat()
                            lineTo(x, y)
                            x += step
                        }
                        lineTo(canvasW, canvasH)
                        close()
                    }
                    drawPath(
                        path = backWave,
                        color = Color(0x6600E5FF)
                    )

                    // Primary Foreground Wave
                    val frontWave = Path().apply {
                        moveTo(0f, canvasH)
                        lineTo(0f, liquidTopY)
                        val step = 4f
                        var x = 0f
                        while (x <= canvasW) {
                            val y = liquidTopY + waveAmp * sin((x / canvasW) * 2 * PI + wavePhase).toFloat()
                            lineTo(x, y)
                            x += step
                        }
                        lineTo(canvasW, canvasH)
                        close()
                    }
                    drawPath(
                        path = frontWave,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF00E5FF),
                                secondaryColor,
                                primaryColor
                            ),
                            startY = liquidTopY - waveAmp,
                            endY = bodyBottom
                        )
                    )

                    // Rising Micro-Bubbles inside the liquid
                    val bubbleX1 = bodyLeft + bodyW * 0.35f
                    val bubbleY1 = bodyBottom - ((bodyBottom - liquidTopY) * ((bubbleProgress + 0.1f) % 1f))
                    val bubbleAlpha1 = (1f - ((bubbleProgress + 0.1f) % 1f)).coerceIn(0f, 0.7f)
                    drawCircle(
                        color = Color.White.copy(alpha = bubbleAlpha1),
                        radius = 2.5.dp.toPx(),
                        center = Offset(bubbleX1, bubbleY1)
                    )

                    val bubbleX2 = bodyLeft + bodyW * 0.65f
                    val bubbleY2 = bodyBottom - ((bodyBottom - liquidTopY) * ((bubbleProgress + 0.6f) % 1f))
                    val bubbleAlpha2 = (1f - ((bubbleProgress + 0.6f) % 1f)).coerceIn(0f, 0.6f)
                    drawCircle(
                        color = Color.White.copy(alpha = bubbleAlpha2),
                        radius = 3.5.dp.toPx(),
                        center = Offset(bubbleX2, bubbleY2)
                    )
                }
            }

            // 4. Bottle Measurement Scale (Right Side Ticks)
            listOf(0.25f to "25%", 0.50f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (frac, _) ->
                val tickY = bodyBottom - (bodyH * frac)
                drawLine(
                    color = outlineColor,
                    start = Offset(bodyRight - 10.dp.toPx(), tickY),
                    end = Offset(bodyRight - 2.dp.toPx(), tickY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 5. Sleek Specular Glass Reflection Highlight (Left edge)
            val reflectionPath = Path().apply {
                moveTo(bodyLeft + 6.dp.toPx(), bodyTop + 10.dp.toPx())
                lineTo(bodyLeft + 6.dp.toPx(), bodyBottom - 20.dp.toPx())
            }
            drawPath(
                path = reflectionPath,
                color = Color.White.copy(alpha = 0.40f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 6. Draw Bottle Outer Silhouette Border
            drawPath(
                path = bottlePath,
                color = outlineColor,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // 7. Draw Metallic Collar Ring
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.25f),
                topLeft = Offset(collarLeft, collarTop),
                size = Size(collarW, collarH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(collarLeft, collarTop),
                size = Size(collarW, collarH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx())
            )

            // 8. Draw Modern Sports Cap
            drawRoundRect(
                color = capColor,
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )

            // 9. Carry Handle Loop on Top of Lid
            val handlePath = Path().apply {
                moveTo(handleLeft + 6.dp.toPx(), capTop)
                cubicTo(
                    handleLeft, handleTop,
                    handleLeft + handleW, handleTop,
                    handleLeft + handleW - 6.dp.toPx(), capTop
                )
            }
            drawPath(
                path = handlePath,
                color = primaryColor,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 10. Overlay Text Display (Current volume, target & percentage)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 48.dp)
        ) {
            Text(
                text = "$totalMl",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "of $targetMl mL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${(completionPercent * 100).toInt()}% filled",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 11.sp
                )
            }
        }
    }
}
