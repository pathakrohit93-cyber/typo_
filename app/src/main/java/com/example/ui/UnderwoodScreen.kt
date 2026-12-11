package com.example.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NoteEntity
import com.example.data.PaperBackgroundStyle
import com.example.data.RibbonInkColor
import com.example.ui.components.PaperFeedCanvas
import com.example.ui.theme.AmberLampCore
import com.example.ui.theme.BrassDeep
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CastIronDark
import com.example.ui.theme.EInkDarkCard
import com.example.ui.theme.EInkDarkSurface
import com.example.ui.theme.EInkInkCharcoal
import com.example.ui.theme.EInkPaperLight
import com.example.ui.theme.MarginRuleRed
import com.example.ui.theme.TypewriterInkCrimson
import com.example.ui.theme.TypewriterInkSepia
import com.example.ui.theme.UnderwoodTypewriterFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UnderwoodScreen(
    uiState: TypewriterUiState,
    savedNotes: List<NoteEntity>,
    onTitleChanged: (String) -> Unit,
    onTextChanged: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    onTriggerCarriageReturn: () -> Unit,
    onSliderScrubbed: (Float) -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onSelectPaperBackground: (PaperBackgroundStyle) -> Unit = {},
    onCycleRibbonColor: () -> Unit,
    onRingBell: () -> Unit,
    onCreateNewSheet: () -> Unit,
    onSelectNote: (NoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onFlushAutoSave: () -> Unit = {}
) {
    var showHomeNotesScreen by remember { mutableStateOf(false) }
    var showShareOptionsDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    if (showShareOptionsDialog) {
        BackHandler {
            showShareOptionsDialog = false
        }
    } else if (showHomeNotesScreen) {
        BackHandler {
            onFlushAutoSave()
            showHomeNotesScreen = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PaperFeedCanvas(
            title = uiState.title,
            onTitleChanged = { newTitle ->
                if (uiState.isVibrationEnabled && newTitle != uiState.title) {
                    triggerMechanicalKeyVibration(context, view)
                }
                onTitleChanged(newTitle)
            },
            textFieldValue = uiState.textFieldValue,
            onTextChanged = { newValue ->
                if (uiState.isVibrationEnabled && newValue.text != uiState.textFieldValue.text) {
                    triggerMechanicalKeyVibration(context, view)
                }
                onTextChanged(newValue)
            },
            lines = uiState.lines,
            activeLineIndex = uiState.activeLineIndex,
            currentColumn = uiState.currentColumn,
            maxColumnsPerLine = uiState.maxColumnsPerLine,
            sliderFraction = uiState.sliderFraction,
            wordCount = uiState.wordCount,
            charCount = uiState.charCount,
            maxCharLimit = uiState.maxCharLimit,
            noteCount = savedNotes.size,
            ribbonColor = uiState.ribbonColor,
            charInkColors = uiState.charInkColors,
            paperBackground = uiState.paperBackground,
            isDarkMode = uiState.isDarkMode,
            isSoundEnabled = uiState.isSoundEnabled,
            isVibrationEnabled = uiState.isVibrationEnabled,
            isInMarginBellZone = uiState.isInMarginBellZone,
            lineBreakFlashSeq = uiState.lineBreakFlashSeq,
            keyStrikeSeq = uiState.keyStrikeSeq,
            isWordStrike = uiState.isWordStrike,
            lineBreakCount = uiState.lineBreakCount,
            onSliderScrubbed = onSliderScrubbed,
            onTriggerLineBreak = {
                if (uiState.isVibrationEnabled) {
                    triggerMechanicalKeyVibration(context, view)
                }
                onTriggerCarriageReturn()
            },
            onHomeClicked = {
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
                onFlushAutoSave()
                showHomeNotesScreen = true
            },
            onShareClicked = {
                onFlushAutoSave()
                showShareOptionsDialog = true
            },
            onCycleRibbonColor = onCycleRibbonColor,
            onToggleDarkMode = onToggleDarkMode,
            onToggleSound = onToggleSound,
            onToggleVibration = {
                val willEnable = !uiState.isVibrationEnabled
                onToggleVibration()
                if (willEnable) {
                    triggerMechanicalKeyVibration(context, view)
                }
            }
        )

        // Full-screen Home Notes View with smooth slide + scale + fade transition
        val smoothSheetEasing = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }
        AnimatedVisibility(
            visible = showHomeNotesScreen,
            enter = fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                slideInVertically(
                    animationSpec = tween(durationMillis = 260, easing = smoothSheetEasing),
                    initialOffsetY = { it / 18 }
                ) +
                scaleIn(
                    animationSpec = tween(durationMillis = 260, easing = smoothSheetEasing),
                    initialScale = 0.97f
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    targetOffsetY = { it / 20 }
                ) +
                scaleOut(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    targetScale = 0.98f
                )
        ) {
            HomeAllNotesScreen(
                notes = savedNotes,
                currentNoteId = uiState.currentNoteId,
                paperBackground = uiState.paperBackground,
                isDarkMode = uiState.isDarkMode,
                isSoundEnabled = uiState.isSoundEnabled,
                isVibrationEnabled = uiState.isVibrationEnabled,
                isInMarginBellZone = uiState.isInMarginBellZone,
                onBackToTypewriter = {
                    onFlushAutoSave()
                    showHomeNotesScreen = false
                },
                onSelectPaperBackground = onSelectPaperBackground,
                onToggleSound = onToggleSound,
                onToggleVibration = {
                    val willEnable = !uiState.isVibrationEnabled
                    onToggleVibration()
                    if (willEnable) {
                        triggerMechanicalKeyVibration(context, view)
                    }
                },
                onRingBell = onRingBell,
                onSelectNote = { note ->
                    onSelectNote(note)
                    showHomeNotesScreen = false
                },
                onCreateNewSheet = {
                    onCreateNewSheet()
                    showHomeNotesScreen = false
                },
                onDeleteNote = onDeleteNote
            )
        }

        // Share Options Modal: Share as Image (Page Photo with Theme & Font) or Share as Text
        AnimatedVisibility(
            visible = showShareOptionsDialog,
            enter = fadeIn(animationSpec = tween(durationMillis = 190)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 210, easing = smoothSheetEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 150)) +
                scaleOut(targetScale = 0.95f, animationSpec = tween(durationMillis = 150))
        ) {
            ShareNoteOptionsDialog(
                title = uiState.title,
                fullText = uiState.fullText,
                cursorPosition = uiState.cursorPosition,
                paperBackground = uiState.paperBackground,
                ribbonColor = uiState.ribbonColor,
                isDarkMode = uiState.isDarkMode,
                onShareAsImage = {
                    showShareOptionsDialog = false
                    PagePhotoShareHelper.shareNoteAsPageImage(
                        context = context,
                        title = uiState.title,
                        fullText = uiState.fullText,
                        cursorPosition = uiState.cursorPosition,
                        paperBackground = uiState.paperBackground,
                        ribbonColor = uiState.ribbonColor,
                        charInkColors = uiState.charInkColors
                    )
                },
                onShareAsText = {
                    showShareOptionsDialog = false
                    PagePhotoShareHelper.shareNoteAsText(
                        context = context,
                        title = uiState.title,
                        content = uiState.fullText
                    )
                },
                onDismiss = {
                    showShareOptionsDialog = false
                }
            )
        }
    }
}

