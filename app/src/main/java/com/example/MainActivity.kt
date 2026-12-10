package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NoteRepository
import com.example.data.UnderwoodDatabase
import com.example.ui.TypewriterViewModel
import com.example.ui.UnderwoodScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        showPhoneStatusBar(isDarkMode = false)

        val database = UnderwoodDatabase.getInstance(applicationContext)
        val repository = NoteRepository(database.noteDao())
        val settingsStore = com.example.data.TypewriterSettingsStore(applicationContext)

        setContent {
            val viewModel: TypewriterViewModel = viewModel(
                factory = TypewriterViewModel.provideFactory(repository, settingsStore)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val savedNotes by viewModel.savedNotes.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(uiState.isDarkMode) {
                showPhoneStatusBar(isDarkMode = uiState.isDarkMode)
                onDispose { }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                        viewModel.flushAutoSaveNow()
                    } else if (event == Lifecycle.Event.ON_RESUME) {
                        showPhoneStatusBar(isDarkMode = uiState.isDarkMode)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            MyApplicationTheme(darkTheme = uiState.isDarkMode) {
                UnderwoodScreen(
                    uiState = uiState,
                    savedNotes = savedNotes,
                    onTitleChanged = viewModel::onTitleChanged,
                    onTextChanged = viewModel::onTextChanged,
                    onTriggerCarriageReturn = viewModel::triggerCarriageReturn,
                    onSliderScrubbed = viewModel::onCarriageSliderScrubbed,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onToggleSound = viewModel::toggleSoundEnabled,
                    onToggleVibration = viewModel::toggleVibrationEnabled,
                    onSelectPaperBackground = viewModel::selectPaperBackground,
                    onCycleRibbonColor = viewModel::cycleRibbonColor,
                    onRingBell = viewModel::ringMarginBell,
                    onCreateNewSheet = viewModel::createNewSheet,
                    onSelectNote = viewModel::selectNote,
                    onDeleteNote = viewModel::deleteNote,
                    onFlushAutoSave = viewModel::flushAutoSaveNow
                )
            }
        }
    }

    private fun showPhoneStatusBar(isDarkMode: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.statusBars())
        controller.isAppearanceLightStatusBars = false
    }
}
