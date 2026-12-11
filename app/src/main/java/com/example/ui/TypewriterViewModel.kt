package com.example.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.TypewriterSoundEngine
import com.example.data.NoteEntity
import com.example.data.NoteRepository
import com.example.data.PaperBackgroundStyle
import com.example.data.RibbonInkColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class TypewriterUiState(
    val currentNoteId: Long = 0L,
    val title: String = "",
    val textFieldValue: TextFieldValue = TextFieldValue(""),
    val ribbonColor: RibbonInkColor = RibbonInkColor.BLACK,
    val charInkColors: List<RibbonInkColor> = emptyList(),
    val paperBackground: PaperBackgroundStyle = PaperBackgroundStyle.CRISP_WHITE,
    val isDarkMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val lineBreakFlashSeq: Int = 0,
    val keyStrikeSeq: Int = 0,
    val isWordStrike: Boolean = false,
    val lastKeyPressed: String = "",
    val lastAutoSavedAt: Long = 0L,
    val maxColumnsPerLine: Int = 42,
    val marginBellColumn: Int = 34
) {
    val fullText: String
        get() = textFieldValue.text

    val cursorPosition: Int
        get() = textFieldValue.selection.end.coerceIn(0, fullText.length)

    val lines: List<String>
        get() = fullText.split('\n')

    val activeLineIndex: Int
        get() = fullText.substring(0, cursorPosition).count { it == '\n' }

    val activeLineText: String
        get() = lines.getOrElse(activeLineIndex) { lines.lastOrNull() ?: "" }

    val currentColumn: Int
        get() {
            val textBeforeCursor = fullText.substring(0, cursorPosition)
            val lastNewline = textBeforeCursor.lastIndexOf('\n')
            return if (lastNewline == -1) textBeforeCursor.length else textBeforeCursor.length - lastNewline - 1
        }

    val sliderFraction: Float
        get() = (currentColumn.coerceIn(0, maxColumnsPerLine)).toFloat() / maxColumnsPerLine.toFloat()

    val isInMarginBellZone: Boolean
        get() = currentColumn >= marginBellColumn

    val isAtLineBreak: Boolean
        get() = currentColumn == 0 && activeLineIndex > 0

    val lineBreakCount: Int
        get() = fullText.count { it == '\n' }

    val wordCount: Int
        get() = fullText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

    val charCount: Int
        get() = fullText.length

    val charsPerPage: Int
        get() = 300

    val pageExpansionThreshold: Int
        get() = 0

    val allocatedPages: Int
        get() = ((charCount + pageExpansionThreshold) / charsPerPage).coerceAtLeast(0) + 1

    val maxCharLimit: Int
        get() = allocatedPages * charsPerPage
}

