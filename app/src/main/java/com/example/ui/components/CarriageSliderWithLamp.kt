package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val ButteryHammerRiseEasing = CubicBezierEasing(0.22f, 0.94f, 0.30f, 1.0f)
private val ButteryHammerReturnEasing = CubicBezierEasing(0.30f, 0.0f, 0.20f, 1.0f)
private val ButteryHammerRetriggerDipEasing = CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f)

/**
 * Ultra-Lite, Zero-Recomposition Rounded Matte-Grey Carriage Slider (-1 Compact Scale)
 * with Merged Fine Floating Shadow, Machined End Hardware Details, and Line-Calibrated Rising 'T' Hammer:
 * - Reads slider X and lamp progress via lambdas strictly inside the Draw phase (zero recompositions).
 * - Merged single Gaussian-blurred fine drop shadow beneath the matte-grey shuttle and cylindrical rod
 *   replicates a clean physical air gap between the slider assembly and the E-Ink paper beneath it.
 * - Precision-machined end-mount brackets with fasteners & rubber end-stops at both rail ends,
 *   plus steel guide bushings and micro tactile grip ribs on the matte-grey slider shuttle.
 * - Supports smooth 2D movement (both horizontally across the bar and vertically down toward the bottom
 *   of the screen), managed in stationary screen coordinates by the parent canvas for zero-jitter tracking.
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
    val capsuleBlurPx = with(density) { 6.5.dp.toPx().coerceAtLeast(1f) }

    // Pre-allocated native paint & rect for a single merged fine Gaussian-blurred shadow under the slider
    val mergedCapsuleShadowPaint = remember(capsuleBlurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.BLACK
            maskFilter = BlurMaskFilter(capsuleBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val shadowRectF = remember { RectF() }

    val hammerStrikeProgress = remember { Animatable(0f) }
    LaunchedEffect(keyStrikeSeq) {
        if (keyStrikeSeq > 0) {
            if (isWordStrike) {
                // Continuous velocity-preserving re-trigger without any snapTo jump
                val currentVal = hammerStrikeProgress.value
                if (currentVal > 0.26f) {
                    val dipDuration = (26 + (currentVal * 18f).roundToInt()).coerceIn(26, 44)
                    hammerStrikeProgress.animateTo(
                        targetValue = 0.16f,
                        animationSpec = tween(
                            durationMillis = dipDuration,
                            easing = ButteryHammerRetriggerDipEasing
                        )
                    )
                }
                hammerStrikeProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(
                        durationMillis = 74,
                        easing = ButteryHammerRiseEasing
                    )
                )
                hammerStrikeProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 142,
                        easing = ButteryHammerReturnEasing
                    )
                )
            } else if (hammerStrikeProgress.value > 0f) {
                // When Spacebar is pressed (isWordStrike == false), do not strike; smoothly settle if mid-flight
                hammerStrikeProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 120,
                        easing = ButteryHammerReturnEasing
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

    val infiniteTransition = rememberInfiniteTransition(label = "slider_slit_glow")
    val lampBreathState = infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lamp_breath_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .testTag("carriage_slider_assembly")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeightDp)
                .testTag("carriage_slider_track")
        ) {
            val lampIntensity = lampProgressProvider().coerceIn(0f, 1f)
            val holdAmount = holdVisualState.value.coerceIn(0f, 1f)
            val lampBreath = lampBreathState.value
            val rawStrike = hammerStrikeProgress.value.coerceIn(0f, 1f)
            // Hermite smoothstep shaping for silky-smooth turnaround at both rest and peak
            val strikeProgress = rawStrike * rawStrike * (3f - 2f * rawStrike)

            // Refined 88.dp shuttle width so left indicator dots, center light slit, and right grip ribs have clean separation
            val pillWidth = 88.dp.toPx()
            val pillHeight = 32.dp.toPx()
            val pillRadius = pillHeight / 2f

            val railLeft = 4.dp.toPx()
            val railRight = size.width - 4.dp.toPx()
            val paperSideMarginPx = 14.dp.toPx()
            val minCenterX = paperSideMarginPx + pillWidth / 2f + 2.dp.toPx()
            val maxCenterX = (size.width - paperSideMarginPx - pillWidth / 2f - 2.dp.toPx())
                .coerceAtLeast(minCenterX + 1f)

            val resolvedX = sliderXProvider().coerceIn(minCenterX, maxCenterX)
            val pillLeftX = resolvedX - pillWidth / 2f
            val pillRightX = resolvedX + pillWidth / 2f

            // Keep the capsule Y rock-solid during typing so the T-hammer glides cleanly without capsule shake
            val pillTopY = canvasTopHeadroomPx + (holdAmount * 1.0.dp.toPx())
            val railCenterY = canvasTopHeadroomPx + pillHeight / 2f
            val rodHeight = 10.5.dp.toPx()
            val rodTopY = railCenterY - rodHeight / 2f
            val rodBottomY = rodTopY + rodHeight

            // =========================================================================
            // 1. MERGED SINGLE FINE FLOATING DROP SHADOW UNDER THE ROD AND SLIDER
            // =========================================================================
            val paperShadowLeft = paperSideMarginPx
            val paperShadowWidth = (size.width - paperSideMarginPx * 2f).coerceAtLeast(1f)
            val shadowStrength = 1f + 0.16f * lampIntensity

            // 1a. Unified single smooth vertical shadow gradient under the cylindrical rod
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Black.copy(alpha = 0.22f * shadowStrength),
                    0.35f to Color.Black.copy(alpha = 0.16f * shadowStrength),
                    0.72f to Color.Black.copy(alpha = 0.05f * shadowStrength),
                    1.00f to Color.Transparent,
                    startY = rodBottomY,
                    endY = rodBottomY + 13.dp.toPx()
                ),
                topLeft = Offset(paperShadowLeft, rodBottomY),
                size = Size(paperShadowWidth, 13.dp.toPx())
            )

            // 1b. Single merged Gaussian-blurred fine shadow directly beneath the slider capsule
            val capsuleShadowDropY = (5.5f - 1.2f * holdAmount).dp.toPx()
            val capsuleShadowAlpha = ((0.30f - 0.04f * holdAmount) * shadowStrength).coerceIn(0f, 0.55f)
            drawIntoCanvas { canvas ->
                mergedCapsuleShadowPaint.alpha = (255f * capsuleShadowAlpha).roundToInt().coerceIn(0, 255)
                shadowRectF.set(
                    pillLeftX + 1.5.dp.toPx(),
                    pillTopY + capsuleShadowDropY,
                    pillRightX - 1.5.dp.toPx(),
                    pillTopY + pillHeight + capsuleShadowDropY - 1.dp.toPx()
                )
                canvas.nativeCanvas.drawRoundRect(
                    shadowRectF,
                    pillRadius,
                    pillRadius,
                    mergedCapsuleShadowPaint
                )
            }

            // =========================================================================
            // 2. HORIZONTAL DARK METALLIC CYLINDRICAL SLIDER ROD
            // =========================================================================
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0xFF0A0D11),
                    0.20f to Color(0xFF1A222D),
                    0.44f to Color(0xFF5D6D82),
                    0.54f to Color(0xFF424F61),
                    0.78f to Color(0xFF131820),
                    1.00f to Color(0xFF06080B),
                    startY = rodTopY,
                    endY = rodBottomY
                ),
                topLeft = Offset(railLeft, rodTopY),
                size = Size(railRight - railLeft, rodHeight)
            )

            val grooveOffset = 18.5.dp.toPx()
            listOf(railLeft + grooveOffset, railRight - grooveOffset).forEach { gx ->
                drawLine(
                    color = Color.Black.copy(alpha = 0.65f),
                    start = Offset(gx, rodTopY + 0.5.dp.toPx()),
                    end = Offset(gx, rodBottomY - 0.5.dp.toPx()),
                    strokeWidth = 1.1.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(gx + 1.1.dp.toPx(), rodTopY + 1.dp.toPx()),
                    end = Offset(gx + 1.1.dp.toPx(), rodBottomY - 1.dp.toPx()),
                    strokeWidth = 0.7.dp.toPx()
                )
            }

            // =========================================================================
            // 3. PRECISION-MACHINED RAIL END-MOUNT BRACKETS & BUMPERS AT BOTH ENDS
            // =========================================================================
            val mountW = 12.5.dp.toPx()
            val mountH = 23.dp.toPx()
            val mountTopY = railCenterY - mountH / 2f
            val bumperW = 3.2.dp.toPx()
            val bumperH = 15.dp.toPx()
            val bumperTopY = railCenterY - bumperH / 2f

            fun drawRailEndMount(isLeft: Boolean) {
                val blockLeft = if (isLeft) railLeft else (railRight - mountW)
                val bumperLeft = if (isLeft) (blockLeft + mountW - 0.5.dp.toPx()) else (blockLeft - bumperW + 0.5.dp.toPx())

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color(0xFF2B2F36),
                        0.45f to Color(0xFF474E59),
                        1.00f to Color(0xFF101216),
                        startY = bumperTopY,
                        endY = bumperTopY + bumperH
                    ),
                    topLeft = Offset(bumperLeft, bumperTopY),
                    size = Size(bumperW, bumperH),
                    cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color(0xFF2C313A),
                        0.28f to Color(0xFF1B1F26),
                        0.76f to Color(0xFF12151A),
                        1.00f to Color(0xFF090B0E),
                        startY = mountTopY,
                        endY = mountTopY + mountH
                    ),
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
                val screwRadius = 1.7.dp.toPx()
                listOf(mountTopY + 4.dp.toPx(), mountTopY + mountH - 4.dp.toPx()).forEach { sy ->
                    drawCircle(
                        color = Color(0xFF0A0C0F),
                        radius = screwRadius + 0.6.dp.toPx(),
                        center = Offset(screwX, sy)
                    )
                    drawCircle(
                        color = Color(0xFF5A6370),
                        radius = screwRadius,
                        center = Offset(screwX, sy)
                    )
                    drawLine(
                        color = Color(0xFF15181E),
                        start = Offset(screwX - screwRadius * 0.75f, sy),
                        end = Offset(screwX + screwRadius * 0.75f, sy),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }
            }
            drawRailEndMount(isLeft = true)
            drawRailEndMount(isLeft = false)

            // =========================================================================
            // 4. SOFT RADIAL APERTURE BLOOM AT THE SLIDER'S TOP SLIT
            // =========================================================================
            if (lampIntensity > 0.01f) {
                val apertureCenter = Offset(resolvedX, pillTopY + 2.dp.toPx())
                val apertureRadius = 14.dp.toPx() + (1f - holdAmount) * 5.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to Color(0xFFF6E5CA).copy(alpha = 0.28f * lampIntensity * lampBreath),
                        0.50f to Color(0xFFF6E5CA).copy(alpha = 0.14f * lampIntensity * lampBreath),
                        1.00f to Color.Transparent,
                        center = apertureCenter,
                        radius = apertureRadius
                    ),
                    radius = apertureRadius,
                    center = apertureCenter
                )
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

            if (strikeProgress > 0.35f) {
                val impactFraction = ((strikeProgress - 0.35f) / 0.70f).coerceIn(0f, 1f)
                val impactRadius = (7.dp.toPx() + impactFraction * 6.dp.toPx())
                val baseImpactColor = lerp(
                    Color(0xFF282421).copy(alpha = 0.22f),
                    Color(0xFFFFBD8C).copy(alpha = 0.44f),
                    lampIntensity
                )
                drawCircle(
                    color = baseImpactColor.copy(alpha = baseImpactColor.alpha * impactFraction),
                    radius = impactRadius,
                    center = Offset(resolvedX, tCrossbarTopY + 1.dp.toPx())
                )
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
}
