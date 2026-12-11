package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.data.PaperBackgroundStyle
import com.example.data.RibbonInkColor
import com.example.ui.theme.AmberLampCore
import com.example.ui.theme.AmberLampGlow
import com.example.ui.theme.EInkInkCharcoal
import com.example.ui.theme.EInkPaperLight
import com.example.ui.theme.TypewriterInkNavyBlue
import com.example.ui.theme.TypewriterInkVintageRed
import com.example.ui.theme.UnderwoodTypewriterFontFamily
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val SilkyMotionEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
private val UltraSmoothSlowSliderEasing = CubicBezierEasing(0.18f, 0.92f, 0.28f, 1.0f)

/**
 * Generates a lightweight, seamless 160x160 tileable E-Ink micro-capsule & cotton paper-weave grain
 * texture once, giving the paper an authentic tactile surface that visibly moves 1:1 with the text roll.
 */
private fun createEInkGrainBitmap(tileSize: Int = 160): Bitmap {
    val bitmap = Bitmap.createBitmap(tileSize, tileSize, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(tileSize * tileSize)
    val rng = Random(202509L)

    for (y in 0 until tileSize) {
        val rowOffset = y * tileSize
        // Subtle horizontal paper-fiber weave every few rows so vertical paper feed motion is tactile & visible
        val isFiberRow = (y % 16 == 0) || (y % 27 == 0)
        for (x in 0 until tileSize) {
            val roll = rng.nextFloat()
            val pixel = when {
                isFiberRow && roll < 0.42f -> {
                    val a = 14 + rng.nextInt(14)
                    (a shl 24) or 0x002E3136
                }
                roll < 0.30f -> {
                    val a = 10 + rng.nextInt(15)
                    (a shl 24) or 0x0034373C
                }
                roll < 0.56f -> {
                    val a = 8 + rng.nextInt(14)
                    (a shl 24) or 0x00FFFFFF
                }
                roll < 0.588f -> {
                    val a = 26 + rng.nextInt(24)
                    (a shl 24) or 0x002A2C30
                }
                else -> 0x00000000
            }
            pixels[rowOffset + x] = pixel
        }
    }

    bitmap.setPixels(pixels, 0, tileSize, 0, 0, tileSize, tileSize)
    return bitmap
}

private data class TypewriterLineBreakdown(
    val visualLines: List<String>,
    val linePageIndices: List<Int>,
    val lineStartOffsets: List<Int>,
    val lineEndOffsets: List<Int>
)

private class ActivePaperLayoutRef {
    var breakdown: TypewriterLineBreakdown = TypewriterLineBreakdown(
        visualLines = listOf(""),
        linePageIndices = listOf(0),
        lineStartOffsets = listOf(0),
        lineEndOffsets = listOf(0)
    )
    var currentVisualLine: Int = 0
    var cursorXInTextPx: Float = 0f
}

/**
 * Pixel-accurate typewriter line wrapper using the actual proportional [UnderwoodTypewriterFontFamily] metrics:
 * - Wraps words at word boundaries when reaching the standard page width [printableLineWidthPx].
 * - Wraps continuous Spacebar presses to a new line when reaching [printableLineWidthPx], while each
 *   individual spacebar press advances only by the exact width of that single space.
 * - Preserves all preceding spaces and line breaks when typing new characters after continuous spaces.
 */
private fun computeTypewriterLineBreakdown(
    rawText: String,
    printableLineWidthPx: Float,
    measurePrefixWidthPx: (String) -> Float
): TypewriterLineBreakdown {
    val safeMaxLineWidthPx = printableLineWidthPx.coerceAtLeast(80f)
    if (rawText.isEmpty()) {
        return TypewriterLineBreakdown(
            visualLines = listOf(""),
            linePageIndices = listOf(0),
            lineStartOffsets = listOf(0),
            lineEndOffsets = listOf(0)
        )
    }

    val extracted = ArrayList<String>(16)
    val pageIndices = ArrayList<Int>(16)
    val startOffsets = ArrayList<Int>(16)
    val endOffsets = ArrayList<Int>(16)

    var pos = 0
    var lastEndedWithExplicitNewline = false
    var lastHitPageBoundary = false

    while (pos < rawText.length) {
        val segStart = pos
        val pageIdx = segStart / 300
        val nextPageBoundary = minOf(rawText.length, (pageIdx + 1) * 300)

        if (rawText[segStart] == '\n') {
            extracted.add("")
            pageIndices.add(pageIdx)
            startOffsets.add(segStart)
            endOffsets.add(segStart)
            pos = segStart + 1
            lastEndedWithExplicitNewline = true
            lastHitPageBoundary = false
            continue
        }

        var newlineIdx = -1
        for (k in segStart until nextPageBoundary) {
            if (rawText[k] == '\n') {
                newlineIdx = k
                break
            }
        }
        val segmentLimit = if (newlineIdx != -1) newlineIdx else nextPageBoundary

        val fullSegmentText = rawText.substring(segStart, segmentLimit)
        val fullSegmentWidth = measurePrefixWidthPx(fullSegmentText)
        if (fullSegmentWidth <= safeMaxLineWidthPx || (segmentLimit - segStart) <= 1) {
            var contentEnd = segmentLimit
            while (contentEnd > segStart && rawText[contentEnd - 1] == '\r') {
                contentEnd--
            }
            extracted.add(rawText.substring(segStart, contentEnd))
            pageIndices.add(pageIdx)
            startOffsets.add(segStart)
            endOffsets.add(segmentLimit)
            if (newlineIdx != -1) {
                pos = newlineIdx + 1
                lastEndedWithExplicitNewline = true
                lastHitPageBoundary = false
            } else {
                pos = segmentLimit
                lastEndedWithExplicitNewline = false
                lastHitPageBoundary = (segmentLimit == (pageIdx + 1) * 300)
            }
        } else {
            var low = segStart + 1
            var high = minOf(segmentLimit - 1, segStart + 120)
            var maxFitEnd = low
            while (low <= high) {
                val mid = (low + high) ushr 1
                val candidateWidth = measurePrefixWidthPx(rawText.substring(segStart, mid))
                if (candidateWidth <= safeMaxLineWidthPx) {
                    maxFitEnd = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }

            val overflowCharIdx = maxFitEnd
            val lineBreakEnd = if (rawText[overflowCharIdx] == ' ') {
                maxFitEnd
            } else {
                var wordStart = overflowCharIdx
                while (wordStart > segStart && rawText[wordStart - 1] != ' ') {
                    wordStart--
                }
                var spaceRunStart = wordStart
                while (spaceRunStart > segStart && rawText[spaceRunStart - 1] == ' ') {
                    spaceRunStart--
                }
                val precedingSpaceCount = wordStart - spaceRunStart
                val hasWordBeforeSpaces = spaceRunStart > segStart
                if (hasWordBeforeSpaces && precedingSpaceCount in 1..3) {
                    wordStart
                } else {
                    maxFitEnd
                }
            }

            var contentEnd = lineBreakEnd
            while (contentEnd > segStart && rawText[contentEnd - 1] == '\r') {
                contentEnd--
            }
            extracted.add(rawText.substring(segStart, contentEnd))
            pageIndices.add(pageIdx)
            startOffsets.add(segStart)
            endOffsets.add(lineBreakEnd)
            pos = lineBreakEnd
            lastEndedWithExplicitNewline = false
            lastHitPageBoundary = (lineBreakEnd == (pageIdx + 1) * 300)
        }
    }

    if (lastEndedWithExplicitNewline || lastHitPageBoundary) {
        extracted.add("")
        pageIndices.add(rawText.length / 300)
        startOffsets.add(rawText.length)
        endOffsets.add(rawText.length)
    }

    return TypewriterLineBreakdown(
        visualLines = extracted,
        linePageIndices = pageIndices,
        lineStartOffsets = startOffsets,
        lineEndOffsets = endOffsets
    )
}

/**
 * Matte E-Ink Physical Paper Sheet Canvas:
 * - Pure deep dark backdrop (`#07080A`) behind the bent paper sheet (no background image).
 * - Sculptural 3D backward paper bend at the top with a clearly visible physical paper cut edge
 *   and backward-curled return lip when the paper bends backwards over the platen roller.
 * - Bend animation and paper roll speed reduced by -1 step for ultra-smooth, unhurried motion.
 * - Paper surface texture, page dividers, and text move 1:1 together, and text bends all the way
 *   up to the curved top paper edge while tapering horizontally with the bent paper silhouette.
 */
@Composable
fun PaperFeedCanvas(
    title: String,
    onTitleChanged: (String) -> Unit,
    textFieldValue: TextFieldValue,
    onTextChanged: (TextFieldValue) -> Unit,
    lines: List<String>,
    activeLineIndex: Int,
    currentColumn: Int,
    maxColumnsPerLine: Int,
    sliderFraction: Float,
    wordCount: Int,
    charCount: Int,
    maxCharLimit: Int,
    noteCount: Int,
    ribbonColor: RibbonInkColor,
    charInkColors: List<RibbonInkColor> = emptyList(),
    paperBackground: PaperBackgroundStyle = PaperBackgroundStyle.AGED_PARCHMENT,
    isDarkMode: Boolean,
    isSoundEnabled: Boolean,
    isVibrationEnabled: Boolean = true,
    isInMarginBellZone: Boolean,
    lineBreakFlashSeq: Int,
    keyStrikeSeq: Int,
    isWordStrike: Boolean = true,
    lineBreakCount: Int,
    onSliderScrubbed: (Float) -> Unit,
    onTriggerLineBreak: () -> Unit,
    onHomeClicked: () -> Unit,
    onShareClicked: () -> Unit,
    onCycleRibbonColor: () -> Unit = {},
    onToggleDarkMode: () -> Unit,
    onToggleSound: () -> Unit = {},
    onToggleVibration: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val exactLineHeightPx = with(density) { 28.sp.toPx() }
    val pageSpaceGapDp = 36.dp
    val pageSpaceGapPx = with(density) { pageSpaceGapDp.toPx() }
    // Generous ~3-line blank paper space at the top AND bottom of each page
    val newPageTopMarginPx = exactLineHeightPx * 3f
    val pageBottomMarginPx = exactLineHeightPx * 3f
    val interPageTotalAdvancePx = pageBottomMarginPx + pageSpaceGapPx + newPageTopMarginPx

    val paperSideMarginDp = 14.dp
    val paperSideMarginPx = with(density) { paperSideMarginDp.toPx() }
    val horizontalTextPadDp = 36.dp
    val horizontalPaperPadPx = with(density) { horizontalTextPadDp.toPx() }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val eInkGrainBitmap = remember { createEInkGrainBitmap(160) }

    val layoutRef = remember { ActivePaperLayoutRef() }
    var lastTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var manualScrollDeltaPx by remember { mutableFloatStateOf(0f) }
    var showBlinkerOptionsMenu by remember { mutableStateOf(false) }
    var copiedOrCutTextFromField by rememberSaveable { mutableStateOf("") }

    val latestTextFieldValue by rememberUpdatedState(textFieldValue)
    val latestOnTextChanged by rememberUpdatedState(onTextChanged)

    fun lineVerticalOffsetPx(
        lineIdx: Int,
        pageIndices: List<Int> = layoutRef.breakdown.linePageIndices
    ): Float {
        val pageIdx = pageIndices.getOrElse(lineIdx) { 0 }
        return (lineIdx * exactLineHeightPx) + (pageIdx * interPageTotalAdvancePx)
    }

    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val prefixWidthCache = remember(density) { HashMap<String, Float>(512) }
    val typewriterLineTextStyle = remember {
        TextStyle(
            fontFamily = UnderwoodTypewriterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 19.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.8.sp
        )
    }

    fun measurePrefixWidthPx(subText: String): Float {
        if (subText.isEmpty()) return 0f
        prefixWidthCache[subText]?.let { return it }
        val measured = textMeasurer.measure(
            text = subText + "I",
            style = typewriterLineTextStyle,
            softWrap = false,
            maxLines = 1
        )
        val width = measured.getBoundingBox(subText.length).left.coerceAtLeast(0f)
        if (prefixWidthCache.size > 2048) {
            prefixWidthCache.clear()
        }
        prefixWidthCache[subText] = width
        return width
    }

    fun resolveXInVisualLinePx(
        visualLineIdx: Int,
        rawCharOffset: Int,
        starts: List<Int> = layoutRef.breakdown.lineStartOffsets,
        linesList: List<String> = layoutRef.breakdown.visualLines,
        totalTextLen: Int = latestTextFieldValue.text.length
    ): Float {
        if (totalTextLen <= 0 || visualLineIdx !in starts.indices) return 0f
        val segStart = starts[visualLineIdx].coerceIn(0, totalTextLen)
        val lineStr = linesList.getOrElse(visualLineIdx) { "" }
        val visibleLen = lineStr.length.coerceAtMost((totalTextLen - segStart).coerceAtLeast(0))
        if (visibleLen <= 0) return 0f

        val localOffset = (rawCharOffset - segStart).coerceIn(0, visibleLen)
        if (localOffset <= 0) return 0f
        return measurePrefixWidthPx(lineStr.substring(0, localOffset))
    }

    fun resolveCursorLineAndX(
        rawCursorOffset: Int,
        starts: List<Int>,
        ends: List<Int>,
        linesList: List<String>,
        totalTextLen: Int
    ): Pair<Int, Float> {
        val safeOffset = rawCursorOffset.coerceIn(0, totalTextLen)
        if (starts.isEmpty()) return 0 to 0f

        var matchedVisualLine = starts.lastIndex
        for (idx in starts.indices) {
            val s = starts[idx]
            val e = ends.getOrElse(idx) { s }
            if (s == e && safeOffset == s) {
                matchedVisualLine = idx
                break
            } else if (safeOffset in s until e) {
                matchedVisualLine = idx
                break
            } else if (idx == starts.lastIndex && safeOffset == e) {
                matchedVisualLine = idx
                break
            } else if (safeOffset == e && idx + 1 <= starts.lastIndex && starts[idx + 1] > e) {
                matchedVisualLine = idx
                break
            }
        }

        val xPx = resolveXInVisualLinePx(
            visualLineIdx = matchedVisualLine,
            rawCharOffset = safeOffset,
            starts = starts,
            linesList = linesList,
            totalTextLen = totalTextLen
        )
        return matchedVisualLine to xPx
    }

    // 2D slider movement state:
    // - isSliderActivelyHeld: true while finger is actively pressing/dragging the slider
    // - isSliderDisplaced: true when the slider has been moved (e.g. down to the bottom on hold-press or manual drag),
    //   staying parked there until the user taps the paper to resume typing (or types a key)!
    var isSliderActivelyHeld by remember { mutableStateOf(false) }
    var isSliderDisplaced by remember { mutableStateOf(false) }
    var displacedSliderX by remember { mutableFloatStateOf(0f) }
    var displacedSliderRailY by remember { mutableFloatStateOf(0f) }

    // Hoisted '<' floating controls capsule bar state: slides back closed automatically only when typing from the keyboard
    var isCapsuleOpen by remember { mutableStateOf(false) }
    var lastObservedTextForCapsule by remember { mutableStateOf(textFieldValue.text) }

    LaunchedEffect(textFieldValue.text) {
        if (textFieldValue.text != lastObservedTextForCapsule) {
            lastObservedTextForCapsule = textFieldValue.text
            if (isCapsuleOpen) {
                isCapsuleOpen = false
            }
        }
    }

    // If the user starts typing while the slider was parked at the bottom, smoothly glide it back to typing position
    LaunchedEffect(textFieldValue.text, keyStrikeSeq) {
        manualScrollDeltaPx = 0f
        showBlinkerOptionsMenu = false
        if (isSliderDisplaced && !isSliderActivelyHeld) {
            isSliderDisplaced = false
            onSliderScrubbed(-1f)
        }
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val lampProgressState = animateFloatAsState(
        targetValue = if (isDarkMode) 1f else 0f,
        animationSpec = tween(durationMillis = 720, easing = SilkyMotionEasing),
        label = "ultra_smooth_lamp_progress"
    )

    // Subtle cotton-paper leading-edge sheen that gently accompanies a newly added 300-char page as it rolls in
    val newPageArrivalSheenAnimatable = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "parabolic_slider_light")
    val pointerPulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typing_pointer_pulse"
    )

    fun resolveComposeInkColor(ink: RibbonInkColor): Color = when (ink) {
        RibbonInkColor.BLACK -> EInkInkCharcoal
        RibbonInkColor.NAVY_BLUE -> TypewriterInkNavyBlue
        RibbonInkColor.VINTAGE_RED -> TypewriterInkVintageRed
    }

    val resolvedInkColor = resolveComposeInkColor(ribbonColor)

    // Single Crisp White Paper Theme (#F6F6F3) against a completely black upper & outer backdrop (#000000)
    val crispWhitePaperColor = Color(0xFFF6F6F3)
    val pureBlackBackdropColor = Color(0xFF000000)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(pureBlackBackdropColor)
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val activeLine = layoutRef.currentVisualLine
                    val lineCount = layoutRef.breakdown.visualLines.size
                    manualScrollDeltaPx = (manualScrollDeltaPx - dragAmount)
                        .coerceIn(
                            -(activeLine * exactLineHeightPx + newPageTopMarginPx),
                            (lineCount * exactLineHeightPx + pageBottomMarginPx)
                        )
                }
            }
    ) {
        val screenHeightPx = constraints.maxHeight.toFloat()
        val screenWidthPx = constraints.maxWidth.toFloat()
        val printableLineWidthPx = (screenWidthPx - 2f * horizontalPaperPadPx).coerceAtLeast(100f)
        val printableWidthKey = printableLineWidthPx.roundToInt()

        // Pure synchronous layout breakdown & cursor resolution (ZERO state mutations during composition -> ZERO double recompositions!)
        val lineBreakdown = remember(textFieldValue.text, printableWidthKey, density) {
            computeTypewriterLineBreakdown(
                rawText = textFieldValue.text,
                printableLineWidthPx = printableLineWidthPx,
                measurePrefixWidthPx = ::measurePrefixWidthPx
            )
        }
        val visualLines = lineBreakdown.visualLines
        val linePageIndices = lineBreakdown.linePageIndices
        val lineStartOffsets = lineBreakdown.lineStartOffsets
        val lineEndOffsets = lineBreakdown.lineEndOffsets

        val (matchedCursorLine, cursorXInTextPx) = remember(lineBreakdown, textFieldValue.selection.end) {
            resolveCursorLineAndX(
                rawCursorOffset = textFieldValue.selection.end,
                starts = lineBreakdown.lineStartOffsets,
                ends = lineBreakdown.lineEndOffsets,
                linesList = lineBreakdown.visualLines,
                totalTextLen = textFieldValue.text.length
            )
        }
        val currentVisualLine = if (textFieldValue.selection.collapsed) {
            matchedCursorLine
        } else {
            layoutRef.currentVisualLine.coerceIn(0, visualLines.lastIndex.coerceAtLeast(0))
        }
        layoutRef.breakdown = lineBreakdown
        layoutRef.currentVisualLine = currentVisualLine
        layoutRef.cursorXInTextPx = cursorXInTextPx

        // Compute vertical paper roll target on Frame 0 using the fresh derived currentVisualLine & linePageIndices.
        // Only rolls into a newly added page AFTER completing all 300 characters, using a visibly soothing,
        // unhurried critically-damped glide while keeping normal line wraps crisp and continuous.
        val currentPageIdx = linePageIndices.getOrElse(currentVisualLine) { 0 }
        val targetRollOffsetPx = (lineVerticalOffsetPx(currentVisualLine, linePageIndices) + manualScrollDeltaPx)
            .coerceAtLeast(0f)
        val rollOffsetAnimatable = remember { Animatable(targetRollOffsetPx) }
        var hasInitializedRoll by remember { mutableStateOf(false) }
        var previousPageIdxForRoll by remember { mutableIntStateOf(currentPageIdx) }
        var newPageArrivalSeq by remember { mutableIntStateOf(0) }

        LaunchedEffect(targetRollOffsetPx) {
            if (!hasInitializedRoll) {
                hasInitializedRoll = true
                previousPageIdxForRoll = currentPageIdx
                rollOffsetAnimatable.snapTo(targetRollOffsetPx)
                return@LaunchedEffect
            }
            val addedNewPageForward = currentPageIdx == previousPageIdxForRoll + 1 && manualScrollDeltaPx == 0f
            previousPageIdxForRoll = currentPageIdx
            if (addedNewPageForward) {
                newPageArrivalSeq += 1
                // Visibly soothing, unhurried new-page feed (~980ms critically-damped glide with zero bounce)
                rollOffsetAnimatable.animateTo(
                    targetValue = targetRollOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 1.0f,
                        stiffness = 34f,
                        visibilityThreshold = 0.05f
                    )
                )
            } else {
                rollOffsetAnimatable.animateTo(
                    targetValue = targetRollOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 1.0f,
                        stiffness = 135f,
                        visibilityThreshold = 0.05f
                    )
                )
            }
        }
        LaunchedEffect(newPageArrivalSeq) {
            if (newPageArrivalSeq > 0) {
                newPageArrivalSheenAnimatable.snapTo(0f)
                newPageArrivalSheenAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
                newPageArrivalSheenAnimatable.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 820, easing = SilkyMotionEasing)
                )
            }
        }
        val animatedRollOffsetState = rollOffsetAnimatable.asState()

        val flatTopPaperYDp = 0.dp
        val flatTopPaperY = 0f

        // Slightly raised default (home) vertical center of the carriage slider rail (0.44f, moved up from 0.50f)
        val pillHeightPx = with(density) { 32.dp.toPx() }
        val fixedSliderRailCenterY = screenHeightPx * 0.44f
        val homePillTopScreenY = fixedSliderRailCenterY - (pillHeightPx / 2f)

        // Vertical range for dragging or parking the slider toward the bottom of the screen
        val minSliderRailCenterY = (fixedSliderRailCenterY - with(density) { 18.dp.toPx() })
            .coerceAtLeast(with(density) { 64.dp.toPx() })
        val maxSliderRailCenterY = (screenHeightPx - with(density) { 104.dp.toPx() })
            .coerceAtLeast(fixedSliderRailCenterY + 1f)

        // Active typing line sits cleanly above the home slider's T-hammer
        val fixedActiveLineBottomY = (homePillTopScreenY - with(density) { 18.dp.toPx() })
            .coerceAtLeast(exactLineHeightPx * 2f)
        val fixedActiveLineTopY = fixedActiveLineBottomY - exactLineHeightPx

        // Line-calibrated T-hammer heights
        val activeLineStrikeMidY = fixedActiveLineTopY + (exactLineHeightPx * 0.46f)
        val restHammerHeightPx = (homePillTopScreenY - fixedActiveLineBottomY - with(density) { 3.dp.toPx() })
            .coerceAtLeast(with(density) { 12.dp.toPx() })
        val strikePeakHeightPx = (homePillTopScreenY - activeLineStrikeMidY)
            .coerceAtLeast(restHammerHeightPx + with(density) { 14.dp.toPx() })
        val sliderCanvasTopHeadroomPx = (strikePeakHeightPx + with(density) { 16.dp.toPx() })
            .coerceAtLeast(with(density) { 52.dp.toPx() })

        // Slider horizontal travel bounds inside the physical paper sheet margins
        val pillWidthPx = with(density) { 88.dp.toPx() }
        val minCenterX = paperSideMarginPx + pillWidthPx / 2f + with(density) { 2.dp.toPx() }
        val maxCenterX = (screenWidthPx - paperSideMarginPx - pillWidthPx / 2f - with(density) { 2.dp.toPx() })
            .coerceAtLeast(minCenterX + 1f)

        val typingCursorSliderX = (horizontalPaperPadPx + cursorXInTextPx).coerceIn(minCenterX, maxCenterX)

        val targetSliderX = if (isSliderActivelyHeld || isSliderDisplaced) {
            displacedSliderX.coerceIn(minCenterX, maxCenterX)
        } else {
            typingCursorSliderX
        }
        val targetSliderRailY = if (isSliderActivelyHeld || isSliderDisplaced) {
            displacedSliderRailY.coerceIn(minSliderRailCenterY, maxSliderRailCenterY)
        } else {
            fixedSliderRailCenterY
        }

        // Velocity-preserving carriage slider X animation:
        // - Active finger drag: instant 1:1 snapTo
        // - Hold-press park glide: ultra-smooth 1080ms glide
        // - New line / carriage return leftward sweep: silky critically-damped spring (stiffness 170f) synchronized
        //   with vertical paper roll (135f), preserving continuous velocity even if typing resumes mid-return
        // - Single-character forward typing: crisp critically-damped spring (stiffness 500f)
        val sliderXAnimatable = remember { Animatable(targetSliderX) }
        var hasInitializedSliderX by remember { mutableStateOf(false) }
        var previousLineForSliderX by remember { mutableIntStateOf(currentVisualLine) }
        var previousPageForSliderX by remember { mutableIntStateOf(currentPageIdx) }
        LaunchedEffect(targetSliderX, isSliderActivelyHeld, isSliderDisplaced) {
            if (!hasInitializedSliderX) {
                hasInitializedSliderX = true
                previousLineForSliderX = currentVisualLine
                previousPageForSliderX = currentPageIdx
                sliderXAnimatable.snapTo(targetSliderX)
                return@LaunchedEffect
            }
            val lineChanged = currentVisualLine != previousLineForSliderX
            val advancedToNewPage = currentPageIdx == previousPageForSliderX + 1
            previousLineForSliderX = currentVisualLine
            previousPageForSliderX = currentPageIdx
            val deltaX = targetSliderX - sliderXAnimatable.value

            when {
                isSliderActivelyHeld -> {
                    sliderXAnimatable.snapTo(targetSliderX)
                }
                isSliderDisplaced -> {
                    sliderXAnimatable.animateTo(
                        targetValue = targetSliderX,
                        animationSpec = tween(durationMillis = 1080, easing = UltraSmoothSlowSliderEasing)
                    )
                }
                advancedToNewPage -> {
                    // Harmonize the carriage return glide with the soothing new-page feed
                    sliderXAnimatable.animateTo(
                        targetValue = targetSliderX,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 78f,
                            visibilityThreshold = 0.05f
                        )
                    )
                }
                lineChanged || deltaX < -48f -> {
                    sliderXAnimatable.animateTo(
                        targetValue = targetSliderX,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 170f,
                            visibilityThreshold = 0.05f
                        )
                    )
                }
                else -> {
                    sliderXAnimatable.animateTo(
                        targetValue = targetSliderX,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 500f,
                            visibilityThreshold = 0.05f
                        )
                    )
                }
            }
        }
        val animatedSliderXState = sliderXAnimatable.asState()

        val animatedSliderRailYState = animateFloatAsState(
            targetValue = targetSliderRailY,
            animationSpec = if (isSliderActivelyHeld) {
                spring(dampingRatio = 1.0f, stiffness = 3600f)
            } else {
                // Ultra-smooth, lower-speed glide when moving the slider down to the bottom of the screen (and back)
                tween(durationMillis = 1080, easing = UltraSmoothSlowSliderEasing)
            },
            label = "slider_2d_y"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val paperLeftX = paperSideMarginPx
                    val paperRightX = size.width - paperSideMarginPx
                    val paperWidth = (paperRightX - paperLeftX).coerceAtLeast(1f)

                    val dynamicPaperPath = Path()

                    // 1. Pre-cached E-Ink micro-capsule & paper fiber grain shader (moves 1:1 with paper feed)
                    val tileSizePx = eInkGrainBitmap.width.toFloat()
                    val grainShader = BitmapShader(
                        eInkGrainBitmap,
                        Shader.TileMode.REPEAT,
                        Shader.TileMode.REPEAT
                    )
                    val grainMatrix = Matrix()
                    val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        shader = grainShader
                    }

                    // 2. RESTORED NATURAL BULB LIGHT SHADERS & BLOOM AT THE SLIDER
                    val outerBulbThrowShader = RadialGradient(
                        0f,
                        0f,
                        100f,
                        intArrayOf(
                            0xF2F6E5CA.toInt(),
                            0xE0F6E5CA.toInt(),
                            0xC2F6E5CA.toInt(),
                            0x99F6E5CA.toInt(),
                            0x6EF6E5CA.toInt(),
                            0x45F6E5CA.toInt(),
                            0x24F6E5CA.toInt(),
                            0x0EF6E5CA.toInt(),
                            0x03F6E5CA.toInt(),
                            0x00F6E5CA
                        ),
                        floatArrayOf(0.00f, 0.14f, 0.28f, 0.43f, 0.57f, 0.70f, 0.81f, 0.90f, 0.96f, 1.00f),
                        Shader.TileMode.CLAMP
                    )
                    val outerBulbMatrix = Matrix()
                    val outerBulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        shader = outerBulbThrowShader
                    }

                    val midBulbPlumeShader = RadialGradient(
                        0f,
                        0f,
                        100f,
                        intArrayOf(
                            0xFCF6E5CA.toInt(),
                            0xE8F6E5CA.toInt(),
                            0xBDF6E5CA.toInt(),
                            0x82F6E5CA.toInt(),
                            0x47F6E5CA.toInt(),
                            0x1CF6E5CA.toInt(),
                            0x05F6E5CA.toInt(),
                            0x00F6E5CA
                        ),
                        floatArrayOf(0.00f, 0.16f, 0.34f, 0.52f, 0.69f, 0.84f, 0.94f, 1.00f),
                        Shader.TileMode.CLAMP
                    )
                    val midBulbMatrix = Matrix()
                    val midBulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        shader = midBulbPlumeShader
                    }

                    val peachyCoreShader = RadialGradient(
                        0f,
                        0f,
                        100f,
                        intArrayOf(
                            0xFFF6E5CA.toInt(),
                            0xE6F6E5CA.toInt(),
                            0x9EF6E5CA.toInt(),
                            0x42F6E5CA.toInt(),
                            0x0CF6E5CA.toInt(),
                            0x00F6E5CA
                        ),
                        floatArrayOf(0.00f, 0.22f, 0.48f, 0.74f, 0.92f, 1.00f),
                        Shader.TileMode.CLAMP
                    )
                    val peachyCoreMatrix = Matrix()
                    val peachyCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        shader = peachyCoreShader
                    }

                    onDrawBehind {
                        val lampProgress = lampProgressState.value.coerceIn(0f, 1f)
                        val lampBreath = 1f
                        val paperFeedPx = animatedRollOffsetState.value

                        // Dynamic top edge of the physical paper sheet:
                        // When starting a new page (paperFeedPx == 0), gives ~3 lines (84dp) of paper space above the
                        // active typing line/slider, leaving all space above topLipEdgeY completely black (#000000),
                        // and moves the page upward 1:1 as we type on it!
                        val topLipEdgeY = (fixedActiveLineTopY - newPageTopMarginPx - paperFeedPx)
                            .coerceIn(0f, size.height)

                        // 0. COMPLETELY BLACK BACKGROUND ABOVE & AROUND THE PAPER SHEET
                        drawRect(
                            color = pureBlackBackdropColor,
                            topLeft = Offset.Zero,
                            size = size
                        )

                        dynamicPaperPath.reset()
                        dynamicPaperPath.moveTo(paperLeftX, size.height)
                        dynamicPaperPath.lineTo(paperLeftX, topLipEdgeY)
                        dynamicPaperPath.lineTo(paperRightX, topLipEdgeY)
                        dynamicPaperPath.lineTo(paperRightX, size.height)
                        dynamicPaperPath.close()

                        // A. MATTE E-INK WHITE PAPER BASE (Starts at topLipEdgeY and moves upward as typing progresses)
                        val baseEInkColor = lerp(crispWhitePaperColor, Color(0xFF4C4E54), lampProgress)

                        drawPath(
                            path = dynamicPaperPath,
                            color = baseEInkColor
                        )

                        clipPath(dynamicPaperPath) {
                            // B. RESTORED LAYERED BULB LIGHT & BLOOM EMERGING FROM THE SLIDER
                            if (lampProgress > 0.002f) {
                                val resolvedSliderX = animatedSliderXState.value.coerceIn(minCenterX, maxCenterX)
                                val currentRailCenterY = animatedSliderRailYState.value.coerceIn(minSliderRailCenterY, maxSliderRailCenterY)
                                val slitY = currentRailCenterY - (pillHeightPx / 2f)
                                val normalizedSlider = ((resolvedSliderX - minCenterX) / (maxCenterX - minCenterX).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                // Smooth ambient unlit-paper falloff across the visible page height
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.00f to Color(0xFF32343A).copy(alpha = 0.46f * lampProgress),
                                        0.36f to Color(0xFF46484E).copy(alpha = 0.24f * lampProgress),
                                        0.68f to Color(0xFF4C4E54).copy(alpha = 0.14f * lampProgress),
                                        1.00f to Color(0xFF3E4046).copy(alpha = 0.30f * lampProgress),
                                        startY = topLipEdgeY,
                                        endY = size.height
                                    ),
                                    topLeft = Offset(paperLeftX, topLipEdgeY),
                                    size = Size(paperWidth, (size.height - topLipEdgeY).coerceAtLeast(1f))
                                )

                                val upwardSweep = (1f - (1f - lampProgress) * (1f - lampProgress)).coerceIn(0f, 1f)
                                val slitIgnition = (lampProgress / 0.22f).coerceIn(0f, 1f)
                                val beamTiltDx = (normalizedSlider - 0.5f) * (paperWidth * 0.15f) * upwardSweep

                                val fullThrowHeight = (slitY + 80.dp.toPx()).coerceAtLeast(110.dp.toPx())
                                val currentThrowHeight = lerp(42.dp.toPx(), fullThrowHeight, upwardSweep)

                                // Layer 1: Wide outer bulb throw
                                val outerTuckBelowSlitPx = 18.dp.toPx()
                                val outerRadiusY = (currentThrowHeight * 0.66f).coerceAtLeast(24.dp.toPx())
                                val outerCenterY = (slitY + outerTuckBelowSlitPx) - outerRadiusY
                                val outerRadiusX = lerp(
                                    40.dp.toPx(),
                                    paperWidth * 0.98f,
                                    upwardSweep
                                )
                                val outerCenterX = resolvedSliderX + beamTiltDx * 0.65f
                                outerBulbMatrix.reset()
                                outerBulbMatrix.setScale(outerRadiusX / 100f, outerRadiusY / 100f)
                                outerBulbMatrix.postTranslate(outerCenterX, outerCenterY)
                                outerBulbThrowShader.setLocalMatrix(outerBulbMatrix)

                                // Layer 2: Mid bulb plume
                                val midTuckBelowSlitPx = 12.dp.toPx()
                                val midRadiusY = (currentThrowHeight * 0.45f).coerceAtLeast(18.dp.toPx())
                                val midCenterY = (slitY + midTuckBelowSlitPx) - midRadiusY
                                val midRadiusX = lerp(
                                    28.dp.toPx(),
                                    paperWidth * 0.66f,
                                    upwardSweep
                                )
                                val midCenterX = resolvedSliderX + beamTiltDx * 0.38f
                                midBulbMatrix.reset()
                                midBulbMatrix.setScale(midRadiusX / 100f, midRadiusY / 100f)
                                midBulbMatrix.postTranslate(midCenterX, midCenterY)
                                midBulbPlumeShader.setLocalMatrix(midBulbMatrix)

                                // Layer 3: Warm bulb core emerging immediately from the slider slit
                                val coreTuckBelowSlitPx = 6.dp.toPx()
                                val coreRadiusY = lerp(16.dp.toPx(), (currentThrowHeight * 0.24f).coerceAtLeast(22.dp.toPx()), upwardSweep)
                                val coreCenterY = (slitY + coreTuckBelowSlitPx) - coreRadiusY * 0.78f
                                val coreRadiusX = lerp(22.dp.toPx(), paperWidth * 0.36f, upwardSweep)
                                peachyCoreMatrix.reset()
                                peachyCoreMatrix.setScale(coreRadiusX / 100f, coreRadiusY / 100f)
                                peachyCoreMatrix.postTranslate(resolvedSliderX + beamTiltDx * 0.14f, coreCenterY)
                                peachyCoreShader.setLocalMatrix(peachyCoreMatrix)

                                val lightBottomY = (slitY + outerTuckBelowSlitPx + 8.dp.toPx()).coerceAtMost(size.height)
                                if (lightBottomY > topLipEdgeY) {
                                    drawIntoCanvas { canvas ->
                                        outerBulbPaint.alpha = (255f * 0.94f * slitIgnition * lampBreath).roundToInt().coerceIn(0, 255)
                                        canvas.nativeCanvas.drawRect(
                                            paperLeftX,
                                            topLipEdgeY,
                                            paperRightX,
                                            lightBottomY,
                                            outerBulbPaint
                                        )

                                        midBulbPaint.alpha = (255f * 0.72f * slitIgnition * lampBreath).roundToInt().coerceIn(0, 255)
                                        canvas.nativeCanvas.drawRect(
                                            paperLeftX,
                                            topLipEdgeY,
                                            paperRightX,
                                            lightBottomY,
                                            midBulbPaint
                                        )

                                        peachyCorePaint.alpha = (255f * 0.56f * slitIgnition).roundToInt().coerceIn(0, 255)
                                        canvas.nativeCanvas.drawRect(
                                            paperLeftX,
                                            topLipEdgeY,
                                            paperRightX,
                                            lightBottomY,
                                            peachyCorePaint
                                        )
                                    }
                                }

                                // Soft radial slit-origin bloom at the slider aperture
                                val slitOrigin = Offset(resolvedSliderX, slitY + 1.dp.toPx())
                                val slitOriginRadius = lerp(12.dp.toPx(), 24.dp.toPx(), upwardSweep)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        0.00f to Color(0xFFF6E5CA).copy(alpha = 0.34f * slitIgnition),
                                        0.48f to Color(0xFFF6E5CA).copy(alpha = 0.14f * slitIgnition),
                                        1.00f to Color.Transparent,
                                        center = slitOrigin,
                                        radius = slitOriginRadius
                                    ),
                                    radius = slitOriginRadius,
                                    center = slitOrigin
                                )
                            }

                            // C. AUTHENTIC E-INK & PAPER-WEAVE GRAIN OVERLAY (Moves upward 1:1 with the paper top edge & text)
                            val scrollTileOffsetY = -(paperFeedPx % tileSizePx)
                            grainMatrix.setTranslate(paperLeftX, scrollTileOffsetY)
                            grainShader.setLocalMatrix(grainMatrix)
                            grainPaint.alpha = (255f * (0.95f - 0.18f * lampProgress)).roundToInt().coerceIn(0, 255)

                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawRect(
                                    paperLeftX,
                                    topLipEdgeY,
                                    paperRightX,
                                    size.height,
                                    grainPaint
                                )
                            }

                            // Subtle physical edge shading along the left and right sides of the paper sheet
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.00f to Color.Black.copy(alpha = 0.15f),
                                    0.03f to Color.Black.copy(alpha = 0.04f),
                                    0.08f to Color.Transparent,
                                    0.92f to Color.Transparent,
                                    0.97f to Color.Black.copy(alpha = 0.04f),
                                    1.00f to Color.Black.copy(alpha = 0.15f),
                                    startX = paperLeftX,
                                    endX = paperRightX
                                ),
                                topLeft = Offset(paperLeftX, topLipEdgeY),
                                size = Size(paperWidth, (size.height - topLipEdgeY).coerceAtLeast(1f))
                            )

                            // Crisp physical top cut-edge highlight along topLipEdgeY when the paper edge is visible below the screen top
                            val pageEdgeRimColor = lerp(Color(0xFFDADCE2), Color(0xFF7C808A), lampProgress)
                            if (topLipEdgeY > 0.5f) {
                                drawLine(
                                    color = pageEdgeRimColor.copy(alpha = 0.85f),
                                    start = Offset(paperLeftX, topLipEdgeY),
                                    end = Offset(paperRightX, topLipEdgeY),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            // D. PHYSICAL SPACES IN BETWEEN THE 300-CHARACTER PAGES
                            // Appears strictly AFTER completing 300 characters, preserving the ~3-line blank paper margin
                            // above the new page's first typing line while the new sheet rolls smoothly up into place.
                            val drawPageIndices = layoutRef.breakdown.linePageIndices
                            val latestPageIndex = drawPageIndices.lastOrNull() ?: 0
                            val arrivalSheen = newPageArrivalSheenAnimatable.value
                            for (lineIdx in 1 until drawPageIndices.size) {
                                val currPage = drawPageIndices[lineIdx]
                                val prevPage = drawPageIndices[lineIdx - 1]
                                if (currPage > prevPage) {
                                    val newPageTopEdgeY = fixedActiveLineTopY +
                                        lineVerticalOffsetPx(lineIdx, drawPageIndices) -
                                        newPageTopMarginPx -
                                        paperFeedPx
                                    val gapTopY = newPageTopEdgeY - pageSpaceGapPx
                                    val gapBottomY = newPageTopEdgeY
                                    if (gapBottomY >= 0f && gapTopY <= size.height) {
                                        // Pure black background space between the two pages
                                        drawRect(
                                            color = pureBlackBackdropColor,
                                            topLeft = Offset(paperLeftX, gapTopY),
                                            size = Size(paperWidth, pageSpaceGapPx)
                                        )
                                        // Soft drop shadow cast by the upper page's bottom edge into the inter-page space
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0.00f to Color.Black.copy(alpha = 0.42f),
                                                0.45f to Color.Black.copy(alpha = 0.12f),
                                                1.00f to Color.Transparent,
                                                startY = gapTopY,
                                                endY = gapTopY + 10.dp.toPx()
                                            ),
                                            topLeft = Offset(paperLeftX, gapTopY),
                                            size = Size(paperWidth, 10.dp.toPx())
                                        )
                                        // Crisp bottom edge of the upper page & top edge of the new lower page
                                        drawLine(
                                            color = pageEdgeRimColor.copy(alpha = 0.78f),
                                            start = Offset(paperLeftX, gapTopY),
                                            end = Offset(paperRightX, gapTopY),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        drawLine(
                                            color = pageEdgeRimColor.copy(
                                                alpha = if (currPage == latestPageIndex) {
                                                    lerp(0.78f, 0.96f, arrivalSheen)
                                                } else {
                                                    0.78f
                                                }
                                            ),
                                            start = Offset(paperLeftX, gapBottomY),
                                            end = Offset(paperRightX, gapBottomY),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        // Soft, soothing paper sheen gliding across the top edge of the newly added page
                                        if (currPage == latestPageIndex && arrivalSheen > 0.005f) {
                                            val sheenHeightPx = 22.dp.toPx()
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    0.00f to Color.White.copy(
                                                        alpha = lerp(0.36f, 0.16f, lampProgress) * arrivalSheen
                                                    ),
                                                    0.55f to Color.White.copy(
                                                        alpha = lerp(0.12f, 0.05f, lampProgress) * arrivalSheen
                                                    ),
                                                    1.00f to Color.Transparent,
                                                    startY = gapBottomY,
                                                    endY = gapBottomY + sheenHeightPx
                                                ),
                                                topLeft = Offset(paperLeftX, gapBottomY),
                                                size = Size(paperWidth, sheenHeightPx)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // E. SLIGHTLY DARKEN AT THE TOP AT THE STATUS BAR (when the paper reaches the status bar area)
                        val statusBarDarkenHeightPx = 62.dp.toPx()
                        if (topLipEdgeY < statusBarDarkenHeightPx) {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.Black.copy(alpha = lerp(0.24f, 0.46f, lampProgress)),
                                    0.55f to Color.Black.copy(alpha = lerp(0.10f, 0.22f, lampProgress)),
                                    1.00f to Color.Transparent,
                                    startY = 0f,
                                    endY = statusBarDarkenHeightPx
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, statusBarDarkenHeightPx)
                            )
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                }
        ) {
            // 1. ZERO-RECOMPOSITION E-INK TEXT LAYER
            val activeLineTopInContainer = fixedActiveLineTopY - flatTopPaperY

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = flatTopPaperYDp)
                    .clipToBounds()
                    .padding(horizontal = horizontalTextPadDp)
            ) {
                if (textFieldValue.text.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .offset { IntOffset(x = 0, y = activeLineTopInContainer.roundToInt()) },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = stringResource(R.string.placeholder_body),
                            fontFamily = UnderwoodTypewriterFontFamily,
                            fontSize = 19.sp,
                            lineHeight = 28.sp,
                            letterSpacing = 0.8.sp,
                            color = resolvedInkColor.copy(alpha = 0.40f)
                        )
                    }
                } else {
                    visualLines.forEachIndexed { lineIdx, lineText ->
                        if (abs(lineIdx - currentVisualLine) <= 36) {
                            key(lineIdx) {
                                val currentPageIdx = linePageIndices.getOrElse(lineIdx) { 0 }
                                val prevPageIdx = if (lineIdx > 0) linePageIndices.getOrElse(lineIdx - 1) { 0 } else 0

                                // Render the space divider inside the black inter-page gap directly above the new page's top paper margin
                                if (lineIdx > 0 && currentPageIdx > prevPageIdx) {
                                    PageSpaceSheetDivider(
                                        pageNumber = currentPageIdx + 1,
                                        isDarkMode = isDarkMode,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(pageSpaceGapDp)
                                            .graphicsLayer {
                                                translationY = activeLineTopInContainer +
                                                    lineVerticalOffsetPx(lineIdx, linePageIndices) -
                                                    newPageTopMarginPx -
                                                    pageSpaceGapPx -
                                                    animatedRollOffsetState.value
                                            }
                                    )
                                }

                                val segStart = lineStartOffsets.getOrElse(lineIdx) { 0 }
                                val segEnd = lineEndOffsets.getOrElse(lineIdx) { segStart }

                                // Fast-path single-color lines (skip AnnotatedString allocation completely!) & memoize mixed-color lines
                                var uniformInk: RibbonInkColor? = null
                                var hasMixedInk = false
                                var lineColorHash = 17
                                if (lineText.isNotEmpty()) {
                                    val firstInk = charInkColors.getOrElse(segStart) { ribbonColor }
                                    uniformInk = firstInk
                                    for (cIdx in 0 until lineText.length) {
                                        val ink = charInkColors.getOrElse(segStart + cIdx) { ribbonColor }
                                        lineColorHash = 31 * lineColorHash + ink.ordinal
                                        if (ink != firstInk) {
                                            hasMixedInk = true
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .graphicsLayer {
                                            translationY = activeLineTopInContainer +
                                                lineVerticalOffsetPx(lineIdx, linePageIndices) -
                                                animatedRollOffsetState.value
                                        }
                                        .drawWithContent {
                                            val liveSelection = latestTextFieldValue.selection
                                            val selMin = liveSelection.min
                                            val selMax = liveSelection.max
                                            val visibleLen = lineText.length
                                            val effectiveEnd = maxOf(segEnd, segStart + visibleLen)
                                            if (!liveSelection.collapsed && selMax > segStart && selMin < effectiveEnd) {
                                                val textLen = latestTextFieldValue.text.length
                                                val safeSegStart = segStart.coerceIn(0, textLen)
                                                val clampedVisibleLen = visibleLen.coerceAtMost((textLen - safeSegStart).coerceAtLeast(0))
                                                val localStart = (selMin - safeSegStart).coerceIn(0, clampedVisibleLen)
                                                val localEnd = (selMax - safeSegStart).coerceIn(localStart, clampedVisibleLen)

                                                val (selLeft, selRight) = if (clampedVisibleLen > 0 && localEnd > localStart) {
                                                    val leftEdge = measurePrefixWidthPx(lineText.substring(0, localStart))
                                                    val rightEdge = measurePrefixWidthPx(lineText.substring(0, localEnd))
                                                        .coerceAtLeast(leftEdge + 6.dp.toPx())
                                                    leftEdge to rightEdge
                                                } else {
                                                    0f to 8.dp.toPx()
                                                }

                                                val highlightWidth = (selRight - selLeft)
                                                    .coerceIn(6.dp.toPx(), (size.width - selLeft).coerceAtLeast(6.dp.toPx()))
                                                val highlightTopLeft = Offset(selLeft, 1.5.dp.toPx())
                                                val highlightSize = Size(highlightWidth, size.height - 3.dp.toPx())
                                                val highlightCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                                                drawRoundRect(
                                                    color = if (isDarkMode) {
                                                        AmberLampCore.copy(alpha = 0.36f)
                                                    } else {
                                                        Color(0xFFE2B857).copy(alpha = 0.48f)
                                                    },
                                                    topLeft = highlightTopLeft,
                                                    size = highlightSize,
                                                    cornerRadius = highlightCorner
                                                )
                                                drawRoundRect(
                                                    color = if (isDarkMode) {
                                                        AmberLampCore.copy(alpha = 0.68f)
                                                    } else {
                                                        Color(0xFFB58624).copy(alpha = 0.62f)
                                                    },
                                                    topLeft = highlightTopLeft,
                                                    size = highlightSize,
                                                    cornerRadius = highlightCorner,
                                                    style = Stroke(width = 1.dp.toPx())
                                                )
                                            }
                                            drawContent()
                                        },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (!hasMixedInk) {
                                        Text(
                                            text = lineText,
                                            fontFamily = UnderwoodTypewriterFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 19.sp,
                                            lineHeight = 28.sp,
                                            letterSpacing = 0.8.sp,
                                            softWrap = false,
                                            maxLines = 1,
                                            color = resolveComposeInkColor(uniformInk ?: ribbonColor)
                                        )
                                    } else {
                                        val coloredLineText = remember(lineText, segStart, lineColorHash, ribbonColor) {
                                            buildAnnotatedString {
                                                var runStart = 0
                                                while (runStart < lineText.length) {
                                                    val charInk = charInkColors.getOrElse(segStart + runStart) { ribbonColor }
                                                    var runEnd = runStart + 1
                                                    while (runEnd < lineText.length &&
                                                        charInkColors.getOrElse(segStart + runEnd) { ribbonColor } == charInk
                                                    ) {
                                                        runEnd++
                                                    }
                                                    withStyle(SpanStyle(color = resolveComposeInkColor(charInk))) {
                                                        append(lineText.substring(runStart, runEnd))
                                                    }
                                                    runStart = runEnd
                                                }
                                            }
                                        }
                                        Text(
                                            text = coloredLineText,
                                            fontFamily = UnderwoodTypewriterFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 19.sp,
                                            lineHeight = 28.sp,
                                            letterSpacing = 0.8.sp,
                                            softWrap = false,
                                            maxLines = 1,
                                            color = resolvedInkColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. HIDDEN INPUT CAPTURE SUPPORTING EDITING AT ANY CURSOR POSITION
                // Provide transparent TextSelectionColors and 0f alpha so selecting text never draws a colored selection bar at the phone status bar
                val transparentSelectionColors = remember {
                    TextSelectionColors(
                        handleColor = Color.Transparent,
                        backgroundColor = Color.Transparent
                    )
                }
                CompositionLocalProvider(LocalTextSelectionColors provides transparentSelectionColors) {
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { incoming ->
                            onTextChanged(incoming)
                        },
                        onTextLayout = { layoutResult ->
                            lastTextLayoutResult = layoutResult
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = true,
                            keyboardType = KeyboardType.Text
                        ),
                        textStyle = TextStyle(
                            fontFamily = UnderwoodTypewriterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 19.sp,
                            lineHeight = 28.sp,
                            letterSpacing = 0.8.sp,
                            color = Color.Transparent
                        ),
                        cursorBrush = SolidColor(Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .graphicsLayer { alpha = 0f }
                            .focusRequester(focusRequester)
                            .testTag("typewriter_paper_input")
                    )
                }
            }

            // 3. ZERO-RECOMPOSITION ACTIVE TYPING POINTER & DRAGGABLE TEXT SELECTION HANDLES
            fun resolveScreenAnchorForOffset(rawOffset: Int, isStartHandle: Boolean): Offset? {
                val textLen = latestTextFieldValue.text.length
                val liveBreakdown = layoutRef.breakdown
                val liveStarts = liveBreakdown.lineStartOffsets
                val liveEnds = liveBreakdown.lineEndOffsets
                val liveVisualLines = liveBreakdown.visualLines
                val livePageIndices = liveBreakdown.linePageIndices
                if (textLen <= 0 || liveStarts.isEmpty()) return null
                val safeOffset = rawOffset.coerceIn(0, textLen)

                var matchedVisualLine = liveStarts.lastIndex
                for (idx in liveStarts.indices) {
                    val s = liveStarts[idx]
                    val e = liveEnds.getOrElse(idx) { s }
                    if (s == e && safeOffset == s) {
                        matchedVisualLine = idx
                        break
                    }
                    if (isStartHandle) {
                        if (safeOffset in s until e) {
                            matchedVisualLine = idx
                            break
                        } else if (safeOffset == e && (idx == liveStarts.lastIndex || liveStarts[idx + 1] > e)) {
                            matchedVisualLine = idx
                            break
                        }
                    } else {
                        if (safeOffset > s && safeOffset <= e) {
                            matchedVisualLine = idx
                            break
                        } else if (safeOffset == s && idx == 0) {
                            matchedVisualLine = 0
                            break
                        }
                    }
                }

                val xInLine = resolveXInVisualLinePx(
                    visualLineIdx = matchedVisualLine,
                    rawCharOffset = safeOffset,
                    starts = liveStarts,
                    linesList = liveVisualLines,
                    totalTextLen = textLen
                )
                val xOnScreen = (horizontalPaperPadPx + xInLine)
                    .coerceIn(horizontalPaperPadPx, screenWidthPx - horizontalPaperPadPx)
                val lineTopY = flatTopPaperY +
                    activeLineTopInContainer +
                    lineVerticalOffsetPx(matchedVisualLine, livePageIndices) -
                    animatedRollOffsetState.value
                val lineBottomY = lineTopY + exactLineHeightPx
                return Offset(xOnScreen, lineBottomY)
            }

            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val minVisibleY = 0f
                val liveSelection = latestTextFieldValue.selection
                if (liveSelection.collapsed) {
                    val blinkerGapPx = if (cursorXInTextPx > 0f) 1.5.dp.toPx() else 0f
                    val pointerX = (horizontalPaperPadPx + cursorXInTextPx + blinkerGapPx)
                        .coerceIn(horizontalPaperPadPx, size.width - horizontalPaperPadPx)
                    val activeLineScrollDelta = animatedRollOffsetState.value - lineVerticalOffsetPx(currentVisualLine)
                    val pointerTopY = fixedActiveLineTopY + 4.dp.toPx() - activeLineScrollDelta
                    val pointerBottomY = fixedActiveLineBottomY - 3.dp.toPx() - activeLineScrollDelta

                    if (pointerBottomY >= minVisibleY && pointerTopY <= size.height) {
                        drawLine(
                            color = resolvedInkColor.copy(alpha = pointerPulseAlphaState.value),
                            start = Offset(pointerX, pointerTopY.coerceAtLeast(minVisibleY)),
                            end = Offset(pointerX, pointerBottomY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    // Draw Start & End Selection Handles so the user can visually grab and drag either end of the selected text portion
                    val handleColor = if (isDarkMode) AmberLampCore else Color(0xFFB58624)
                    val handleBorderColor = if (isDarkMode) Color(0xFF14171D) else EInkInkCharcoal
                    val handleKnobRadiusPx = 7.5.dp.toPx()
                    val handleStemDropPx = 8.dp.toPx()
                    val startAnchor = resolveScreenAnchorForOffset(liveSelection.min, isStartHandle = true)
                    val endAnchor = resolveScreenAnchorForOffset(liveSelection.max, isStartHandle = false)

                    if (startAnchor != null && startAnchor.y >= minVisibleY && startAnchor.y - exactLineHeightPx <= size.height) {
                        val barTopY = (startAnchor.y - exactLineHeightPx + 1.5.dp.toPx()).coerceAtLeast(minVisibleY)
                        val barBottomY = startAnchor.y - 1.5.dp.toPx()
                        val knobCenter = Offset(startAnchor.x - 4.dp.toPx(), barBottomY + handleStemDropPx)
                        drawLine(
                            color = handleColor,
                            start = Offset(startAnchor.x, barTopY),
                            end = Offset(startAnchor.x, barBottomY + 2.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = handleColor,
                            start = Offset(startAnchor.x, barBottomY + 1.dp.toPx()),
                            end = knobCenter,
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = handleColor,
                            radius = handleKnobRadiusPx,
                            center = knobCenter
                        )
                        drawCircle(
                            color = handleBorderColor.copy(alpha = 0.55f),
                            radius = handleKnobRadiusPx,
                            center = knobCenter,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 2.4.dp.toPx(),
                            center = knobCenter
                        )
                    }

                    if (endAnchor != null && endAnchor.y >= minVisibleY && endAnchor.y - exactLineHeightPx <= size.height) {
                        val barTopY = (endAnchor.y - exactLineHeightPx + 1.5.dp.toPx()).coerceAtLeast(minVisibleY)
                        val barBottomY = endAnchor.y - 1.5.dp.toPx()
                        val knobCenter = Offset(endAnchor.x + 4.dp.toPx(), barBottomY + handleStemDropPx)
                        drawLine(
                            color = handleColor,
                            start = Offset(endAnchor.x, barTopY),
                            end = Offset(endAnchor.x, barBottomY + 2.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = handleColor,
                            start = Offset(endAnchor.x, barBottomY + 1.dp.toPx()),
                            end = knobCenter,
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = handleColor,
                            radius = handleKnobRadiusPx,
                            center = knobCenter
                        )
                        drawCircle(
                            color = handleBorderColor.copy(alpha = 0.55f),
                            radius = handleKnobRadiusPx,
                            center = knobCenter,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 2.4.dp.toPx(),
                            center = knobCenter
                        )
                    }
                }
            }

            // 4. STATIONARY 2D SLIDER DRAG, SELECTION HANDLE DRAG, TAP-TO-POSITION-BLINKER & HOLD-PRESS RANGE SELECTION LAYER
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(minCenterX, maxCenterX, minSliderRailCenterY, maxSliderRailCenterY) {
                        val hitPadPx = 20.dp.toPx()
                        val handleHitRadiusPx = 32.dp.toPx()
                        val ratchetSoundStepPx = 14.dp.toPx()
                        val minPersistDisplacementPx = 10.dp.toPx()
                        val touchSlopPx = 18.dp.toPx()
                        val longPressTimeoutMs = 420L

                        fun resolveVisualLineAtTouchY(touchY: Float): Pair<Int, Float> {
                            val currentRoll = animatedRollOffsetState.value
                            val liveBreakdown = layoutRef.breakdown
                            val liveVisualLines = liveBreakdown.visualLines
                            val livePageIndices = liveBreakdown.linePageIndices
                            var bestVisualIdx = 0
                            var bestDistY = Float.MAX_VALUE
                            var lastLineBottomScreenY = flatTopPaperY

                            for (vIdx in liveVisualLines.indices) {
                                val displayY = activeLineTopInContainer + lineVerticalOffsetPx(vIdx, livePageIndices) - currentRoll
                                val lineTopScreenY = flatTopPaperY + displayY
                                val lineBottomScreenY = lineTopScreenY + exactLineHeightPx
                                val lineCenterScreenY = lineTopScreenY + exactLineHeightPx * 0.5f
                                if (vIdx == liveVisualLines.lastIndex) {
                                    lastLineBottomScreenY = lineBottomScreenY
                                }
                                val distY = abs(touchY - lineCenterScreenY)
                                if (distY < bestDistY) {
                                    bestDistY = distY
                                    bestVisualIdx = vIdx
                                }
                            }
                            return bestVisualIdx to lastLineBottomScreenY
                        }

                        fun resolveCharOffsetAtTouch(touchPos: Offset, forWordProbe: Boolean = false): Int {
                            val currentText = latestTextFieldValue.text
                            val liveBreakdown = layoutRef.breakdown
                            val liveVisualLines = liveBreakdown.visualLines
                            val liveStarts = liveBreakdown.lineStartOffsets
                            if (currentText.isEmpty() || liveVisualLines.isEmpty()) return 0

                            val (bestVisualIdx, lastLineBottomScreenY) = resolveVisualLineAtTouchY(touchPos.y)
                            if (!forWordProbe && touchPos.y > lastLineBottomScreenY + exactLineHeightPx * 0.65f) {
                                return currentText.length
                            }

                            val segStart = liveStarts.getOrElse(bestVisualIdx) { 0 }.coerceIn(0, currentText.length)
                            val lineStr = liveVisualLines.getOrElse(bestVisualIdx) { "" }
                            val visibleLen = lineStr.length.coerceAtMost((currentText.length - segStart).coerceAtLeast(0))
                            if (visibleLen <= 0) return segStart

                            val touchXInLine = touchPos.x - horizontalPaperPadPx
                            if (touchXInLine <= 0f) return segStart

                            val lineLayout = textMeasurer.measure(
                                text = lineStr + "I",
                                style = typewriterLineTextStyle,
                                softWrap = false,
                                maxLines = 1
                            )
                            for (k in 0 until visibleLen) {
                                val charLeft = lineLayout.getBoundingBox(k).left
                                val charRight = lineLayout.getBoundingBox(k + 1).left
                                if (forWordProbe) {
                                    if (touchXInLine <= charRight) {
                                        return segStart + k
                                    }
                                } else {
                                    val charMid = (charLeft + charRight) * 0.5f
                                    if (touchXInLine < charMid) {
                                        return segStart + k
                                    }
                                }
                            }
                            return if (forWordProbe) {
                                (segStart + visibleLen - 1).coerceAtLeast(segStart)
                            } else {
                                (segStart + visibleLen).coerceIn(segStart, currentText.length)
                            }
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val currentSliderX = animatedSliderXState.value.coerceIn(minCenterX, maxCenterX)
                            val currentRailY = animatedSliderRailYState.value.coerceIn(minSliderRailCenterY, maxSliderRailCenterY)

                            val inSliderX = down.position.x in (currentSliderX - pillWidthPx / 2f - hitPadPx)..(currentSliderX + pillWidthPx / 2f + hitPadPx)
                            val inSliderY = down.position.y in (currentRailY - pillHeightPx / 2f - hitPadPx)..(currentRailY + pillHeightPx / 2f + hitPadPx)

                            // Check if user grabbed either the Start or End Selection Handle when text is selected
                            val liveSelectionAtDown = latestTextFieldValue.selection
                            var draggingSelectionHandle = 0 // 1 = dragging start handle, 2 = dragging end handle
                            if (!inSliderX || !inSliderY) {
                                if (!liveSelectionAtDown.collapsed) {
                                    val startAnchor = resolveScreenAnchorForOffset(liveSelectionAtDown.min, isStartHandle = true)
                                    val endAnchor = resolveScreenAnchorForOffset(liveSelectionAtDown.max, isStartHandle = false)
                                    val startHandlePos = startAnchor?.let { Offset(it.x - 4.dp.toPx(), it.y + 6.5.dp.toPx()) }
                                    val endHandlePos = endAnchor?.let { Offset(it.x + 4.dp.toPx(), it.y + 6.5.dp.toPx()) }
                                    val startDist = startHandlePos?.let { hypot(down.position.x - it.x, down.position.y - it.y) } ?: Float.MAX_VALUE
                                    val endDist = endHandlePos?.let { hypot(down.position.x - it.x, down.position.y - it.y) } ?: Float.MAX_VALUE

                                    if (startDist <= handleHitRadiusPx || endDist <= handleHitRadiusPx) {
                                        draggingSelectionHandle = if (startDist <= endDist) 1 else 2
                                    }
                                }
                            }

                            if (draggingSelectionHandle != 0) {
                                // User is dragging the Start or End Selection Handle to select the exact text portion!
                                val pointerId = down.id
                                val fixedPartnerOffset = if (draggingSelectionHandle == 1) {
                                    liveSelectionAtDown.max
                                } else {
                                    liveSelectionAtDown.min
                                }
                                down.consume()
                                showBlinkerOptionsMenu = true

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    change.consume()
                                    val currentText = latestTextFieldValue.text
                                    if (currentText.isNotEmpty()) {
                                        // Offset touch Y slightly upward so dragging the knob below the line maps to the text line above it
                                        val probePoint = Offset(change.position.x, change.position.y - exactLineHeightPx * 0.45f)
                                        val draggedOffset = resolveCharOffsetAtTouch(probePoint, forWordProbe = false)
                                        val newMin = minOf(fixedPartnerOffset, draggedOffset).coerceIn(0, currentText.length)
                                        val newMax = maxOf(fixedPartnerOffset, draggedOffset).coerceIn(newMin, currentText.length)
                                        latestOnTextChanged(
                                            latestTextFieldValue.copy(
                                                text = currentText,
                                                selection = TextRange(newMin, newMax)
                                            )
                                        )
                                    }
                                }
                            } else if (inSliderX && inSliderY) {
                                // User grabbed the carriage slider!
                                val pointerId = down.id
                                val grabOffsetX = currentSliderX - down.position.x
                                val grabOffsetY = currentRailY - down.position.y
                                var lastSoundX = currentSliderX
                                var lastSoundY = currentRailY
                                val startX = currentSliderX
                                val startY = currentRailY
                                var maxMovedDist = 0f

                                down.consume()
                                showBlinkerOptionsMenu = false
                                keyboardController?.hide()
                                displacedSliderX = currentSliderX
                                displacedSliderRailY = currentRailY
                                isSliderActivelyHeld = true
                                isSliderDisplaced = true
                                onSliderScrubbed(0.5f)

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        val newX = (change.position.x + grabOffsetX).coerceIn(minCenterX, maxCenterX)
                                        val newY = (change.position.y + grabOffsetY).coerceIn(minSliderRailCenterY, maxSliderRailCenterY)
                                        change.consume()

                                        displacedSliderX = newX
                                        displacedSliderRailY = newY

                                        val distFromStart = hypot(newX - startX, newY - startY)
                                        if (distFromStart > maxMovedDist) {
                                            maxMovedDist = distFromStart
                                        }

                                        val stepDist = hypot(newX - lastSoundX, newY - lastSoundY)
                                        if (stepDist >= ratchetSoundStepPx) {
                                            lastSoundX = newX
                                            lastSoundY = newY
                                            onSliderScrubbed(
                                                ((newX - minCenterX) / (maxCenterX - minCenterX).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                            )
                                        }
                                    }
                                } finally {
                                    isSliderActivelyHeld = false
                                    val displacementFromHome = hypot(
                                        displacedSliderX - typingCursorSliderX,
                                        displacedSliderRailY - fixedSliderRailCenterY
                                    )
                                    if (maxMovedDist < minPersistDisplacementPx && displacementFromHome < minPersistDisplacementPx) {
                                        isSliderDisplaced = false
                                    }
                                }
                            } else {
                                // User touched or held press on the blinker / text / paper area!
                                val pointerId = down.id
                                val downPos = down.position
                                var isStationaryTouch = true

                                val releasedBeforeLongPress = withTimeoutOrNull(longPressTimeoutMs) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > touchSlopPx) {
                                            isStationaryTouch = false
                                            break
                                        }
                                        if (!change.pressed) {
                                            break
                                        }
                                    }
                                    true
                                }

                                if (releasedBeforeLongPress == null && isStationaryTouch) {
                                    // Hold-press on the paper/text:
                                    // - If there is text on the page, select the touched word and show Cut | Copy | (Paste if copied/cut)
                                    // - If the page has no text in the sheet AND text was previously cut/copied, show Paste ONLY!
                                    val currentText = latestTextFieldValue.text
                                    if (currentText.isNotBlank() && layoutRef.breakdown.visualLines.isNotEmpty()) {
                                        val probedCharOffset = resolveCharOffsetAtTouch(downPos, forWordProbe = true)
                                        val anchorWordRange = findWordRangeAtCursor(currentText, probedCharOffset)
                                        latestOnTextChanged(
                                            latestTextFieldValue.copy(
                                                text = currentText,
                                                selection = anchorWordRange
                                            )
                                        )

                                        // Move the slider to the bottom when holding press on any text!
                                        isSliderActivelyHeld = false
                                        displacedSliderX = animatedSliderXState.value.coerceIn(minCenterX, maxCenterX)
                                        displacedSliderRailY = maxSliderRailCenterY
                                        isSliderDisplaced = true
                                        onSliderScrubbed(0.5f)
                                        keyboardController?.hide()

                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        showBlinkerOptionsMenu = true
                                        try {
                                            focusRequester.requestFocus()
                                        } catch (_: Exception) {
                                        }

                                        // While still holding after long-press, dragging expands the selected text portion live!
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > 6.dp.toPx()) {
                                                change.consume()
                                                val liveText = latestTextFieldValue.text
                                                if (liveText.isNotEmpty()) {
                                                    val dragOffset = resolveCharOffsetAtTouch(change.position, forWordProbe = false)
                                                    val rangeStart = minOf(anchorWordRange.min, dragOffset).coerceIn(0, liveText.length)
                                                    val rangeEnd = maxOf(anchorWordRange.max, dragOffset).coerceIn(rangeStart, liveText.length)
                                                    latestOnTextChanged(
                                                        latestTextFieldValue.copy(
                                                            text = liveText,
                                                            selection = TextRange(rangeStart, rangeEnd)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    } else if (currentText.isBlank() && copiedOrCutTextFromField.isNotEmpty()) {
                                        // Page has no text in the sheet, but text was cut/copied — show Paste option only!
                                        isSliderActivelyHeld = false
                                        displacedSliderX = animatedSliderXState.value.coerceIn(minCenterX, maxCenterX)
                                        displacedSliderRailY = maxSliderRailCenterY
                                        isSliderDisplaced = true
                                        onSliderScrubbed(0.5f)
                                        keyboardController?.hide()

                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        showBlinkerOptionsMenu = true
                                        try {
                                            focusRequester.requestFocus()
                                        } catch (_: Exception) {
                                        }
                                    } else {
                                        showBlinkerOptionsMenu = false
                                    }
                                } else if (releasedBeforeLongPress == true && isStationaryTouch) {
                                    // Quick tap on the paper -> move blinker, clear selection, close hold-press menu & return slider to typing line
                                    showBlinkerOptionsMenu = false
                                    val currentText = latestTextFieldValue.text
                                    if (currentText.isNotEmpty() && layoutRef.breakdown.visualLines.isNotEmpty()) {
                                        val targetCharOffset = resolveCharOffsetAtTouch(downPos, forWordProbe = false)
                                        latestOnTextChanged(
                                            latestTextFieldValue.copy(
                                                text = currentText,
                                                selection = TextRange(targetCharOffset)
                                            )
                                        )
                                    }

                                    manualScrollDeltaPx = 0f
                                    if (isSliderDisplaced || isSliderActivelyHeld) {
                                        isSliderActivelyHeld = false
                                        isSliderDisplaced = false
                                        onSliderScrubbed(-1f)
                                    }
                                    try {
                                        focusRequester.requestFocus()
                                    } catch (_: Exception) {
                                    }
                                    keyboardController?.show()
                                }
                            }
                        }
                    }
            )

            // 5. CARRIAGE SLIDER WITH FLOATING SHADOWS, MACHINED ENDS & 2D MOVEMENT (Sub-pixel GPU translation)
            CarriageSliderWithLamp(
                sliderXProvider = { animatedSliderXState.value },
                lampProgressProvider = { lampProgressState.value },
                isSliderHeld = isSliderActivelyHeld || isSliderDisplaced,
                restHammerHeightPx = restHammerHeightPx,
                strikePeakHeightPx = strikePeakHeightPx,
                canvasTopHeadroomPx = sliderCanvasTopHeadroomPx,
                keyStrikeSeq = keyStrikeSeq,
                isWordStrike = isWordStrike,
                modifier = Modifier.graphicsLayer {
                    translationY = animatedSliderRailYState.value - (pillHeightPx / 2f) - sliderCanvasTopHeadroomPx
                }
            )

            // 5B. BLINKER HOLD-PRESS OPTIONS BAR (Cut | Copy | Paste, or Paste only when text is cut and page has no text)
            val selectionAnchorY = if (!textFieldValue.selection.collapsed) {
                resolveScreenAnchorForOffset(textFieldValue.selection.min, isStartHandle = true)?.y ?: fixedActiveLineBottomY
            } else {
                fixedActiveLineBottomY
            }
            val selectionLineTopY = selectionAnchorY - exactLineHeightPx
            val preferredMenuY = selectionLineTopY - with(density) { 48.dp.toPx() }
            val blinkerMenuTopY = if (preferredMenuY >= with(density) { 52.dp.toPx() }) {
                preferredMenuY
            } else {
                (selectionAnchorY + with(density) { 22.dp.toPx() })
                    .coerceAtMost(screenHeightPx - with(density) { 150.dp.toPx() })
            }
            BlinkerHoldPressOptionsBar(
                visible = showBlinkerOptionsMenu && (textFieldValue.text.isNotBlank() || copiedOrCutTextFromField.isNotEmpty()),
                textFieldValue = textFieldValue,
                copiedOrCutTextFromField = copiedOrCutTextFromField,
                onUpdateCopiedOrCutText = { copiedOrCutTextFromField = it },
                context = context,
                onTextChanged = onTextChanged,
                onDismiss = {
                    showBlinkerOptionsMenu = false
                    if (isSliderDisplaced && !isSliderActivelyHeld) {
                        isSliderDisplaced = false
                        onSliderScrubbed(-1f)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        IntOffset(x = 0, y = blinkerMenuTopY.roundToInt())
                    }
            )
        }

        // 6. TOP-RIGHT WORD COUNTER WITH SOFT RADIAL DARK VIGNETTE GLOW
        val counterThresholdY = with(density) { 48.dp.toPx() }
        val isPaperBehindCounter = (fixedActiveLineTopY - newPageTopMarginPx - targetRollOffsetPx) <= counterThresholdY

        PaperTransparentTopRightCounter(
            charCount = charCount,
            maxCharLimit = maxCharLimit,
            isDarkMode = isDarkMode,
            isPaperBehindCounter = isPaperBehindCounter,
            modifier = Modifier.align(Alignment.TopEnd)
        )

        // 7. FROSTED FLOATING '<' BUTTON & SLIDING CAPSULE BAR NEAR THE SLIDER BAR (Moves with slider bar movement!)
        val capsuleGapBelowSliderPx = with(density) { 18.dp.toPx() }
        val minCapsuleY = with(density) { 78.dp.toPx() }
        val maxCapsuleY = (screenHeightPx - with(density) { 64.dp.toPx() }).coerceAtLeast(minCapsuleY)

        PaperBottomFloatingHud(
            isCapsuleOpen = isCapsuleOpen,
            onToggleCapsule = { isCapsuleOpen = !isCapsuleOpen },
            ribbonColor = ribbonColor,
            isDarkMode = isDarkMode,
            isSoundEnabled = isSoundEnabled,
            isVibrationEnabled = isVibrationEnabled,
            lampProgressState = lampProgressState,
            onHomeClicked = onHomeClicked,
            onCycleRibbonColor = onCycleRibbonColor,
            onToggleSound = onToggleSound,
            onToggleVibration = onToggleVibration,
            onToggleDarkMode = onToggleDarkMode,
            onShareClicked = onShareClicked,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset {
                    val dynamicCapsuleTopY = (animatedSliderRailYState.value + (pillHeightPx / 2f) + capsuleGapBelowSliderPx)
                        .coerceIn(minCapsuleY, maxCapsuleY)
                    IntOffset(x = 0, y = dynamicCapsuleTopY.roundToInt())
                }
        )
    }
}

@Composable
private fun PaperTransparentTopRightCounter(
    charCount: Int,
    maxCharLimit: Int,
    isDarkMode: Boolean,
    isPaperBehindCounter: Boolean,
    modifier: Modifier = Modifier
) {
    // Crisp high-contrast ink paired with a seamless, corner-anchored atmospheric shade
    val counterColor by animateColorAsState(
        targetValue = if (isDarkMode) AmberLampCore else EInkPaperLight,
        animationSpec = tween(durationMillis = 420, easing = SilkyMotionEasing),
        label = "top_right_counter_color"
    )

    // Gently fades in only when paper rolls behind the top-right corner; completely invisible on pure black backdrop
    val cornerShadeAlpha by animateFloatAsState(
        targetValue = when {
            isPaperBehindCounter && isDarkMode -> 0.72f
            isPaperBehindCounter -> 0.66f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 520, easing = SilkyMotionEasing),
        label = "top_right_counter_vignette_alpha"
    )

    val alignedCounterTextStyle = remember {
        TextStyle(
            fontFamily = UnderwoodTypewriterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 14.sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.28f),
                offset = Offset(0f, 1f),
                blurRadius = 8f
            ),
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    Box(
        modifier = modifier
            .background(Color.Transparent)
            .padding(top = 42.dp, end = 24.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = "$charCount/$maxCharLimit",
            style = alignedCounterTextStyle,
            textDecoration = TextDecoration.Underline,
            color = counterColor,
            modifier = Modifier
                .drawBehind {
                    if (cornerShadeAlpha > 0.004f) {
                        // Anchored gently past the top-right corner with a wide multi-stop Gaussian falloff
                        // so the dark shade melts seamlessly from the screen edge with zero visible oval boundary
                        val cornerCenter = Offset(
                            x = size.width + 18.dp.toPx(),
                            y = -18.dp.toPx()
                        )
                        val radiusX = size.width + 145.dp.toPx()
                        val radiusY = size.height + 104.dp.toPx()
                        scale(scaleX = 1f, scaleY = radiusY / radiusX, pivot = cornerCenter) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color.Black.copy(alpha = cornerShadeAlpha),
                                    0.20f to Color.Black.copy(alpha = cornerShadeAlpha * 0.88f),
                                    0.38f to Color.Black.copy(alpha = cornerShadeAlpha * 0.64f),
                                    0.56f to Color.Black.copy(alpha = cornerShadeAlpha * 0.34f),
                                    0.72f to Color.Black.copy(alpha = cornerShadeAlpha * 0.14f),
                                    0.86f to Color.Black.copy(alpha = cornerShadeAlpha * 0.04f),
                                    1.00f to Color.Transparent,
                                    center = cornerCenter,
                                    radius = radiusX
                                ),
                                radius = radiusX,
                                center = cornerCenter
                            )
                        }
                    }
                }
                .padding(horizontal = 2.dp)
                .testTag("word_count_top_right")
        )
    }
}

private fun findWordRangeAtCursor(text: String, rawOffset: Int): TextRange {
    if (text.isEmpty()) return TextRange(0, 0)
    val safeOffset = rawOffset.coerceIn(0, text.length)
    var probe = when {
        safeOffset < text.length && !text[safeOffset].isWhitespace() -> safeOffset
        safeOffset > 0 && !text[safeOffset - 1].isWhitespace() -> safeOffset - 1
        else -> -1
    }
    if (probe == -1) {
        // Search nearest word on the same line
        var left = safeOffset - 1
        var right = safeOffset
        while (left >= 0 || right < text.length) {
            if (right < text.length && text[right] != '\n' && !text[right].isWhitespace()) {
                probe = right
                break
            }
            if (left >= 0 && text[left] != '\n' && !text[left].isWhitespace()) {
                probe = left
                break
            }
            if (right < text.length && text[right] != '\n') right++ else right = text.length
            if (left >= 0 && text[left] != '\n') left-- else left = -1
        }
    }
    if (probe == -1) return TextRange(0, text.length)

    var start = probe
    while (start > 0 && !text[start - 1].isWhitespace()) {
        start--
    }
    var end = probe + 1
    while (end < text.length && !text[end].isWhitespace()) {
        end++
    }
    return TextRange(start, end)
}

@Composable
private fun BlinkerHoldPressOptionsBar(
    visible: Boolean,
    textFieldValue: TextFieldValue,
    copiedOrCutTextFromField: String,
    onUpdateCopiedOrCutText: (String) -> Unit,
    context: Context,
    onTextChanged: (TextFieldValue) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 180, easing = SilkyMotionEasing)) +
            expandHorizontally(
                expandFrom = Alignment.CenterHorizontally,
                animationSpec = tween(durationMillis = 240, easing = SilkyMotionEasing)
            ),
        exit = fadeOut(animationSpec = tween(durationMillis = 150, easing = SilkyMotionEasing)) +
            shrinkHorizontally(
                shrinkTowards = Alignment.CenterHorizontally,
                animationSpec = tween(durationMillis = 190, easing = SilkyMotionEasing)
            ),
        modifier = modifier
    ) {
        val clipboardManager = remember(context) {
            context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        }
        val optionTextColor = EInkPaperLight

        val hasTextOnSheet = textFieldValue.text.isNotBlank()

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF252932).copy(alpha = 0.88f),
                            Color(0xFF14171D).copy(alpha = 0.94f)
                        )
                    )
                )
                .drawWithContent {
                    drawRect(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = 0.14f),
                            0.50f to Color.Transparent,
                            1.00f to Color.White.copy(alpha = 0.06f),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    drawContent()
                }
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    ),
                    shape = RoundedCornerShape(percent = 50)
                )
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("blinker_hold_press_options_bar")
        ) {
            if (hasTextOnSheet) {
                // 1. Cut
                BlinkerOptionChip(
                    label = "Cut",
                    textColor = optionTextColor,
                    testTag = "blinker_option_cut",
                    onClick = {
                        val currentText = textFieldValue.text
                        if (currentText.isNotEmpty()) {
                            val rangeToCut = if (!textFieldValue.selection.collapsed) {
                                TextRange(
                                    textFieldValue.selection.min.coerceIn(0, currentText.length),
                                    textFieldValue.selection.max.coerceIn(0, currentText.length)
                                )
                            } else {
                                findWordRangeAtCursor(currentText, textFieldValue.selection.end)
                            }
                            if (rangeToCut.min < rangeToCut.max) {
                                val cutPiece = currentText.substring(rangeToCut.min, rangeToCut.max)
                                onUpdateCopiedOrCutText(cutPiece)
                                clipboardManager?.setPrimaryClip(ClipData.newPlainText("typo_cut", cutPiece))
                                val newText = currentText.removeRange(rangeToCut.min, rangeToCut.max)
                                val newCursor = rangeToCut.min.coerceIn(0, newText.length)
                                onTextChanged(
                                    textFieldValue.copy(
                                        text = newText,
                                        selection = TextRange(newCursor)
                                    )
                                )
                            }
                        }
                        onDismiss()
                    }
                )

                BlinkerOptionDivider()

                // 2. Copy
                BlinkerOptionChip(
                    label = "Copy",
                    textColor = optionTextColor,
                    testTag = "blinker_option_copy",
                    onClick = {
                        val currentText = textFieldValue.text
                        if (currentText.isNotEmpty()) {
                            val rangeToCopy = if (!textFieldValue.selection.collapsed) {
                                TextRange(
                                    textFieldValue.selection.min.coerceIn(0, currentText.length),
                                    textFieldValue.selection.max.coerceIn(0, currentText.length)
                                )
                            } else {
                                findWordRangeAtCursor(currentText, textFieldValue.selection.end)
                            }
                            if (rangeToCopy.min < rangeToCopy.max) {
                                val copiedPiece = currentText.substring(rangeToCopy.min, rangeToCopy.max)
                                onUpdateCopiedOrCutText(copiedPiece)
                                clipboardManager?.setPrimaryClip(ClipData.newPlainText("typo_copy", copiedPiece))
                                onTextChanged(
                                    textFieldValue.copy(
                                        selection = TextRange(rangeToCopy.max.coerceIn(0, currentText.length))
                                    )
                                )
                            }
                        }
                        onDismiss()
                    }
                )
            }

            // 3. Paste (shown when text has been copied or cut — and shown ONLY by itself when the page has no text!)
            if (copiedOrCutTextFromField.isNotEmpty()) {
                if (hasTextOnSheet) {
                    BlinkerOptionDivider()
                }

                BlinkerOptionChip(
                    label = "Paste",
                    textColor = optionTextColor,
                    testTag = "blinker_option_paste",
                    onClick = {
                        val clipText = copiedOrCutTextFromField
                        if (clipText.isNotEmpty()) {
                            val currentText = textFieldValue.text
                            val replaceStart = textFieldValue.selection.min.coerceIn(0, currentText.length)
                            val replaceEnd = textFieldValue.selection.max.coerceIn(replaceStart, currentText.length)
                            val updatedText = currentText.substring(0, replaceStart) + clipText + currentText.substring(replaceEnd)
                            val nextCursor = (replaceStart + clipText.length).coerceIn(0, updatedText.length)
                            onTextChanged(
                                textFieldValue.copy(
                                    text = updatedText,
                                    selection = TextRange(nextCursor)
                                )
                            )
                        }
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun BlinkerOptionChip(
    label: String,
    textColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontFamily = UnderwoodTypewriterFontFamily,
        fontSize = 12.sp,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag(testTag)
    )
}

@Composable
private fun BlinkerOptionDivider() {
    Box(
        modifier = Modifier
            .size(width = 1.dp, height = 14.dp)
            .background(Color.White.copy(alpha = 0.18f))
    )
}

@Composable
private fun PaperBottomFloatingHud(
    isCapsuleOpen: Boolean,
    onToggleCapsule: () -> Unit,
    ribbonColor: RibbonInkColor,
    isDarkMode: Boolean,
    isSoundEnabled: Boolean,
    isVibrationEnabled: Boolean,
    lampProgressState: State<Float>,
    onHomeClicked: () -> Unit,
    onCycleRibbonColor: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onShareClicked: () -> Unit,
    modifier: Modifier = Modifier
) {

    // Slightly frosted dark color for the floating button & capsule bar in both modes,
    // with crisp high-contrast light/amber icons
    val hudContentColor by animateColorAsState(
        targetValue = if (isDarkMode) AmberLampCore else EInkPaperLight,
        animationSpec = tween(durationMillis = 420, easing = SilkyMotionEasing),
        label = "bottom_hud_content_color"
    )
    val frostedCapsuleTopColor by animateColorAsState(
        targetValue = if (isDarkMode) {
            Color(0xFF282C36).copy(alpha = 0.78f)
        } else {
            Color(0xFF242831).copy(alpha = 0.76f)
        },
        animationSpec = tween(durationMillis = 360, easing = SilkyMotionEasing),
        label = "capsule_frosted_top_color"
    )
    val frostedCapsuleBottomColor by animateColorAsState(
        targetValue = if (isDarkMode) {
            Color(0xFF13161C).copy(alpha = 0.86f)
        } else {
            Color(0xFF15181F).copy(alpha = 0.84f)
        },
        animationSpec = tween(durationMillis = 360, easing = SilkyMotionEasing),
        label = "capsule_frosted_bottom_color"
    )
    val frostedBorderTopColor by animateColorAsState(
        targetValue = if (isDarkMode) {
            AmberLampCore.copy(alpha = 0.48f)
        } else {
            Color.White.copy(alpha = 0.36f)
        },
        animationSpec = tween(durationMillis = 360, easing = SilkyMotionEasing),
        label = "capsule_border_top_color"
    )
    val frostedBorderBottomColor by animateColorAsState(
        targetValue = if (isDarkMode) {
            AmberLampCore.copy(alpha = 0.20f)
        } else {
            Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 360, easing = SilkyMotionEasing),
        label = "capsule_border_bottom_color"
    )

    val listInteraction = remember { MutableInteractionSource() }
    val isListPressed by listInteraction.collectIsPressedAsState()
    val listScale by animateFloatAsState(
        targetValue = if (isListPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "list_press_scale"
    )

    val inkSwitcherInteraction = remember { MutableInteractionSource() }
    val isInkSwitcherPressed by inkSwitcherInteraction.collectIsPressedAsState()
    val inkSwitcherScale by animateFloatAsState(
        targetValue = if (isInkSwitcherPressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
        label = "ink_switcher_press_scale"
    )
    val activeInkFillColor by animateColorAsState(
        targetValue = when (ribbonColor) {
            RibbonInkColor.BLACK -> EInkInkCharcoal
            RibbonInkColor.NAVY_BLUE -> TypewriterInkNavyBlue
            RibbonInkColor.VINTAGE_RED -> TypewriterInkVintageRed
        },
        animationSpec = tween(durationMillis = 240, easing = SilkyMotionEasing),
        label = "ink_switcher_fill_color"
    )
    val activeInkRimColor by animateColorAsState(
        targetValue = when (ribbonColor) {
            RibbonInkColor.BLACK -> EInkPaperLight.copy(alpha = 0.88f)
            RibbonInkColor.NAVY_BLUE -> Color(0xFF679BE8)
            RibbonInkColor.VINTAGE_RED -> Color(0xFFE85D5D)
        },
        animationSpec = tween(durationMillis = 240, easing = SilkyMotionEasing),
        label = "ink_switcher_rim_color"
    )

    val soundInteraction = remember { MutableInteractionSource() }
    val isSoundPressed by soundInteraction.collectIsPressedAsState()
    val soundScale by animateFloatAsState(
        targetValue = if (isSoundPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "sound_press_scale"
    )
    val soundTintColor by animateColorAsState(
        targetValue = if (isSoundEnabled) hudContentColor else hudContentColor.copy(alpha = 0.44f),
        animationSpec = tween(durationMillis = 220),
        label = "floating_sound_tint"
    )
    val soundActivePillBg by animateColorAsState(
        targetValue = if (isSoundEnabled) hudContentColor.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "floating_sound_pill_bg"
    )

    val vibInteraction = remember { MutableInteractionSource() }
    val isVibPressed by vibInteraction.collectIsPressedAsState()
    val vibScale by animateFloatAsState(
        targetValue = if (isVibPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "vib_press_scale"
    )
    val vibTintColor by animateColorAsState(
        targetValue = if (isVibrationEnabled) hudContentColor else hudContentColor.copy(alpha = 0.44f),
        animationSpec = tween(durationMillis = 220),
        label = "floating_vib_tint"
    )
    val vibActivePillBg by animateColorAsState(
        targetValue = if (isVibrationEnabled) hudContentColor.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "floating_vib_pill_bg"
    )

    val shareInteraction = remember { MutableInteractionSource() }
    val isSharePressed by shareInteraction.collectIsPressedAsState()
    val shareScale by animateFloatAsState(
        targetValue = if (isSharePressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "share_press_scale"
    )

    val toggleInteraction = remember { MutableInteractionSource() }
    val isTogglePressed by toggleInteraction.collectIsPressedAsState()
    val toggleScale by animateFloatAsState(
        targetValue = if (isTogglePressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "capsule_toggle_press_scale"
    )

    // Smooth 180-degree spring rotation so '<' seamlessly glides into '>' with a gentle settle
    val chevronRotationDeg by animateFloatAsState(
        targetValue = if (isCapsuleOpen) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 340f
        ),
        label = "capsule_chevron_rotation"
    )

    Box(
        modifier = modifier.padding(end = 18.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        // Slightly Frosted Dark Floating '<' Button (exact 42dp x 42dp proper circle when closed) & Sliding Capsule Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(42.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(frostedCapsuleTopColor, frostedCapsuleBottomColor)
                    )
                )
                .drawWithContent {
                    // Smoky frosted dark glass refraction sheen across the circle/capsule
                    drawRect(
                        brush = Brush.linearGradient(
                            0.00f to Color.White.copy(alpha = 0.16f),
                            0.45f to Color.Transparent,
                            1.00f to Color.White.copy(alpha = 0.07f),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                    // Crisp inner top frosted glass highlight line
                    drawLine(
                        color = Color.White.copy(alpha = 0.26f),
                        start = Offset(size.height * 0.45f, 1.dp.toPx()),
                        end = Offset((size.width - size.height * 0.45f).coerceAtLeast(size.height * 0.45f), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawContent()
                }
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(frostedBorderTopColor, frostedBorderBottomColor)
                    ),
                    shape = RoundedCornerShape(percent = 50)
                )
                .testTag("floating_bottom_capsule_bar")
        ) {
            AnimatedVisibility(
                visible = isCapsuleOpen,
                enter = expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 340f
                    )
                ) + slideInHorizontally(
                    initialOffsetX = { fullWidth -> (fullWidth * 0.22f).roundToInt() },
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 340f
                    )
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 220, easing = SilkyMotionEasing)
                ),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec = spring(
                        dampingRatio = 0.94f,
                        stiffness = 400f
                    )
                ) + slideOutHorizontally(
                    targetOffsetX = { fullWidth -> (fullWidth * 0.20f).roundToInt() },
                    animationSpec = spring(
                        dampingRatio = 0.94f,
                        stiffness = 400f
                    )
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 6.dp, end = 2.dp)
                ) {
                    // 1. List Icon (Shows Saved Pages)
                    IconButton(
                        onClick = onHomeClicked,
                        interactionSource = listInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = listScale
                                scaleY = listScale
                            }
                            .testTag("home_notes_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Saved Pages List",
                            tint = hudContentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // 2. Typewriter Ink Color Switcher Icon (Classic Black -> Navy Blue -> Vintage Red)
                    IconButton(
                        onClick = onCycleRibbonColor,
                        interactionSource = inkSwitcherInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .graphicsLayer {
                                scaleX = inkSwitcherScale
                                scaleY = inkSwitcherScale
                            }
                            .testTag("floating_ink_color_switcher_button")
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = size.minDimension * 0.44f
                            val innerRadius = size.minDimension * 0.31f

                            // Outer ink spool ring in the active ink accent color
                            drawCircle(
                                color = activeInkRimColor,
                                radius = outerRadius,
                                center = center,
                                style = Stroke(width = 1.7.dp.toPx())
                            )
                            // Solid ink swatch core showing the exact active ink color (Classic Black, Navy Blue, or Vintage Red)
                            drawCircle(
                                color = activeInkFillColor,
                                radius = innerRadius,
                                center = center
                            )
                            // Subtle specular ink sheen dot
                            drawCircle(
                                color = Color.White.copy(alpha = 0.42f),
                                radius = innerRadius * 0.26f,
                                center = Offset(
                                    center.x - innerRadius * 0.32f,
                                    center.y - innerRadius * 0.32f
                                )
                            )
                        }
                    }

                    // 3. Sound Switcher Icon
                    IconButton(
                        onClick = onToggleSound,
                        interactionSource = soundInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(soundActivePillBg)
                            .graphicsLayer {
                                scaleX = soundScale
                                scaleY = soundScale
                            }
                            .testTag("floating_sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = soundTintColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // 4. Vibration Switcher Icon
                    IconButton(
                        onClick = onToggleVibration,
                        interactionSource = vibInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(vibActivePillBg)
                            .graphicsLayer {
                                scaleX = vibScale
                                scaleY = vibScale
                            }
                            .testTag("floating_vibration_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = "Toggle Key Vibration",
                            tint = vibTintColor,
                            modifier = Modifier
                                .size(19.dp)
                                .drawWithContent {
                                    drawContent()
                                    if (!isVibrationEnabled) {
                                        drawLine(
                                            color = vibTintColor,
                                            start = Offset(size.width * 0.15f, size.height * 0.15f),
                                            end = Offset(size.width * 0.85f, size.height * 0.85f),
                                            strokeWidth = 1.9.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                        )
                    }

                    // 5. Study Lamp Toggle Icon
                    StudyLampToggleButton(
                        lampProgressState = lampProgressState,
                        onToggleDarkMode = onToggleDarkMode
                    )

                    // 6. Share Icon
                    IconButton(
                        onClick = onShareClicked,
                        interactionSource = shareInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = shareScale
                                scaleY = shareScale
                            }
                            .testTag("share_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Note",
                            tint = hudContentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Floating '<' (open) / '>' (close) Toggle Button — exact 42dp x 42dp proper circle when closed!
            IconButton(
                onClick = onToggleCapsule,
                interactionSource = toggleInteraction,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = toggleScale
                        scaleY = toggleScale
                    }
                    .testTag("floating_capsule_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = if (isCapsuleOpen) "Close Controls Bar (>)" else "Open Controls Bar (<)",
                    tint = hudContentColor,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            rotationZ = chevronRotationDeg
                        }
                )
            }
        }
    }
}

@Composable
private fun StudyLampToggleButton(
    lampProgressState: State<Float>,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 680f),
        label = "study_lamp_press_scale"
    )

    IconButton(
        onClick = onToggleDarkMode,
        interactionSource = interactionSource,
        modifier = modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = buttonScale
                scaleY = buttonScale
            }
            .testTag("dark_mode_lamp_switch")
    ) {
        StudyLampIcon(
            lampIntensityProvider = { lampProgressState.value },
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun PageSpaceSheetDivider(
    pageNumber: Int,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val labelColor = if (isDarkMode) AmberLampCore.copy(alpha = 0.72f) else EInkPaperLight.copy(alpha = 0.78f)
    Row(
        modifier = modifier.testTag("page_space_divider_$pageNumber"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            val dashW = 5.dp.toPx()
            val gapW = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = labelColor.copy(alpha = 0.42f),
                    start = Offset(x, size.height / 2f),
                    end = Offset((x + dashW).coerceAtMost(size.width), size.height / 2f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                x += dashW + gapW
            }
        }
        Text(
            text = "PAGE 0$pageNumber • +300",
            fontFamily = UnderwoodTypewriterFontFamily,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = labelColor
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            val dashW = 5.dp.toPx()
            val gapW = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = labelColor.copy(alpha = 0.42f),
                    start = Offset(x, size.height / 2f),
                    end = Offset((x + dashW).coerceAtMost(size.width), size.height / 2f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                x += dashW + gapW
            }
        }
    }
}

/**
 * Custom articulated Study Lamp icon rotated horizontally so the gooseneck arm sits on the right
 * and the lamp shade points inward toward the left, styled in crisp off-white/amber for the frosted dark capsule,
 * with a directional conical light beam emerging directly from inside the angled lamp shade mouth.
 */
@Composable
private fun StudyLampIcon(
    lampIntensityProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val lampIntensity = lampIntensityProvider().coerceIn(0f, 1f)
        val blackishDarkGrey = lerp(EInkPaperLight, AmberLampCore, lampIntensity)
        val w = size.width
        val h = size.height
        val armStroke = 2.1.dp.toPx()

        // 1. Directional Conical Light Beam & Bulb drawn BEFORE the shade hood so the beam
        //    authentically emerges out from inside the angled lamp shade opening (no circle overlay!)
        if (lampIntensity > 0.01f) {
            val lampBeamConePath = Path().apply {
                // Top-left lip of the angled shade opening
                moveTo(w * 0.10f, h * 0.29f)
                // Flare outward down-and-left along the beam angle
                lineTo(0f, h * 0.62f)
                quadraticTo(
                    w * 0.08f,
                    h * 0.78f,
                    w * 0.22f,
                    h * 0.82f
                )
                // Bottom-right lip of the angled shade opening
                lineTo(w * 0.35f, h * 0.47f)
                close()
            }
            drawPath(
                path = lampBeamConePath,
                brush = Brush.linearGradient(
                    0.00f to AmberLampCore.copy(alpha = 0.88f * lampIntensity),
                    0.42f to AmberLampGlow.copy(alpha = 0.50f * lampIntensity),
                    0.82f to AmberLampGlow.copy(alpha = 0.16f * lampIntensity),
                    1.00f to Color.Transparent,
                    start = Offset(w * 0.23f, h * 0.37f),
                    end = Offset(w * 0.07f, h * 0.76f)
                )
            )

            // Directional light rays streaming outward from inside the shade mouth
            drawLine(
                color = AmberLampCore.copy(alpha = 0.86f * lampIntensity),
                start = Offset(w * 0.14f, h * 0.33f),
                end = Offset(w * 0.02f, h * 0.55f),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = AmberLampCore.copy(alpha = 0.92f * lampIntensity),
                start = Offset(w * 0.22f, h * 0.38f),
                end = Offset(w * 0.09f, h * 0.65f),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = AmberLampCore.copy(alpha = 0.84f * lampIntensity),
                start = Offset(w * 0.29f, h * 0.44f),
                end = Offset(w * 0.17f, h * 0.69f),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Warm filament bulb tucked inside the shade opening (upper half masked by studyShadePath)
            drawCircle(
                color = Color(0xFFFFF2C6).copy(alpha = 0.95f * lampIntensity),
                radius = w * 0.085f,
                center = Offset(w * 0.22f, h * 0.36f)
            )
        }

        // 2. Base on the right side (horizontally rotated)
        drawRoundRect(
            color = blackishDarkGrey,
            topLeft = Offset(w * 0.28f, h * 0.83f),
            size = Size(w * 0.56f, h * 0.11f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        val baseMount = Offset(w * 0.60f, h * 0.83f)
        val elbowJoint = Offset(w * 0.82f, h * 0.47f)
        drawLine(
            color = blackishDarkGrey,
            start = baseMount,
            end = elbowJoint,
            strokeWidth = armStroke,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = blackishDarkGrey,
            radius = 2.4.dp.toPx(),
            center = elbowJoint
        )

        val lampNeck = Offset(w * 0.48f, h * 0.17f)
        drawLine(
            color = blackishDarkGrey,
            start = elbowJoint,
            end = lampNeck,
            strokeWidth = armStroke,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = blackishDarkGrey,
            radius = 2.6.dp.toPx(),
            center = Offset(w * 0.44f, h * 0.19f)
        )

        // 3. Shade rotated to face inward toward the left (drawn OVER the beam origin)
        val studyShadePath = Path().apply {
            moveTo(w * 0.48f, h * 0.18f)
            lineTo(w * 0.37f, h * 0.11f)
            lineTo(w * 0.08f, h * 0.28f)
            lineTo(w * 0.36f, h * 0.48f)
            close()
        }
        drawPath(
            path = studyShadePath,
            color = blackishDarkGrey
        )

        // Warm lit rim along the shade mouth when the study lamp is turned on
        if (lampIntensity > 0.01f) {
            drawLine(
                color = AmberLampCore.copy(alpha = 0.90f * lampIntensity),
                start = Offset(w * 0.09f, h * 0.285f),
                end = Offset(w * 0.35f, h * 0.475f),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