@Composable
private fun HomeAllNotesScreen(
    notes: List<NoteEntity>,
    currentNoteId: Long,
    paperBackground: PaperBackgroundStyle,
    isDarkMode: Boolean,
    isSoundEnabled: Boolean,
    isVibrationEnabled: Boolean,
    isInMarginBellZone: Boolean,
    onBackToTypewriter: () -> Unit,
    onSelectPaperBackground: (PaperBackgroundStyle) -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onRingBell: () -> Unit,
    onSelectNote: (NoteEntity) -> Unit,
    onCreateNewSheet: () -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }

    // Saved sheet background is completely black (#000000) all the time.
    // Only the saved page cards change color with the study lamp light effect:
    // - Lights ON (isDarkMode = true): warm lamp-tinted paper color (#F2E1C6)
    // - Lights OFF (isDarkMode = false): crisp white paper color (#F6F6F3)
    val pureBlackBackground = Color(0xFF000000)
    val targetPaperColor = if (isDarkMode) Color(0xFFF2E1C6) else Color(0xFFF6F6F3)
    val targetBackSheetColor = if (isDarkMode) Color(0xFFE4D1B3) else Color(0xFFEAEAE4)
    val targetSheetBorderColor = if (isDarkMode) Color(0xFFC8B496) else Color(0xFFC8C7C0)

    val cardPaperColor by animateColorAsState(
        targetValue = targetPaperColor,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "notes_card_paper_bg"
    )
    val backSheetPaperColor by animateColorAsState(
        targetValue = targetBackSheetColor,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "notes_back_sheet_bg"
    )
    val sheetBorderColor by animateColorAsState(
        targetValue = targetSheetBorderColor,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "notes_sheet_border"
    )
    val topBarContentColor by animateColorAsState(
        targetValue = if (isDarkMode) AmberLampCore else EInkPaperLight,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "notes_top_bar_content"
    )
    val primaryInkColor = EInkInkCharcoal

    var notePendingDeletion by remember { mutableStateOf<NoteEntity?>(null) }

    if (notePendingDeletion != null) {
        BackHandler {
            notePendingDeletion = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pureBlackBackground)
            .navigationBarsPadding()
            .testTag("home_all_notes_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 34.dp, bottom = 14.dp)
        ) {
            // Top Bar on Black Background: Back button on the left to go back to the typer, and saved pages number at the top right only
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackToTypewriter,
                    modifier = Modifier.testTag("back_to_typewriter_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Typewriter",
                        tint = topBarContentColor
                    )
                }

                Text(
                    text = "${notes.size}",
                    fontFamily = UnderwoodTypewriterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.Underline,
                    color = topBarContentColor,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .testTag("saved_pages_count_top_right")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Cascading Paper Pages List preserving full horizontal typewriter text wrap (zero vertical word wrap!)
            val pageWrapTextStyle = remember {
                TextStyle(
                    fontFamily = UnderwoodTypewriterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.4.sp,
                    lineBreak = LineBreak.Simple,
                    hyphens = Hyphens.None
                )
            }

            val dateFormatter = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }
            val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("saved_notes_list")
            ) {
                itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                    val isSelected = note.id == currentNoteId
                    val charCount = note.content.length
                    val formattedDateTime = remember(note.updatedAt) {
                        val noteDate = Date(note.updatedAt)
                        "${dateFormatter.format(noteDate)}  ${timeFormatter.format(noteDate)}"
                    }
                    val cardInteraction = remember { MutableInteractionSource() }
                    val isCardPressed by cardInteraction.collectIsPressedAsState()
                    val cardScale by animateFloatAsState(
                        targetValue = if (isCardPressed) 0.98f else 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
                        label = "note_card_scale"
                    )

                    // Cascading Paper Sheet Stack Item
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = ((index % 3) * 4).dp,
                                end = (8 - (index % 3) * 2).coerceAtLeast(4).dp,
                                bottom = 6.dp
                            )
                            .animateItem(
                                fadeInSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                placementSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                                fadeOutSpec = tween(durationMillis = 160)
                            )
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                            }
                    ) {
                        // Cascading back-sheet layer 2 (deepest page in the stack)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 6.dp, y = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(backSheetPaperColor.copy(alpha = 0.72f))
                                .border(
                                    width = 1.dp,
                                    color = sheetBorderColor.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        )

                        // Cascading back-sheet layer 1 (middle page in the stack)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = 3.dp, y = 3.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(backSheetPaperColor)
                                .border(
                                    width = 1.dp,
                                    color = sheetBorderColor.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        )

                        // Front Cascading Paper Page Sheet (No header or PG number — show text, total count not /500, active sheet, and delete option)
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = cardPaperColor
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = if (isSelected) primaryInkColor else sheetBorderColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = null,
                                    onClick = { onSelectNote(note) }
                                )
                                .testTag("note_card_${note.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                // 1. Full-width page text body
                                Text(
                                    text = note.content.ifBlank { "[Empty sheet]" },
                                    style = pageWrapTextStyle,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis,
                                    color = EInkInkCharcoal.copy(alpha = 0.86f),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // 2. Page Footer: Character count, dd/MM date & HH:mm time, Active indicator, and Delete option
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "$charCount",
                                            fontFamily = UnderwoodTypewriterFontFamily,
                                            fontSize = 11.sp,
                                            color = EInkInkCharcoal.copy(alpha = 0.70f),
                                            modifier = Modifier.testTag("note_total_count_${note.id}")
                                        )
                                        Text(
                                            text = "·",
                                            fontFamily = UnderwoodTypewriterFontFamily,
                                            fontSize = 11.sp,
                                            color = EInkInkCharcoal.copy(alpha = 0.40f)
                                        )
                                        Text(
                                            text = formattedDateTime,
                                            fontFamily = UnderwoodTypewriterFontFamily,
                                            fontSize = 11.sp,
                                            color = EInkInkCharcoal.copy(alpha = 0.62f),
                                            modifier = Modifier.testTag("note_timestamp_${note.id}")
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (isSelected) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = null,
                                                    tint = TypewriterInkCrimson,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "ACTIVE",
                                                    fontFamily = UnderwoodTypewriterFontFamily,
                                                    fontSize = 10.5.sp,
                                                    color = TypewriterInkCrimson
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { notePendingDeletion = note },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("delete_note_${note.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Note",
                                                tint = TypewriterInkCrimson,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // New Page Icon Button at the Bottom Right of the Saved Note Sheet Screen
        val newBtnInteraction = remember { MutableInteractionSource() }
        val isNewBtnPressed by newBtnInteraction.collectIsPressedAsState()
        val newBtnScale by animateFloatAsState(
            targetValue = if (isNewBtnPressed) 0.91f else 1f,
            animationSpec = spring(dampingRatio = 0.60f, stiffness = 680f),
            label = "new_btn_scale"
        )

        IconButton(
            onClick = onCreateNewSheet,
            interactionSource = newBtnInteraction,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .size(52.dp)
                .graphicsLayer {
                    scaleX = newBtnScale
                    scaleY = newBtnScale
                }
                .clip(RoundedCornerShape(14.dp))
                .background(cardPaperColor)
                .border(
                    width = 1.2.dp,
                    color = sheetBorderColor,
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("drawer_new_sheet_button")
        ) {
            Canvas(
                modifier = Modifier.size(24.dp)
            ) {
                val strokeW = 1.9.dp.toPx()
                val left = size.width * 0.18f
                val right = size.width * 0.82f
                val top = size.height * 0.10f
                val bottom = size.height * 0.90f
                val fold = size.width * 0.24f

                val pagePath = Path().apply {
                    moveTo(left, top)
                    lineTo(right - fold, top)
                    lineTo(right, top + fold)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                drawPath(
                    path = pagePath,
                    color = primaryInkColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val foldPath = Path().apply {
                    moveTo(right - fold, top)
                    lineTo(right - fold, top + fold)
                    lineTo(right, top + fold)
                }
                drawPath(
                    path = foldPath,
                    color = primaryInkColor,
                    style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Plus sign inside the page icon
                val centerX = (left + right) * 0.5f
                val centerY = top + (bottom - top) * 0.58f
                val plusHalf = size.width * 0.14f
                drawLine(
                    color = primaryInkColor,
                    start = Offset(centerX - plusHalf, centerY),
                    end = Offset(centerX + plusHalf, centerY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryInkColor,
                    start = Offset(centerX, centerY - plusHalf),
                    end = Offset(centerX, centerY + plusHalf),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        // Vintage E-Ink Delete Confirmation Dialog
        AnimatedVisibility(
            visible = notePendingDeletion != null,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 150)) +
                scaleOut(targetScale = 0.95f, animationSpec = tween(durationMillis = 150))
        ) {
            val pendingNote = notePendingDeletion
            if (pendingNote != null) {
                val sheetTitle = pendingNote.title.ifBlank {
                    pendingNote.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(18)
                        ?: "Blank Sheet"
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { notePendingDeletion = null }
                        )
                        .padding(horizontal = 28.dp)
                        .testTag("delete_confirmation_dialog"),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardPaperColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.5.dp,
                                color = primaryInkColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "DISCARD SHEET?",
                                fontFamily = UnderwoodTypewriterFontFamily,
                                fontSize = 18.sp,
                                color = TypewriterInkCrimson
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Are you sure you want to permanently delete \"$sheetTitle\"? This action cannot be undone.",
                                fontFamily = UnderwoodTypewriterFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = primaryInkColor.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { notePendingDeletion = null },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = primaryInkColor
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .border(
                                            width = 1.dp,
                                            color = primaryInkColor.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .testTag("cancel_delete_note_button")
                                ) {
                                    Text(
                                        text = "KEEP",
                                        fontFamily = UnderwoodTypewriterFontFamily,
                                        fontSize = 13.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = {
                                        val idToDelete = pendingNote.id
                                        notePendingDeletion = null
                                        onDeleteNote(idToDelete)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TypewriterInkCrimson,
                                        contentColor = EInkPaperLight
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("confirm_delete_note_button")
                                ) {
                                    Text(
                                        text = "DELETE",
                                        fontFamily = UnderwoodTypewriterFontFamily,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareNoteOptionsDialog(
    title: String,
    fullText: String,
    cursorPosition: Int,
    paperBackground: PaperBackgroundStyle,
    ribbonColor: RibbonInkColor,
    isDarkMode: Boolean,
    onShareAsImage: () -> Unit,
    onShareAsText: () -> Unit,
    onDismiss: () -> Unit
) {
    val modalCardColor = if (isDarkMode) EInkDarkCard else EInkPaperLight
    val primaryTextColor = if (isDarkMode) AmberLampCore else EInkInkCharcoal

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 32.dp)
            .testTag("share_options_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = modalCardColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    color = primaryTextColor.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            if (fullText.isBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nothing to share",
                        fontFamily = UnderwoodTypewriterFontFamily,
                        fontSize = 15.sp,
                        color = primaryTextColor,
                        modifier = Modifier.testTag("nothing_to_share_text")
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Option 1: Share as Image
                    Button(
                        onClick = onShareAsImage,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryTextColor,
                            contentColor = if (isDarkMode) CastIronDark else EInkPaperLight
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_as_image_button")
                    ) {
                        Text(
                            text = "SHARE AS IMAGE",
                            fontFamily = UnderwoodTypewriterFontFamily,
                            fontSize = 14.sp
                        )
                    }

                    // Option 2: Share as Text
                    Button(
                        onClick = onShareAsText,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryTextColor.copy(alpha = 0.12f),
                            contentColor = primaryTextColor
                        ),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.2.dp,
                                color = primaryTextColor.copy(alpha = 0.48f),
                                shape = RoundedCornerShape(9.dp)
                            )
                            .testTag("share_as_text_button")
                    ) {
                        Text(
                            text = "SHARE AS TEXT",
                            fontFamily = UnderwoodTypewriterFontFamily,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

private fun triggerMechanicalKeyVibration(context: Context, view: View) {
    try {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(9L, 95))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(9L)
            }
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    } catch (_: Exception) {
        // Ignore vibration hardware exceptions
    }
}
