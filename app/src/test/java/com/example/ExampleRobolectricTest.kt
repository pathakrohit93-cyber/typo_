package com.example

import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.core.app.ApplicationProvider
import com.example.ui.TypewriterUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("typo_", appName)
    }

    @Test
    fun `carriage slider advances with each letter typed and resets on line break`() {
        val state1 = TypewriterUiState(
            textFieldValue = TextFieldValue("UND", selection = TextRange(3))
        )
        assertEquals(3, state1.currentColumn)
        assertEquals(0, state1.activeLineIndex)
        assertTrue(state1.sliderFraction > 0f)

        val state2 = TypewriterUiState(
            textFieldValue = TextFieldValue("UNDERWOOD", selection = TextRange(9))
        )
        assertEquals(9, state2.currentColumn)
        assertTrue(state2.sliderFraction > state1.sliderFraction)

        // Typing a line break advances activeLineIndex, increments lineBreakCount, and resets slider to 0
        val stateAfterBreak = TypewriterUiState(
            textFieldValue = TextFieldValue("UNDERWOOD\n", selection = TextRange(10))
        )
        assertEquals(0, stateAfterBreak.currentColumn)
        assertEquals(1, stateAfterBreak.activeLineIndex)
        assertEquals(1, stateAfterBreak.lineBreakCount)
        assertEquals(0f, stateAfterBreak.sliderFraction, 0.001f)
    }
}
