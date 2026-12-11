package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

// Instant upward launch at t=0 (zero startup lag) with silky deceleration into the strike apex
private val InstantSilkyHammerRiseEasing = CubicBezierEasing(0.10f, 0.88f, 0.26f, 1.0f)
// Smooth, natural return from apex back to the rest position
private val SilkyHammerReturnEasing = CubicBezierEasing(0.26f, 0.08f, 0.24f, 1.0f)

/**
 * Ultra-Lite, Zero-Recomposition Rounded Matte-Grey Carriage Slider (-1 Compact Scale)
 * with Hardware-Accelerated Soft Floating Shadow, Machined End Hardware Details, and Line-Calibrated Rising 'T' Hammer:
 * - Reads slider X and lamp progress via lambdas strictly inside the Draw phase (zero recompositions).
 * - Uses 100% GPU-accelerated layered shadows (zero software BlurMaskFilter frame drops).
 * - Instant-response, butter-smooth T-hammer strike animation with zero startup lag.
 */
@Composable
fun CarriageSliderWithLamp(
    sliderXProvider: () -> Float,
    lampProgressProvider: () -> Float,
    isSliderHeld: Boolean,
    restHammerHeightPx: Float,
    strikePeakHeightPx: Float,
    canvasTopHeadroomPx: Float,
    keyStrikeSeq: Int,
    isWordStrike: Boolean = true,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val totalHeightDp = with(density) { (canvasTopHeadroomPx + 68.dp.toPx()).toDp() }

    val hammerStrikeProgress = remember { Animatable(0f) }
    LaunchedEffect(keyStrikeSeq) {
        if (keyStrikeSeq > 0) {
            if (isWordStrike) {
                // If rapid typing catches the hammer high in its return stroke, re-launch immediately from a low ready point
                if (hammerStrikeProgress.value > 0.22f) {
                    hammerStrikeProgress.snapTo(0.18f)
                }
                hammerStrikeProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(
                        durationMillis = 54,
                        easing = InstantSilkyHammerRiseEasing
                    )
                )
                hammerStrikeProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 108,
                        easing = SilkyHammerReturnEasing
                    )
                )
            } else if (hammerStrikeProgress.value > 0f) {
                // When Spacebar is pressed (isWordStrike == false), do not strike; smoothly finish returning to rest
                hammerStrikeProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 85,
                        easing = SilkyHammerReturnEasing
                    )
                )
            }
        }
    }

    val holdVisualState = animateFloatAsState(
        targetValue = if (isSliderHeld) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
        label = "slider_hold_visual"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .graphicsLayer { }
            .testTag("carriage_slider_assembly")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeightDp)
                .drawWithCache {
                    val pillWidth = 88.dp.toPx()
                    val pillHeight = 32.dp.toPx()
                    val pillRadius = pillHeight / 2f

                    val railLeft = 4.dp.toPx()
                    val railRight = size.width - 4.dp.toPx()
                    val paperSideMarginPx = 14.dp.toPx()
                    val minCenterX = paperSideMarginPx + pillWidth / 2f + 2.dp.toPx()
                    val maxCenterX = (size.width - paperSideMarginPx - pillWidth / 2f - 2.dp.toPx())
                        .coerceAtLeast(minCenterX + 1f)

                    val railCenterY = canvasTopHeadroomPx + pillHeight / 2f
                    val rodHeight = 10.5.dp.toPx()
                    val rodTopY = railCenterY - rodHeight / 2f
                    val rodBottomY = rodTopY + rodHeight
                    val rodShadowHeight = 13.dp.toPx()
                    val paperShadowLeft = paperSideMarginPx
                    val paperShadowWidth = (size.width - paperSideMarginPx * 2f).coerceAtLeast(1f)

                    val grooveOffset = 18.5.dp.toPx()
                    val mountW = 12.5.dp.toPx()
                    val mountH = 23.dp.toPx()
                    val mountTopY = railCenterY - mountH / 2f
                    val bumperW = 3.2.dp.toPx()
                    val bumperH = 15.dp.toPx()
                    val bumperTopY = railCenterY - bumperH / 2f
                    val screwRadius = 1.7.dp.toPx()

                    // Pre-cached static gradients (zero per-frame Brush allocations during rapid sweeps!)
                    val rodGradient = Brush.verticalGradient(
                        0.00f to Color(0xFF0A0D11),
                        0.20f to Color(0xFF1A222D),
                        0.44f to Color(0xFF5D6D82),
                        0.54f to Color(0xFF424F61),
                        0.78f to Color(0xFF131820),
                        1.00f to Color(0xFF06080B),
                        startY = rodTopY,
                        endY = rodBottomY
                    )
                    val bumperGradient = Brush.verticalGradient(
                        0.00f to Color(0xFF2B2F36),
                        0.45f to Color(0xFF474E59),
                        1.00f to Color(0xFF101216),
                        startY = bumperTopY,
                        endY = bumperTopY + bumperH
                    )
                    val mountGradient = Brush.verticalGradient(
                        0.00f to Color(0xFF2C313A),
                        0.28f to Color(0xFF1B1F26),
                        0.76f to Color(0xFF12151A),
                        1.00f to Color(0xFF090B0E),
                        startY = mountTopY,
                        endY = mountTopY + mountH
                    )
                    val rodShadowDaylightBrush = Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.22f),
                        0.35f to Color.Black.copy(alpha = 0.16f),
                        0.72f to Color.Black.copy(alpha = 0.05f),
                        1.00f to Color.Transparent,
                        startY = rodBottomY,
                        endY = rodBottomY + rodShadowHeight
                    )
                    val rodShadowLampBrush = Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.255f),
                        0.35f to Color.Black.copy(alpha = 0.185f),
                        0.72f to Color.Black.copy(alpha = 0.058f),
                        1.00f to Color.Transparent,
                        startY = rodBottomY,
                        endY = rodBottomY + rodShadowHeight
                    )

                    onDrawBehind {
                        val lampIntensity = lampProgressProvider().coerceIn(0f, 1f)
                        val holdAmount = holdVisualState.value.coerceIn(0f, 1f)
                        val lampBreath = 1f
                        val strikeProgress = hammerStrikeProgress.value.coerceIn(0f, 1f)

                        val resolvedX = sliderXProvider().coerceIn(minCenterX, maxCenterX)
                        val pillLeftX = resolvedX - pillWidth / 2f
                        val pillRightX = resolvedX + pillWidth / 2f

                        // Keep the capsule Y rock-solid during typing so the T-hammer glides cleanly without capsule shake
                        val pillTopY = canvasTopHeadroomPx + (holdAmount * 1.0.dp.toPx())

                        // =========================================================================
                        // 1. GPU-ACCELERATED LAYERED FLOATING DROP SHADOW UNDER THE ROD AND SLIDER
                        // =========================================================================
                        val shadowStrength = 1f + 0.16f * lampIntensity

                        // 1a. Unified single smooth vertical shadow gradient under the cylindrical rod
                        drawRect(
                            brush = if (lampIntensity > 0.5f) rodShadowLampBrush else rodShadowDaylightBrush,
                            topLeft = Offset(paperShadowLeft, rodBottomY),
                            size = Size(paperShadowWidth, rodShadowHeight)
                        )

                        // 1b. Hardware-accelerated layered soft drop shadow directly beneath the slider capsule
                        val capsuleShadowDropY = (5.0f - 1.1f * holdAmount).dp.toPx()
                        val baseShadowAlpha = ((0.24f - 0.03f * holdAmount) * shadowStrength).coerceIn(0f, 0.48f)
                        drawRoundRect(
                            color = Color.Black.copy(alpha = baseShadowAlpha * 0.32f),
                            topLeft = Offset(pillLeftX - 3.dp.toPx(), pillTopY + capsuleShadowDropY - 1.5.dp.toPx()),
                            size = Size(pillWidth + 6.dp.toPx(), pillHeight + 4.dp.toPx()),
                            cornerRadius = CornerRadius(pillRadius + 3.dp.toPx(), pillRadius + 3.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = baseShadowAlpha * 0.54f),
                            topLeft = Offset(pillLeftX - 0.5.dp.toPx(), pillTopY + capsuleShadowDropY),
                            size = Size(pillWidth + 1.dp.toPx(), pillHeight + 1.dp.toPx()),
                            cornerRadius = CornerRadius(pillRadius + 1.dp.toPx(), pillRadius + 1.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = baseShadowAlpha * 0.72f),
                            topLeft = Offset(pillLeftX + 2.dp.toPx(), pillTopY + capsuleShadowDropY + 1.dp.toPx()),
                            size = Size(pillWidth - 4.dp.toPx(), pillHeight - 2.dp.toPx()),
                            cornerRadius = CornerRadius(pillRadius, pillRadius)
                        )

                        // =========================================================================
                        // 2. HORIZONTAL DARK METALLIC CYLINDRICAL SLIDER ROD
                        // =========================================================================
                        drawRect(
                            brush = rodGradient,
                            topLeft = Offset(railLeft, rodTopY),
                            size = Size(railRight - railLeft, rodHeight)
                        )

                        val leftGrooveX = railLeft + grooveOffset
                        val rightGrooveX = railRight - grooveOffset
                        drawLine(
                            color = Color.Black.copy(alpha = 0.65f),
                            start = Offset(leftGrooveX, rodTopY + 0.5.dp.toPx()),
                            end = Offset(leftGrooveX, rodBottomY - 0.5.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx()
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(leftGrooveX + 1.1.dp.toPx(), rodTopY + 1.dp.toPx()),
                            end = Offset(leftGrooveX + 1.1.dp.toPx(), rodBottomY - 1.dp.toPx()),
                            strokeWidth = 0.7.dp.toPx()
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.65f),
                            start = Offset(rightGrooveX, rodTopY + 0.5.dp.toPx()),
                            end = Offset(rightGrooveX, rodBottomY - 0.5.dp.toPx()),
                            strokeWidth = 1.1.dp.toPx()
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(rightGrooveX + 1.1.dp.toPx(), rodTopY + 1.dp.toPx()),
                            end = Offset(rightGrooveX + 1.1.dp.toPx(), rodBottomY - 1.dp.toPx()),
                            strokeWidth = 0.7.dp.toPx()
                        )

                        // =========================================================================
                        // 3. PRECISION-MACHINED RAIL END-MOUNT BRACKETS & BUMPERS AT BOTH ENDS
                        // =========================================================================
                        fun drawRailEndMount(isLeft: Boolean) {
                            val blockLeft = if (isLeft) railLeft else (railRight - mountW)
                            val bumperLeft = if (isLeft) (blockLeft + mountW - 0.5.dp.toPx()) else (blockLeft - bumperW + 0.5.dp.toPx())

                            drawRoundRect(
                                brush = bumperGradient,
                                topLeft = Offset(bumperLeft, bumperTopY),
                                size = Size(bumperW, bumperH),
                                cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                            )

                            drawRoundRect(
                                brush = mountGradient,
                                topLeft = Offset(blockLeft, mountTopY),
                                size = Size(mountW, mountH),
                                cornerRadius = CornerRadius(2.8.dp.toPx(), 2.8.dp.toPx())
                            )

                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.14f),
                                topLeft = Offset(blockLeft + 0.6.dp.toPx(), mountTopY + 0.6.dp.toPx()),
                                size = Size(mountW - 1.2.dp.toPx(), mountH - 1.2.dp.toPx()),
                                cornerRadius = CornerRadius(2.4.dp.toPx(), 2.4.dp.toPx()),
                                style = Stroke(width = 0.7.dp.toPx())
                            )

                            val screwX = blockLeft + mountW * 0.50f
                            val topScrewY = mountTopY + 4.dp.toPx()
                            val bottomScrewY = mountTopY + mountH - 4.dp.toPx()
                            drawCircle(color = Color(0xFF0A0C0F), radius = screwRadius + 0.6.dp.toPx(), center = Offset(screwX, topScrewY))
                            drawCircle(color = Color(0xFF5A6370), radius = screwRadius, center = Offset(screwX, topScrewY))
                            drawLine(
                                color = Color(0xFF15181E),
                                start = Offset(screwX - screwRadius * 0.75f, topScrewY),
                                end = Offset(screwX + screwRadius * 0.75f, topScrewY),
                                strokeWidth = 0.7.dp.toPx()
                            )
                            drawCircle(color = Color(0xFF0A0C0F), radius = screwRadius + 0.6.dp.toPx(), center = Offset(screwX, bottomScrewY))
                            drawCircle(color = Color(0xFF5A6370), radius = screwRadius, center = Offset(screwX, bottomScrewY))
                            drawLine(
                                color = Color(0xFF15181E),
                                start = Offset(screwX - screwRadius * 0.75f, bottomScrewY),
                                end = Offset(screwX + screwRadius * 0.75f, bottomScrewY),
                                strokeWidth = 0.7.dp.toPx()
                            )
                        }
                        drawRailEndMount(isLeft = true)
                        drawRailEndMount(isLeft = false)

            // =========================================================================
            // 4. SOFT HORIZONTAL APERTURE SPREAD AT THE SLIDER'S TOP SLIT
            // =========================================================================
            if (lampIntensity > 0.01f) {
                val apertureCenter = Offset(resolvedX, pillTopY + 1.5.dp.toPx())
                val apertureRadiusY = 16.dp.toPx() + (1f - holdAmount) * 6.dp.toPx()
                val apertureAlpha = 0.24f * lampIntensity * lampBreath
                scale(scaleX = 1.65f, scaleY = 1.0f, pivot = apertureCenter) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color(0xFFF6E5CA).copy(alpha = apertureAlpha),
                            0.28f to Color(0xFFF6E5CA).copy(alpha = apertureAlpha * 0.68f),
                            0.56f to Color(0xFFF6E5CA).copy(alpha = apertureAlpha * 0.28f),
                            0.80f to Color(0xFFF6E5CA).copy(alpha = apertureAlpha * 0.08f),
                            1.00f to Color.Transparent,
                            center = apertureCenter,
                            radius = apertureRadiusY
                        ),
                        radius = apertureRadiusY,
                        center = apertureCenter
                    )
                }
            }

            // =========================================================================
            // 5. LINE-CALIBRATED INTERACTIVE RISING METALLIC 'T'-SHAPED HAMMER GUIDE
            // =========================================================================
            val currentHammerHeight = restHammerHeightPx +
                strikeProgress * (strikePeakHeightPx - restHammerHeightPx).coerceAtLeast(10.dp.toPx())
            val tCrossbarTopY = (pillTopY - currentHammerHeight).coerceAtLeast(2.dp.toPx())
            val tCrossbarWidth = (15.5.dp.toPx() + strikeProgress * 1.4.dp.toPx())
            val tCrossbarHeight = 4.dp.toPx()
            val tStemWidth = 3.3.dp.toPx()
            val tStemTopY = tCrossbarTopY + tCrossbarHeight - 0.5.dp.toPx()
            val tStemBottomY = pillTopY + 1.5.dp.toPx()

            // Smooth, feathered horizontal spread of light radiating gently from the T-hammer on strike (zero circular blob!)
            if (strikeProgress > 0.10f) {
                val t = ((strikeProgress - 0.10f) / 0.90f).coerceIn(0f, 1f)
                val impactStrength = t * t * (3f - 2f * t) // Smoothstep easing
                val spreadCenter = Offset(resolvedX, tCrossbarTopY - 1.5.dp.toPx())

                val outerSpreadRadiusY = 16.dp.toPx() + impactStrength * 14.dp.toPx()
                val outerColor = lerp(
                    Color(0xFF282421),
                    Color(0xFFFFC98F),
                    lampIntensity
                )
                val outerPeakAlpha = lerp(0.11f, 0.30f, lampIntensity) * impactStrength

                scale(scaleX = 1.85f, scaleY = 1.0f, pivot = spreadCenter) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to outerColor.copy(alpha = outerPeakAlpha),
                            0.22f to outerColor.copy(alpha = outerPeakAlpha * 0.72f),
                            0.46f to outerColor.copy(alpha = outerPeakAlpha * 0.36f),
                            0.68f to outerColor.copy(alpha = outerPeakAlpha * 0.13f),
                            0.86f to outerColor.copy(alpha = outerPeakAlpha * 0.03f),
                            1.00f to Color.Transparent,
                            center = spreadCenter,
                            radius = outerSpreadRadiusY
                        ),
                        radius = outerSpreadRadiusY,
                        center = spreadCenter
                    )
                }

                // Soft warm core wash right along the crossbar strike contact line
                val innerSpreadRadiusY = 8.dp.toPx() + impactStrength * 7.dp.toPx()
                val innerColor = lerp(
                    Color(0xFF282421),
                    Color(0xFFFFE7C2),
                    lampIntensity
                )
                val innerPeakAlpha = lerp(0.07f, 0.24f, lampIntensity) * impactStrength

                scale(scaleX = 1.55f, scaleY = 0.88f, pivot = spreadCenter) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to innerColor.copy(alpha = innerPeakAlpha),
                            0.36f to innerColor.copy(alpha = innerPeakAlpha * 0.48f),
                            0.72f to innerColor.copy(alpha = innerPeakAlpha * 0.12f),
                            1.00f to Color.Transparent,
                            center = spreadCenter,
                            radius = innerSpreadRadiusY
                        ),
                        radius = innerSpreadRadiusY,
                        center = spreadCenter
                    )
                }
            }

            drawRect(
                brush = Brush.horizontalGradient(
                    0.00f to Color(0xFF1B1C1F),
                    0.45f to Color(0xFF888C96),
                    0.62f to Color(0xFF565961),
                    1.00f to Color(0xFF17181B),
                    startX = resolvedX - tStemWidth / 2f,
                    endX = resolvedX + tStemWidth / 2f
                ),
                topLeft = Offset(resolvedX - tStemWidth / 2f, tStemTopY),
                size = Size(tStemWidth, (tStemBottomY - tStemTopY).coerceAtLeast(1f))
            )

            val collarWidth = 6.2.dp.toPx()
            val collarHeight = (3.dp.toPx() + strikeProgress * 2.2.dp.toPx())
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    0.00f to Color(0xFF232529),
                    0.50f to Color(0xFF747882),
                    1.00f to Color(0xFF1E2024),
                    startX = resolvedX - collarWidth / 2f,
                    endX = resolvedX + collarWidth / 2f
                ),
                topLeft = Offset(resolvedX - collarWidth / 2f, pillTopY - collarHeight + 0.8.dp.toPx()),
                size = Size(collarWidth, collarHeight),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to lerp(Color(0xFF494C53), Color(0xFF757A84), strikeProgress.coerceIn(0f, 1f)),
                    0.38f to Color(0xFF202226),
                    1.00f to Color(0xFF0E0F11),
                    startY = tCrossbarTopY,
                    endY = tCrossbarTopY + tCrossbarHeight
                ),
                topLeft = Offset(resolvedX - tCrossbarWidth / 2f, tCrossbarTopY),
                size = Size(tCrossbarWidth, tCrossbarHeight),
                cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
            )

            drawLine(
                color = Color.White.copy(alpha = 0.24f + 0.34f * strikeProgress.coerceIn(0f, 1f)),
                start = Offset(resolvedX - tCrossbarWidth * 0.42f, tCrossbarTopY + 0.7.dp.toPx()),
                end = Offset(resolvedX + tCrossbarWidth * 0.42f, tCrossbarTopY + 0.7.dp.toPx()),
                strokeWidth = 0.9.dp.toPx()
            )

            // =========================================================================
            // 6. MACHINED SLIDER END GUIDE BUSHINGS PROTRUDING AT BOTH ENDS OF CAPSULE
            // =========================================================================
            val bushingW = 4.4.dp.toPx()
            val bushingH = 14.5.dp.toPx()
            val bushingTopY = pillTopY + (pillHeight - bushingH) / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFF595E66),
                    0.32f to Color(0xFF8B909A),
                    0.70f to Color(0xFF3E4249),
                    1.00f to Color(0xFF1E2025),
                    startY = bushingTopY,
                    endY = bushingTopY + bushingH
                ),
                topLeft = Offset(pillLeftX - bushingW + 1.5.dp.toPx(), bushingTopY),
                size = Size(bushingW, bushingH),
                cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFF595E66),
                    0.32f to Color(0xFF8B909A),
                    0.70f to Color(0xFF3E4249),
                    1.00f to Color(0xFF1E2025),
                    startY = bushingTopY,
                    endY = bushingTopY + bushingH
                ),
                topLeft = Offset(pillRightX - 1.5.dp.toPx(), bushingTopY),
                size = Size(bushingW, bushingH),
                cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
            )

            // =========================================================================
            // 7. ROUNDED MATTE-GREY CAPSULE SLIDER SHUTTLE (88.dp wide)
            // =========================================================================
            drawRoundRect(
                color = Color(0xFF4C4E53),
                topLeft = Offset(pillLeftX, pillTopY + 1.7.dp.toPx()),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(pillRadius, pillRadius)
            )

            val topCapColor = lerp(Color(0xFF98999E), Color(0xFF8D8F95), holdAmount)
            val midCapColor = lerp(Color(0xFF828388), Color(0xFF787A80), holdAmount)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.00f to topCapColor,
                    0.18f to midCapColor,
                    0.78f to Color(0xFF73747A),
                    1.00f to Color(0xFF5E6066),
                    startY = pillTopY,
                    endY = pillTopY + pillHeight - 1.2.dp.toPx()
                ),
                topLeft = Offset(pillLeftX, pillTopY),
                size = Size(pillWidth, pillHeight - 1.2.dp.toPx()),
                cornerRadius = CornerRadius(pillRadius, pillRadius)
            )

            drawRoundRect(
                color = Color.White.copy(alpha = 0.20f + 0.12f * holdAmount),
                topLeft = Offset(pillLeftX + 0.7.dp.toPx(), pillTopY + 0.7.dp.toPx()),
                size = Size(pillWidth - 1.4.dp.toPx(), pillHeight - 2.2.dp.toPx()),
                cornerRadius = CornerRadius(pillRadius, pillRadius),
                style = Stroke(width = 0.9.dp.toPx())
            )

            val gripCenterY = pillTopY + pillHeight * 0.50f
            val gripHalfH = 5.8.dp.toPx()
            val rightGripStartX = pillRightX - 20.5.dp.toPx()
            for (r in 0..2) {
                val rx = rightGripStartX + r * 3.8.dp.toPx()
                drawLine(
                    color = Color.Black.copy(alpha = 0.28f),
                    start = Offset(rx, gripCenterY - gripHalfH),
                    end = Offset(rx, gripCenterY + gripHalfH),
                    strokeWidth = 1.0.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.20f),
                    start = Offset(rx + 0.9.dp.toPx(), gripCenterY - gripHalfH + 0.5.dp.toPx()),
                    end = Offset(rx + 0.9.dp.toPx(), gripCenterY + gripHalfH - 0.5.dp.toPx()),
                    strokeWidth = 0.7.dp.toPx()
                )
            }

            // =========================================================================
            // 8. RECESSED TOP LIGHT SLIT ON THE ROUNDED MATTE-GREY SLIDER
            // =========================================================================
            val slitWidth = 18.5.dp.toPx()
            val slitHeight = 2.8.dp.toPx()
            val slitLeftX = resolvedX - slitWidth / 2f
            val slitTopY = pillTopY + 0.6.dp.toPx()

            drawRoundRect(
                color = Color(0xFF232120),
                topLeft = Offset(slitLeftX - 0.8.dp.toPx(), slitTopY - 0.6.dp.toPx()),
                size = Size(slitWidth + 1.6.dp.toPx(), slitHeight + 1.2.dp.toPx()),
                cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx())
            )

            val slitLitAlpha = (0.35f + 0.65f * maxOf(lampIntensity, holdAmount * 0.55f)).coerceIn(0f, 1f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFB347).copy(alpha = slitLitAlpha),
                        Color(0xFFFFE8AD).copy(alpha = slitLitAlpha),
                        Color(0xFFFFB347).copy(alpha = slitLitAlpha)
                    ),
                    startX = slitLeftX,
                    endX = slitLeftX + slitWidth
                ),
                topLeft = Offset(slitLeftX, slitTopY),
                size = Size(slitWidth, slitHeight),
                cornerRadius = CornerRadius(1.4.dp.toPx(), 1.4.dp.toPx())
            )

            // =========================================================================
            // 9. THREE CIRCULAR INDICATOR DOTS ON THE LEFT SIDE OF THE CAPSULE
            // =========================================================================
            val dotY = pillTopY + pillHeight * 0.48f
            val dotRadius = 2.5.dp.toPx()
            val firstDotX = pillLeftX + 13.5.dp.toPx()
            val dotSpacing = 8.6.dp.toPx()
            val activeGlow = maxOf(lampIntensity, holdAmount)

            drawCircle(
                color = Color(0xFF4BFF5C).copy(alpha = 0.16f + 0.36f * activeGlow),
                radius = dotRadius * (1.85f + 0.35f * holdAmount),
                center = Offset(firstDotX, dotY)
            )
            drawCircle(
                color = lerp(Color(0xFF42B84E), Color(0xFF76FF82), activeGlow),
                radius = dotRadius,
                center = Offset(firstDotX, dotY)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = dotRadius * 0.42f,
                center = Offset(firstDotX - 0.5.dp.toPx(), dotY - 0.5.dp.toPx())
            )

            val secondDotX = firstDotX + dotSpacing
            drawCircle(
                color = Color(0xFFEB8928),
                radius = dotRadius * 0.92f,
                center = Offset(secondDotX, dotY)
            )

            val thirdDotX = firstDotX + dotSpacing * 2f
            drawCircle(
                color = Color(0xFF4B2B2C),
                radius = dotRadius * 0.92f,
                center = Offset(thirdDotX, dotY)
            )
                    }
                }
                .testTag("carriage_slider_track")
        )
    }
}