class TypewriterViewModel(
    private val repository: NoteRepository,
    val soundEngine: TypewriterSoundEngine = TypewriterSoundEngine(),
    private val settingsStore: com.example.data.TypewriterSettingsStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TypewriterUiState(
            isDarkMode = settingsStore?.isDarkMode ?: false,
            isSoundEnabled = settingsStore?.isSoundEnabled ?: true,
            isVibrationEnabled = settingsStore?.isVibrationEnabled ?: true,
            ribbonColor = settingsStore?.ribbonColor ?: RibbonInkColor.BLACK,
            paperBackground = PaperBackgroundStyle.CRISP_WHITE
        )
    )
    val uiState: StateFlow<TypewriterUiState> = _uiState.asStateFlow()

    val savedNotes: StateFlow<List<NoteEntity>> = repository.allNotes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var autoSaveJob: Job? = null
    private val saveMutex = Mutex()

    init {
        soundEngine.isSoundEnabled = _uiState.value.isSoundEnabled
        viewModelScope.launch {
            saveMutex.withLock {
                if (repository.getNoteCount() == 0) {
                    val initialRibbon = settingsStore?.ribbonColor ?: RibbonInkColor.BLACK
                    val initialNote = NoteEntity(
                        title = "",
                        content = "",
                        ribbonColor = initialRibbon.name
                    )
                    val insertedId = repository.saveNote(initialNote)
                    settingsStore?.lastEditedNoteId = insertedId
                    _uiState.update {
                        it.copy(
                            currentNoteId = insertedId,
                            title = initialNote.title,
                            ribbonColor = initialRibbon,
                            textFieldValue = TextFieldValue(
                                text = "",
                                selection = TextRange(0)
                            ),
                            lastAutoSavedAt = System.currentTimeMillis()
                        )
                    }
                } else {
                    val notes = repository.allNotes.first()
                    if (_uiState.value.currentNoteId == 0L && notes.isNotEmpty()) {
                        val lastNoteId = settingsStore?.lastEditedNoteId ?: 0L
                        val targetNote = notes.firstOrNull { it.id == lastNoteId } ?: notes.first()
                        loadNoteEntity(targetNote)
                    }
                }
            }
        }
    }

    fun onTitleChanged(newTitle: String) {
        val previousTitle = _uiState.value.title
        if (newTitle.length > previousTitle.length) {
            val addedChar = newTitle.lastOrNull() ?: ' '
            if (addedChar == ' ') soundEngine.playSpacebar() else soundEngine.playKeyStrike(addedChar.code)
        } else if (newTitle.length < previousTitle.length) {
            soundEngine.playBackspace()
        }
        _uiState.update { it.copy(title = newTitle, keyStrikeSeq = it.keyStrikeSeq + 1) }
        scheduleAutoSave()
    }

    fun onTextChanged(rawNewValue: TextFieldValue) {
        val oldState = _uiState.value
        val oldText = oldState.fullText
        val oldCursor = oldState.textFieldValue.selection.end.coerceIn(0, oldText.length)

        // Prevent Android keyboard IME from collapsing consecutive spaces when a new character is typed after continuous spacebar presses
        var normalizedInput = rawNewValue
        if (oldState.textFieldValue.selection.collapsed &&
            rawNewValue.text.isNotEmpty() &&
            rawNewValue.selection.collapsed
        ) {
            val newCur = rawNewValue.selection.end.coerceIn(0, rawNewValue.text.length)
            var oldSpaceStart = oldCursor
            while (oldSpaceStart > 0 && oldText[oldSpaceStart - 1] == ' ') {
                oldSpaceStart--
            }
            val oldSpaceCount = oldCursor - oldSpaceStart
            if (oldSpaceCount >= 2 && newCur >= 1) {
                val lastTypedChar = rawNewValue.text[newCur - 1]
                val oldPrefix = oldText.substring(0, oldSpaceStart)
                val oldSuffix = oldText.substring(oldCursor)
                if (!lastTypedChar.isWhitespace() &&
                    rawNewValue.text.startsWith(oldPrefix) &&
                    rawNewValue.text.substring(newCur) == oldSuffix &&
                    newCur - 1 >= oldPrefix.length
                ) {
                    val middleSpaces = rawNewValue.text.substring(oldPrefix.length, newCur - 1)
                    if (middleSpaces.length < oldSpaceCount && middleSpaces.all { it == ' ' }) {
                        val restoredText = oldText.substring(0, oldCursor) + lastTypedChar + oldSuffix
                        val restoredCursor = (oldCursor + 1).coerceIn(0, restoredText.length)
                        normalizedInput = rawNewValue.copy(
                            text = restoredText,
                            selection = TextRange(restoredCursor),
                            composition = null
                        )
                    }
                }
            }
        }

        val dynamicLimit = (((normalizedInput.text.length + oldState.pageExpansionThreshold) / oldState.charsPerPage).coerceAtLeast(0) + 1) * oldState.charsPerPage
        val clampedRawText = if (normalizedInput.text.length > dynamicLimit) {
            normalizedInput.text.take(dynamicLimit)
        } else {
            normalizedInput.text
        }

        val safeStart = normalizedInput.selection.start.coerceIn(0, clampedRawText.length)
        val safeEnd = normalizedInput.selection.end.coerceIn(0, clampedRawText.length)
        val updatedValue = normalizedInput.copy(
            text = clampedRawText,
            selection = TextRange(safeStart, safeEnd)
        )
        val newText = updatedValue.text

        var lineBreakTriggered = false
        var wordStrikeTriggered = false
        var keyLabel = oldState.lastKeyPressed
        val didTextChange = newText != oldText

        if (!didTextChange) {
            if (updatedValue.selection != oldState.textFieldValue.selection ||
                updatedValue.composition != oldState.textFieldValue.composition
            ) {
                _uiState.update { state ->
                    state.copy(textFieldValue = updatedValue)
                }
                settingsStore?.saveLastCursorOffset(oldState.currentNoteId, safeEnd)
            }
            return
        }

        var shouldStrikeHammer = false
        if (newText.length >= oldText.length && newText.isNotEmpty()) {
            val cursorEnd = safeEnd.coerceIn(0, newText.length)
            val typedCharIndex = (cursorEnd - 1).coerceIn(0, newText.lastIndex)
            val typedChar = newText[typedCharIndex]
            val charsAdded = newText.length - oldText.length
            // Only strike the T-hammer for visible characters (do NOT hammer when Spacebar or Enter is pressed)
            shouldStrikeHammer = !typedChar.isWhitespace()
            wordStrikeTriggered = shouldStrikeHammer && charsAdded >= 1
            keyLabel = when (typedChar) {
                '\n' -> "↵ CR"
                ' ' -> "SPACE"
                else -> typedChar.uppercaseChar().toString()
            }

            val textBeforeCursor = newText.substring(0, cursorEnd)
            val lastNewline = textBeforeCursor.lastIndexOf('\n')
            val newCol = if (lastNewline == -1) textBeforeCursor.length else textBeforeCursor.length - lastNewline - 1

            val charsPerPage = oldState.charsPerPage
            val oldPageIdx = oldText.length / charsPerPage
            val newPageIdx = newText.length / charsPerPage
            val crossedNewPageBoundary = newText.length > oldText.length && newPageIdx > oldPageIdx

            when {
                crossedNewPageBoundary -> {
                    lineBreakTriggered = true
                    soundEngine.playCarriageReturn()
                }
                typedChar == '\n' -> {
                    lineBreakTriggered = true
                    soundEngine.playCarriageReturn()
                }
                typedChar == ' ' -> {
                    if (newCol == oldState.marginBellColumn) {
                        soundEngine.playMarginBell()
                    } else {
                        soundEngine.playSpacebar()
                    }
                }
                newCol == oldState.marginBellColumn -> {
                    soundEngine.playMarginBell()
                }
                else -> {
                    soundEngine.playKeyStrike(typedChar.code)
                }
            }
        } else {
            keyLabel = "⌫ BKSP"
            wordStrikeTriggered = false
            shouldStrikeHammer = false
            soundEngine.playBackspace()
        }

        val updatedCharColors = RibbonInkColor.diffAndMergeCharColors(
            oldText = oldText,
            oldColors = oldState.charInkColors,
            newText = newText,
            newCursorEnd = safeEnd,
            activeInkColor = oldState.ribbonColor
        )
        val derivedTitle = deriveNoteTitle(newText)
        _uiState.update { state ->
            state.copy(
                title = derivedTitle,
                textFieldValue = updatedValue,
                charInkColors = updatedCharColors,
                lastKeyPressed = keyLabel,
                isWordStrike = wordStrikeTriggered,
                keyStrikeSeq = if (shouldStrikeHammer) state.keyStrikeSeq + 1 else state.keyStrikeSeq,
                lineBreakFlashSeq = if (lineBreakTriggered) state.lineBreakFlashSeq + 1 else state.lineBreakFlashSeq
            )
        }
        settingsStore?.saveLastCursorOffset(_uiState.value.currentNoteId, safeEnd)
        scheduleAutoSave()
    }

    fun triggerCarriageReturn() {
        val current = _uiState.value.textFieldValue
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(start, current.text.length)
        val updatedText = current.text.substring(0, start) + "\n" + current.text.substring(end)
        val newCursor = (start + 1).coerceIn(0, updatedText.length)
        val updatedCharColors = RibbonInkColor.diffAndMergeCharColors(
            oldText = current.text,
            oldColors = _uiState.value.charInkColors,
            newText = updatedText,
            newCursorEnd = newCursor,
            activeInkColor = _uiState.value.ribbonColor
        )
        soundEngine.playCarriageReturn()
        _uiState.update { state ->
            state.copy(
                title = deriveNoteTitle(updatedText),
                textFieldValue = TextFieldValue(
                    text = updatedText,
                    selection = TextRange(newCursor)
                ),
                charInkColors = updatedCharColors,
                lastKeyPressed = "↵ CR",
                isWordStrike = false,
                lineBreakFlashSeq = state.lineBreakFlashSeq + 1
            )
        }
        settingsStore?.saveLastCursorOffset(_uiState.value.currentNoteId, newCursor)
        scheduleAutoSave()
    }

    fun onCarriageSliderScrubbed(targetFraction: Float) {
        if (targetFraction < 0f) {
            soundEngine.playCarriageSlideReturn()
        } else {
            soundEngine.playSliderRatchetClick()
        }
    }

    fun toggleDarkMode() {
        soundEngine.playSpacebar()
        val nextDark = !_uiState.value.isDarkMode
        settingsStore?.isDarkMode = nextDark
        _uiState.update { it.copy(isDarkMode = nextDark) }
    }

    fun toggleSoundEnabled() {
        setSoundEnabled(!_uiState.value.isSoundEnabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.isSoundEnabled = enabled
        settingsStore?.isSoundEnabled = enabled
        _uiState.update { it.copy(isSoundEnabled = enabled) }
        if (enabled) {
            soundEngine.playKeyStrike('T'.code)
        }
    }

    fun toggleVibrationEnabled() {
        val nextVib = !_uiState.value.isVibrationEnabled
        settingsStore?.isVibrationEnabled = nextVib
        _uiState.update { it.copy(isVibrationEnabled = nextVib) }
    }

    fun selectPaperBackground(style: PaperBackgroundStyle) {
        soundEngine.playSpacebar()
        settingsStore?.paperBackground = style
        _uiState.update { it.copy(paperBackground = style) }
    }

    fun cycleRibbonColor() {
        soundEngine.playBackspace()
        val colors = RibbonInkColor.entries
        val nextIndex = (colors.indexOf(_uiState.value.ribbonColor) + 1) % colors.size
        val nextColor = colors[nextIndex]
        settingsStore?.ribbonColor = nextColor
        _uiState.update { it.copy(ribbonColor = nextColor) }
        scheduleAutoSave()
    }

    fun ringMarginBell() {
        soundEngine.playMarginBell()
    }

    fun createNewSheet() {
        soundEngine.playCarriageReturn()
        viewModelScope.launch {
            persistCurrentStateToRoom()
            saveMutex.withLock {
                val freshNote = NoteEntity(
                    title = "",
                    content = "",
                    ribbonColor = _uiState.value.ribbonColor.name
                )
                val newId = repository.saveNote(freshNote)
                settingsStore?.saveLastCursorOffset(newId, 0)
                _uiState.update {
                    it.copy(
                        currentNoteId = newId,
                        title = "",
                        textFieldValue = TextFieldValue(""),
                        charInkColors = emptyList(),
                        lastKeyPressed = "NEW SHEET",
                        lastAutoSavedAt = System.currentTimeMillis(),
                        lineBreakFlashSeq = it.lineBreakFlashSeq + 1
                    )
                }
            }
        }
    }

    fun selectNote(note: NoteEntity) {
        soundEngine.playCarriageReturn()
        viewModelScope.launch {
            persistCurrentStateToRoom()
            loadNoteEntity(note)
        }
    }

    fun deleteNote(noteId: Long) {
        soundEngine.playPaperDelete()
        viewModelScope.launch {
            saveMutex.withLock {
                repository.deleteNote(noteId)
            }
            if (_uiState.value.currentNoteId == noteId) {
                val remaining = repository.allNotes.first().filter { it.id != noteId }
                if (remaining.isNotEmpty()) {
                    loadNoteEntity(remaining.first())
                } else {
                    createNewSheet()
                }
            }
        }
    }

    /**
     * Immediately flushes any pending auto-save to the Room database.
     */
    fun flushAutoSaveNow() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistCurrentStateToRoom()
        }
    }

    private fun loadNoteEntity(note: NoteEntity) {
        val (ink, charColors) = RibbonInkColor.decodeStoredRibbonAndCharColors(
            stored = note.ribbonColor,
            textLength = note.content.length,
            fallbackColor = settingsStore?.ribbonColor ?: RibbonInkColor.BLACK
        )
        val savedCursor = settingsStore?.getLastCursorOffset(note.id) ?: -1
        val restoredCursor = if (savedCursor in 0..note.content.length) {
            savedCursor
        } else {
            note.content.length
        }
        settingsStore?.lastEditedNoteId = note.id
        settingsStore?.ribbonColor = ink
        _uiState.update {
            it.copy(
                currentNoteId = note.id,
                title = note.title,
                textFieldValue = TextFieldValue(
                    text = note.content,
                    selection = TextRange(restoredCursor)
                ),
                ribbonColor = ink,
                charInkColors = charColors
            )
        }
    }

    private fun deriveNoteTitle(content: String): String {
        return content
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(28)
            ?: ""
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(60L)
            persistCurrentStateToRoom()
        }
    }

    private suspend fun persistCurrentStateToRoom() {
        withContext(NonCancellable) {
            saveMutex.withLock {
                val state = _uiState.value
                val now = System.currentTimeMillis()
                val entity = NoteEntity(
                    id = state.currentNoteId,
                    title = deriveNoteTitle(state.fullText),
                    content = state.fullText,
                    ribbonColor = RibbonInkColor.encodeWithCharColors(state.ribbonColor, state.charInkColors),
                    updatedAt = now
                )
                val savedId = repository.saveNote(entity)
                val resolvedId = if (state.currentNoteId == 0L && savedId != 0L) savedId else state.currentNoteId
                settingsStore?.saveLastCursorOffset(resolvedId, state.cursorPosition)
                _uiState.update { current ->
                    current.copy(
                        currentNoteId = resolvedId,
                        lastAutoSavedAt = now
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: NoteRepository,
            settingsStore: com.example.data.TypewriterSettingsStore? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TypewriterViewModel(
                        repository = repository,
                        settingsStore = settingsStore
                    ) as T
                }
            }
        }
    }
}
