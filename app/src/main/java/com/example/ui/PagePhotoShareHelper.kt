package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.PaperBackgroundStyle
import com.example.data.RibbonInkColor
import java.io.File
import java.io.FileOutputStream
import java.util.Random

/**
 * Handles sharing a typewriter note either as plain text or as a clean, high-resolution
 * image of the page itself—rendering only the text on the chosen paper theme
 * with the typewriter font style and per-character ribbon ink colors.
 */
object PagePhotoShareHelper {

    fun shareNoteAsText(context: Context, title: String, content: String) {
        val shareText = content.ifBlank { title.ifBlank { "typo_" } }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "typo_ dispatch" })
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share typo_ text").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareNoteAsPageImage(
        context: Context,
        title: String,
        fullText: String,
        cursorPosition: Int,
        paperBackground: PaperBackgroundStyle,
        ribbonColor: RibbonInkColor,
        charInkColors: List<RibbonInkColor> = emptyList()
    ) {
        val bitmap = renderTypewriterPagePhotoBitmap(
            context = context,
            fullText = fullText,
            cursorPosition = cursorPosition,
            paperBackground = paperBackground,
            ribbonColor = ribbonColor,
            charInkColors = charInkColors
        )

        val sharedDir = File(context.cacheDir, "shared_pages").apply {
            if (!exists()) mkdirs()
        }
        sharedDir.listFiles()?.forEach { oldFile ->
            if (System.currentTimeMillis() - oldFile.lastModified() > 3600_000L) {
                oldFile.delete()
            }
        }

        val imageFile = File(sharedDir, "typo_page_${System.currentTimeMillis()}.png")
        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "typo_ page" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share typo_ page").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    private fun resolveAndroidColorInt(ink: RibbonInkColor): Int {
        return when (ink) {
            RibbonInkColor.BLACK -> 0xFF1C1E21.toInt()
            RibbonInkColor.NAVY_BLUE -> 0xFF1A437A.toInt()
            RibbonInkColor.VINTAGE_RED -> 0xFFA82424.toInt()
        }
    }

    fun renderTypewriterPagePhotoBitmap(
        context: Context,
        fullText: String,
        cursorPosition: Int,
        paperBackground: PaperBackgroundStyle,
        ribbonColor: RibbonInkColor,
        charInkColors: List<RibbonInkColor> = emptyList()
    ): Bitmap {
        val widthPx = 1080

        // Extract the 500-character page corresponding to the active cursor position
        val charsPerPage = 500
        val safeCursor = cursorPosition.coerceIn(0, fullText.length)
        val currentPageIndex = if (fullText.isEmpty()) {
            0
        } else {
            safeCursor.coerceAtMost((fullText.length - 1).coerceAtLeast(0)) / charsPerPage
        }
        val pageStartOffset = (currentPageIndex * charsPerPage).coerceIn(0, fullText.length)
        val pageEndOffset = ((currentPageIndex + 1) * charsPerPage).coerceIn(pageStartOffset, fullText.length)
        val pageText = if (fullText.isEmpty()) {
            ""
        } else {
            fullText.substring(pageStartOffset, pageEndOffset).trimEnd('\n', '\r')
        }

        // Load Special Elite typewriter font
        val typewriterTypeface: Typeface = try {
            ResourcesCompat.getFont(context, R.font.special_elite) ?: Typeface.MONOSPACE
        } catch (_: Exception) {
            Typeface.MONOSPACE
        }

        val inkColorInt = resolveAndroidColorInt(ribbonColor)

        val horizontalMarginPx = 96f
        val verticalMarginPx = 112f
        val textColumnWidthPx = (widthPx - horizontalMarginPx * 2f).toInt().coerceAtLeast(200)

        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = typewriterTypeface
            textSize = 44f
            letterSpacing = 0.04f
            color = if (pageText.isEmpty()) {
                (inkColorInt and 0x00FFFFFF) or (0x66 shl 24)
            } else {
                inkColorInt
            }
        }

        val displayBodyText: CharSequence = if (pageText.isBlank()) {
            context.getString(R.string.placeholder_body)
        } else {
            val spannable = SpannableString(pageText)
            var runStart = 0
            var runColor = charInkColors.getOrElse(pageStartOffset) { ribbonColor }
            for (i in 1 until pageText.length) {
                val c = charInkColors.getOrElse(pageStartOffset + i) { ribbonColor }
                if (c != runColor) {
                    spannable.setSpan(
                        ForegroundColorSpan(resolveAndroidColorInt(runColor)),
                        runStart,
                        i,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    runStart = i
                    runColor = c
                }
            }
            if (pageText.isNotEmpty()) {
                spannable.setSpan(
                    ForegroundColorSpan(resolveAndroidColorInt(runColor)),
                    runStart,
                    pageText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            spannable
        }

        val staticLayout = StaticLayout.Builder
            .obtain(displayBodyText, 0, displayBodyText.length, bodyTextPaint, textColumnWidthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(22f, 1.0f)
            .setIncludePad(false)
            .build()

        val minPageHeightPx = 1350
        val computedHeightPx = (verticalMarginPx * 2f + staticLayout.height).toInt().coerceAtLeast(minPageHeightPx)

        val bitmap = Bitmap.createBitmap(widthPx, computedHeightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Clean White Paper Background Theme Fill
        val paperThemeColorInt = 0xFFF6F6F3.toInt()
        canvas.drawColor(paperThemeColorInt)

        // 2. Subtle Matte Paper Grain Texture across the sheet
        val grainTile = createPhotoGrainTile(160)
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(grainTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            alpha = 225
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), computedHeightPx.toFloat(), grainPaint)

        // 3. Render the Typewritten Text in Special Elite Font
        canvas.save()
        canvas.translate(horizontalMarginPx, verticalMarginPx)
        staticLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    private fun createPhotoGrainTile(tileSize: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(tileSize, tileSize, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(tileSize * tileSize)
        val rng = Random(202509L)
        for (y in 0 until tileSize) {
            val rowOffset = y * tileSize
            for (x in 0 until tileSize) {
                val roll = rng.nextFloat()
                pixels[rowOffset + x] = when {
                    roll < 0.28f -> ((8 + rng.nextInt(14)) shl 24) or 0x0034373C
                    roll < 0.54f -> ((7 + rng.nextInt(13)) shl 24) or 0x00FFFFFF
                    roll < 0.562f -> ((24 + rng.nextInt(22)) shl 24) or 0x002A2C30
                    else -> 0x00000000
                }
            }
        }
        bitmap.setPixels(pixels, 0, tileSize, 0, 0, tileSize, tileSize)
        return bitmap
    }
}
