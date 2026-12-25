package com.example.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.example.R
import com.example.domain.engine.SeededPuzzles
import com.example.domain.model.GameProgress
import com.example.ui.theme.CrownGridPalette
import com.example.ui.theme.NightPalette
import java.io.File
import java.io.FileOutputStream

object StatsCardShareExporter {

    private const val INSTAGRAM_STORY_ACTION = "com.instagram.share.ADD_TO_STORY"
    private const val INSTAGRAM_PACKAGE = "com.instagram.android"

    fun canShareToInstagramStory(context: Context): Boolean {
        val intent = Intent(INSTAGRAM_STORY_ACTION).apply {
            type = "image/png"
        }
        return context.packageManager.resolveActivity(intent, 0) != null
    }

    fun renderBitmap(
        context: Context,
        progress: GameProgress,
        format: ShareCardFormat,
        palette: CrownGridPalette = NightPalette,
    ): Bitmap {
        val w = format.widthPx.toFloat()
        val h = format.heightPx.toFloat()
        val bitmap = createBitmap(format.widthPx, format.heightPx)
        val canvas = Canvas(bitmap)

        val serifDisplay = ResourcesCompat.getFont(context, R.font.dm_serif_display) ?: Typeface.SERIF
        val serifText = ResourcesCompat.getFont(context, R.font.dm_serif_text) ?: Typeface.SERIF
        val jakarta = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        val bgTopArgb = palette.bgTopGradient.toArgb()
        val bgBottomArgb = palette.bg.toArgb()
        val cardArgb = palette.card.toArgb()
        val cardHighArgb = palette.cardHigh.toArgb()
        val strokeArgb = palette.stroke.toArgb()
        val textPrimaryArgb = palette.textPrimary.toArgb()
        val textSecondaryArgb = palette.textSecondary.toArgb()
        val textMutedArgb = palette.textMuted.toArgb()
        val goldArgb = palette.crownGold.toArgb()
        val goldBrightArgb = palette.crownGoldBright.toArgb()
        val emeraldArgb = palette.successEmerald.toArgb()
        val azureArgb = palette.hintAzure.toArgb()

        // 1. Background gradient + subtle ambient gold glow
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, bgTopArgb, bgBottomArgb, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.24f,
                w * 0.65f,
                palette.crownGold.copy(alpha = if (palette.isDark) 0.18f else 0.12f).toArgb(),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        // 2. Story-safe or Feed outer card container
        val isStory = format == ShareCardFormat.STORY_9_16
        val outerSidePad = 56f
        val outerVerticalPad = if (isStory) 220f else 56f
        val cardRect = RectF(outerSidePad, outerVerticalPad, w - outerSidePad, h - outerVerticalPad)

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardArgb }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = palette.crownGold.copy(alpha = 0.45f).toArgb()
        }
        canvas.drawRoundRect(cardRect, 42f, 42f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 42f, 42f, cardBorderPaint)

        val innerPad = 48f
        val left = cardRect.left + innerPad
        val right = cardRect.right - innerPad
        val contentWidth = right - left
        var cursorY = cardRect.top + innerPad

        // 3. Header: Mini 4x4 Jewel Board Emblem + Title + Solves Pill
        val emblemSize = 112f
        drawMiniBoardEmblem(
            canvas = canvas,
            bounds = RectF(left, cursorY, left + emblemSize, cursorY + emblemSize),
            palette = palette,
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifDisplay
            textSize = 56f
            color = textPrimaryArgb
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mono
            textSize = 21f
            letterSpacing = 0.08f
            color = goldArgb
        }
        val titleX = left + emblemSize + 24f
        canvas.drawText("Crown Grid", titleX, cursorY + 54f, titlePaint)
        canvas.drawText("PLAYER SCORECARD", titleX, cursorY + 92f, subtitlePaint)

        // Top-right Solves Pill
        val solvesLabel = "${progress.totalWins} SOLVED"
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mono
            textSize = 22f
            color = textPrimaryArgb
        }
        val pillTextWidth = pillTextPaint.measureText(solvesLabel)
        val pillWidth = pillTextWidth + 36f
        val pillRect = RectF(right - pillWidth, cursorY + 14f, right, cursorY + 62f)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardHighArgb }
        val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = strokeArgb
        }
        canvas.drawRoundRect(pillRect, 999f, 999f, pillBgPaint)
        canvas.drawRoundRect(pillRect, 999f, 999f, pillBorderPaint)
        canvas.drawText(
            solvesLabel,
            pillRect.left + 18f,
            pillRect.centerY() + 8f,
            pillTextPaint,
        )

        cursorY += emblemSize + if (isStory) 40f else 28f

        // 4. Hero KPI Row (Win Rate + Best Streaks)
        val kpiGap = 20f
        val kpiWidth = (contentWidth - kpiGap) / 2f
        val kpiHeight = if (isStory) 232f else 208f
        val leftKpiRect = RectF(left, cursorY, left + kpiWidth, cursorY + kpiHeight)
        val rightKpiRect = RectF(left + kpiWidth + kpiGap, cursorY, right, cursorY + kpiHeight)

        val kpiCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardHighArgb }
        val kpiBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = strokeArgb
        }
        canvas.drawRoundRect(leftKpiRect, 28f, 28f, kpiCardPaint)
        canvas.drawRoundRect(leftKpiRect, 28f, 28f, kpiBorderPaint)
        canvas.drawRoundRect(rightKpiRect, 28f, 28f, kpiCardPaint)
        canvas.drawRoundRect(rightKpiRect, 28f, 28f, kpiBorderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mono
            textSize = 21f
            letterSpacing = 0.06f
            color = textSecondaryArgb
        }
        val winRatePct = progress.overallWinRatePercent
        val winColor = when {
            winRatePct == null -> textMutedArgb
            winRatePct >= 75 -> emeraldArgb
            winRatePct >= 50 -> goldArgb
            else -> textPrimaryArgb
        }
        val bigMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifText
            textSize = 68f
            color = winColor
        }
        val subMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(jakarta, Typeface.NORMAL)
            textSize = 24f
            color = textSecondaryArgb
        }

        // Left KPI: Win Rate + Ratio Bar
        canvas.drawText("WIN RATE", leftKpiRect.left + 28f, leftKpiRect.top + 46f, labelPaint)
        canvas.drawText(
            winRatePct?.let { "$it%" } ?: "--",
            leftKpiRect.left + 28f,
            leftKpiRect.top + 118f,
            bigMetricPaint,
        )

        val trackRect = RectF(
            leftKpiRect.left + 28f,
            leftKpiRect.top + 140f,
            leftKpiRect.right - 28f,
            leftKpiRect.top + 152f,
        )
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = strokeArgb }
        canvas.drawRoundRect(trackRect, 999f, 999f, trackPaint)
        val ratio = (progress.overallWinRateRatio ?: 0f).coerceIn(0f, 1f)
        if (ratio > 0f) {
            val fillRect = RectF(
                trackRect.left,
                trackRect.top,
                trackRect.left + trackRect.width() * ratio,
                trackRect.bottom,
            )
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = winColor }
            canvas.drawRoundRect(fillRect, 999f, 999f, fillPaint)
        }
        canvas.drawText(
            "${progress.totalWins} won • ${progress.totalGamesPlayed} played",
            leftKpiRect.left + 28f,
            leftKpiRect.bottom - 26f,
            subMetricPaint,
        )

        // Right KPI: Best Streaks
        canvas.drawText("BEST STREAKS", rightKpiRect.left + 28f, rightKpiRect.top + 46f, labelPaint)
        val streakValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mono
            textSize = 38f
            color = goldBrightArgb
        }
        val streakTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(jakarta, Typeface.NORMAL)
            textSize = 23f
            color = textSecondaryArgb
        }
        val winStreakVal = "${progress.bestWinStreak}"
        val dailyStreakVal = "${progress.longestStreak}d"
        val maxStreakValWidth = maxOf(
            streakValuePaint.measureText(winStreakVal),
            streakValuePaint.measureText(dailyStreakVal),
        )
        val streakLabelX = rightKpiRect.left + 28f + maxStreakValWidth + 14f
        canvas.drawText(winStreakVal, rightKpiRect.left + 28f, rightKpiRect.top + 108f, streakValuePaint)
        canvas.drawText("Win Streak", streakLabelX, rightKpiRect.top + 105f, streakTagPaint)

        canvas.drawText(dailyStreakVal, rightKpiRect.left + 28f, rightKpiRect.top + 162f, streakValuePaint)
        canvas.drawText("Daily Streak", streakLabelX, rightKpiRect.top + 159f, streakTagPaint)

        cursorY += kpiHeight + if (isStory) 42f else 28f

        // 5. Played Difficulty Tiers Breakdown
        val played = StatsShareFormatter.playedTiers(progress)
        canvas.drawText("DIFFICULTY BREAKDOWN", left, cursorY + 24f, labelPaint)
        cursorY += 42f

        val rowHeight = if (isStory) 132f else 112f
        val rowGap = if (isStory) 18f else 14f

        if (played.isEmpty()) {
            val emptyRect = RectF(left, cursorY, right, cursorY + rowHeight)
            canvas.drawRoundRect(emptyRect, 24f, 24f, kpiCardPaint)
            canvas.drawRoundRect(emptyRect, 24f, 24f, kpiBorderPaint)
            canvas.drawText(
                "Finish a 5×5–8×8 puzzle to unlock tier stats",
                emptyRect.left + 28f,
                emptyRect.centerY() + 8f,
                subMetricPaint,
            )
        } else {
            played.forEach { (tier, stats) ->
            val rowRect = RectF(left, cursorY, right, cursorY + rowHeight)
            canvas.drawRoundRect(rowRect, 24f, 24f, kpiCardPaint)
            canvas.drawRoundRect(rowRect, 24f, 24f, kpiBorderPaint)

            val regionColor = palette.regionPalette[tier.ordinal % palette.regionPalette.size]
            val accentArgb = regionColor.toArgb()
            val badgeRect = RectF(
                rowRect.left + 22f,
                rowRect.centerY() - 34f,
                rowRect.left + 98f,
                rowRect.centerY() + 34f,
            )
            val badgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = regionColor.copy(alpha = if (palette.isDark) 0.25f else 0.78f).toArgb()
            }
            val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = accentArgb
            }
            canvas.drawRoundRect(badgeRect, 18f, 18f, badgeFillPaint)
            canvas.drawRoundRect(badgeRect, 18f, 18f, badgeBorderPaint)

            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = mono
                textSize = 24f
                textAlign = Paint.Align.CENTER
                color = textPrimaryArgb
            }
            canvas.drawText(
                tier.gridLabel,
                badgeRect.centerX(),
                badgeRect.centerY() + 8f,
                badgeTextPaint,
            )

            val tierNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(jakarta, Typeface.BOLD)
                textSize = 30f
                color = textPrimaryArgb
            }
            val tierSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(jakarta, Typeface.NORMAL)
                textSize = 22f
                color = textSecondaryArgb
            }
            val tierTextX = badgeRect.right + 22f
            canvas.drawText(tier.title, tierTextX, rowRect.centerY() - 6f, tierNamePaint)
            val tierWinRate = stats.winRatePercent?.let { "$it% win" } ?: "--"
            canvas.drawText(
                "${stats.wins} won • $tierWinRate",
                tierTextX,
                rowRect.centerY() + 26f,
                tierSubPaint,
            )

            // Right-side Avg & Best Time columns
            val timeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = mono
                textSize = 18f
                textAlign = Paint.Align.RIGHT
                color = textMutedArgb
            }
            val avgValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = mono
                textSize = 28f
                textAlign = Paint.Align.RIGHT
                color = azureArgb
            }
            val bestValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = mono
                textSize = 28f
                textAlign = Paint.Align.RIGHT
                color = goldArgb
            }

            val bestX = rowRect.right - 26f
            val avgX = bestX - 165f
            canvas.drawText("AVG", avgX, rowRect.centerY() - 10f, timeLabelPaint)
            canvas.drawText(
                stats.averageSolveSeconds?.let(::formatDuration) ?: "--",
                avgX,
                rowRect.centerY() + 24f,
                avgValPaint,
            )
            canvas.drawText("BEST", bestX, rowRect.centerY() - 10f, timeLabelPaint)
            canvas.drawText(
                stats.bestTimeSeconds?.let(::formatDuration) ?: "--",
                bestX,
                rowRect.centerY() + 24f,
                bestValPaint,
            )

            cursorY += rowHeight + rowGap
        }
        }

        // 6. Bottom Growth Hook Footer (pinned cleanly inside card bottom)
        val footerDividerY = cardRect.bottom - innerPad - 122f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeArgb
            strokeWidth = 2f
        }
        canvas.drawLine(left, footerDividerY, right, footerDividerY, dividerPaint)

        val hookPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(jakarta, Typeface.BOLD)
            textSize = 28f
            color = textPrimaryArgb
        }
        val hookText = StatsShareFormatter.buildChallengeHook(progress)
        val hookLayout = StaticLayout.Builder.obtain(
            hookText,
            0,
            hookText.length,
            hookPaint,
            contentWidth.toInt(),
        ).setMaxLines(2).build()

        canvas.withTranslation(left, footerDividerY + 20f) {
            hookLayout.draw(this)
        }

        val brandFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mono
            textSize = 22f
            color = goldArgb
        }
        canvas.drawText(
            "Search \"Crown Grid\" on Android  •  #CrownGrid",
            left,
            cardRect.bottom - innerPad + 2f,
            brandFooterPaint,
        )

        return bitmap
    }

    fun exportBitmapToUri(
        context: Context,
        bitmap: Bitmap,
        format: ShareCardFormat,
        palette: CrownGridPalette = NightPalette,
    ): Uri {
        val dir = File(context.cacheDir, "shares").apply { mkdirs() }
        val file = File(
            dir,
            "crown_grid_stats_${format.name.lowercase()}_${palette.resolvedTheme.name.lowercase()}.png",
        )
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun launchImageShareChooser(
        context: Context,
        uri: Uri,
        captionText: String,
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, captionText)
            clipData = ClipData.newUri(context.contentResolver, "Crown Grid Scorecard", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Crown Grid Scorecard").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun launchInstagramStory(
        context: Context,
        uri: Uri,
        fallbackCaption: String,
        palette: CrownGridPalette = NightPalette,
    ) {
        val bgHex = String.format("#%06X", 0xFFFFFF and palette.bg.toArgb())
        val igIntent = Intent(INSTAGRAM_STORY_ACTION).apply {
            setDataAndType(uri, "image/png")
            putExtra("top_background_color", bgHex)
            putExtra("bottom_background_color", bgHex)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.grantUriPermission(
                INSTAGRAM_PACKAGE,
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            context.startActivity(igIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            launchImageShareChooser(context, uri, fallbackCaption)
        }
    }

    fun launchTextShareChooser(
        context: Context,
        text: String,
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Crown Grid Stats").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawMiniBoardEmblem(
        canvas: Canvas,
        bounds: RectF,
        palette: CrownGridPalette,
    ) {
        val board = SeededPuzzles.tutorialBoard
        val gap = 4f
        val cellSize = (bounds.width() - gap * (board.size - 1)) / board.size
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val crownOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            strokeJoin = Paint.Join.ROUND
            color = palette.crownOutline.toArgb()
        }
        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = palette.boardBorderColor.toArgb()
        }
        val crownTopArgb = palette.crownFillTop.toArgb()
        val crownBottomArgb = palette.crownFillBottom.toArgb()

        for (r in 0 until board.size) {
            val crownCol = board.solution[r]
            for (c in 0 until board.size) {
                val region = board.regions[r * board.size + c]
                val x = bounds.left + c * (cellSize + gap)
                val y = bounds.top + r * (cellSize + gap)
                val rect = RectF(x, y, x + cellSize, y + cellSize)
                cellPaint.color = palette.regionPalette[region % palette.regionPalette.size].toArgb()
                canvas.drawRoundRect(rect, 5f, 5f, cellPaint)
                canvas.drawRoundRect(rect, 5f, 5f, tileStroke)

                if (c == crownCol) {
                    val pad = cellSize * 0.24f
                    val cx = rect.centerX()
                    val cy = rect.centerY()
                    val half = (cellSize - pad * 2f) * 0.5f
                    val crownPath = Path().apply {
                        moveTo(cx - half, cy + half * 0.72f)
                        lineTo(cx - half, cy - half * 0.35f)
                        lineTo(cx - half * 0.42f, cy + half * 0.1f)
                        lineTo(cx, cy - half * 0.72f)
                        lineTo(cx + half * 0.42f, cy + half * 0.1f)
                        lineTo(cx + half, cy - half * 0.35f)
                        lineTo(cx + half, cy + half * 0.72f)
                        close()
                    }
                    crownPaint.shader = LinearGradient(
                        cx,
                        cy - half * 0.72f,
                        cx,
                        cy + half * 0.72f,
                        crownTopArgb,
                        crownBottomArgb,
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawPath(crownPath, crownOutlinePaint)
                    canvas.drawPath(crownPath, crownPaint)
                }
            }
        }
    }
}
