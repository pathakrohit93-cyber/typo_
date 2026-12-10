package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RibbonInkColor(val label: String, val shortCode: Char) {
    BLACK("Classic Black", 'B'),
    NAVY_BLUE("Navy Blue", 'N'),
    VINTAGE_RED("Vintage Red", 'R');

    companion object {
        fun fromNameOrLegacy(raw: String?): RibbonInkColor {
            val clean = raw?.substringBefore('|')?.trim().orEmpty()
            return when (clean) {
                BLACK.name -> BLACK
                NAVY_BLUE.name, "SEPIA" -> NAVY_BLUE
                VINTAGE_RED.name, "CRIMSON" -> VINTAGE_RED
                else -> BLACK
            }
        }

        private fun fromShortCode(code: Char): RibbonInkColor {
            return when (code) {
                'N' -> NAVY_BLUE
                'R' -> VINTAGE_RED
                else -> BLACK
            }
        }

        fun encodeWithCharColors(
            activeColor: RibbonInkColor,
            charColors: List<RibbonInkColor>
        ): String {
            if (charColors.isEmpty()) return activeColor.name
            val sb = StringBuilder(activeColor.name).append('|')
            var runColor = charColors[0]
            var runCount = 1
            for (i in 1 until charColors.size) {
                val c = charColors[i]
                if (c == runColor) {
                    runCount++
                } else {
                    sb.append(runCount).append(runColor.shortCode).append(',')
                    runColor = c
                    runCount = 1
                }
            }
            sb.append(runCount).append(runColor.shortCode)
            return sb.toString()
        }

        fun decodeStoredRibbonAndCharColors(
            stored: String?,
            textLength: Int,
            fallbackColor: RibbonInkColor = BLACK
        ): Pair<RibbonInkColor, List<RibbonInkColor>> {
            val active = if (stored.isNullOrBlank()) fallbackColor else fromNameOrLegacy(stored)
            if (textLength <= 0) return active to emptyList()
            val encodedRuns = stored?.substringAfter('|', "").orEmpty()
            if (encodedRuns.isBlank()) {
                return active to List(textLength) { active }
            }
            val result = ArrayList<RibbonInkColor>(textLength)
            for (token in encodedRuns.split(',')) {
                if (token.length < 2) continue
                val code = token.last()
                val count = token.substring(0, token.length - 1).toIntOrNull() ?: continue
                val color = fromShortCode(code)
                repeat(count.coerceAtMost(textLength - result.size)) {
                    result.add(color)
                }
                if (result.size >= textLength) break
            }
            while (result.size < textLength) {
                result.add(active)
            }
            return active to result
        }

        fun diffAndMergeCharColors(
            oldText: String,
            oldColors: List<RibbonInkColor>,
            newText: String,
            newCursorEnd: Int,
            activeInkColor: RibbonInkColor
        ): List<RibbonInkColor> {
            val newLen = newText.length
            if (newLen == 0) return emptyList()
            val oldLen = oldText.length
            if (oldLen == 0) return List(newLen) { activeInkColor }

            val safeOldColors = if (oldColors.size == oldLen) {
                oldColors
            } else {
                List(oldLen) { idx -> oldColors.getOrElse(idx) { activeInkColor } }
            }
            val safeCursorEnd = newCursorEnd.coerceIn(0, newLen)

            return if (newLen >= oldLen) {
                val added = newLen - oldLen
                val maxPrefix = (safeCursorEnd - added).coerceIn(0, oldLen)
                var prefixLen = 0
                while (prefixLen < maxPrefix && oldText[prefixLen] == newText[prefixLen]) {
                    prefixLen++
                }
                val maxSuffix = (newLen - prefixLen - added).coerceAtLeast(0).coerceAtMost(oldLen - prefixLen)
                var suffixLen = 0
                while (suffixLen < maxSuffix &&
                    oldText[oldLen - 1 - suffixLen] == newText[newLen - 1 - suffixLen]
                ) {
                    suffixLen++
                }
                val insertedLen = (newLen - prefixLen - suffixLen).coerceAtLeast(0)
                ArrayList<RibbonInkColor>(newLen).apply {
                    for (i in 0 until prefixLen) add(safeOldColors[i])
                    repeat(insertedLen) { add(activeInkColor) }
                    for (i in (oldLen - suffixLen) until oldLen) add(safeOldColors[i])
                }
            } else {
                val maxPrefix = safeCursorEnd.coerceIn(0, minOf(oldLen, newLen))
                var prefixLen = 0
                while (prefixLen < maxPrefix && oldText[prefixLen] == newText[prefixLen]) {
                    prefixLen++
                }
                val maxSuffix = minOf(oldLen - prefixLen, newLen - prefixLen)
                var suffixLen = 0
                while (suffixLen < maxSuffix &&
                    oldText[oldLen - 1 - suffixLen] == newText[newLen - 1 - suffixLen]
                ) {
                    suffixLen++
                }
                val middleLen = (newLen - prefixLen - suffixLen).coerceAtLeast(0)
                ArrayList<RibbonInkColor>(newLen).apply {
                    for (i in 0 until prefixLen) add(safeOldColors[i])
                    repeat(middleLen) { add(activeInkColor) }
                    for (i in (oldLen - suffixLen) until oldLen) add(safeOldColors[i])
                }
            }
        }
    }
}

enum class PaperBackgroundStyle(val label: String) {
    VINTAGE_SEPIA("Vintage Sepia"),
    CRISP_WHITE("Crisp White"),
    AGED_PARCHMENT("Aged Parchment")
}

@Entity(tableName = "typewriter_notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val ribbonColor: String = RibbonInkColor.BLACK.name,
    val updatedAt: Long = System.currentTimeMillis()
)
