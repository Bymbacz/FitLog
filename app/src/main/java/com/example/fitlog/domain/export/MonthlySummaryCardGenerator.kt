package com.example.fitlog.domain.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.fitlog.data.local.*
import com.example.fitlog.data.repository.ActivityInsights
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class ShareCardFormat(val widthPx: Int, val heightPx: Int) {
    STORIES_9_16(1080, 1920),
    POST_4_5(1080, 1350)
}

enum class ShareCardTheme(
    val label: String,
    val bgTopHex: String,
    val bgMidHex: String,
    val bgBottomHex: String,
    val cardFillHex: String,
    val cardBorderHex: String,
    val accentHex: String,
    val glowRed: Int,
    val glowGreen: Int,
    val glowBlue: Int
) {
    GRAPHITE_MINT(
        label = "Mint",
        bgTopHex = "#0B0F15",
        bgMidHex = "#111926",
        bgBottomHex = "#0A0E14",
        cardFillHex = "#161D29",
        cardBorderHex = "#263042",
        accentHex = "#2EE59D",
        glowRed = 46, glowGreen = 229, glowBlue = 157
    ),
    OCEAN_NIGHT(
        label = "Ocean",
        bgTopHex = "#070D19",
        bgMidHex = "#0E1B33",
        bgBottomHex = "#060B14",
        cardFillHex = "#111E36",
        cardBorderHex = "#22375C",
        accentHex = "#58A6FF",
        glowRed = 88, glowGreen = 166, glowBlue = 255
    ),
    EMBER_GOLD(
        label = "Ember",
        bgTopHex = "#140D09",
        bgMidHex = "#211610",
        bgBottomHex = "#0E0907",
        cardFillHex = "#241914",
        cardBorderHex = "#3E2B22",
        accentHex = "#F5A623",
        glowRed = 245, glowGreen = 166, glowBlue = 35
    ),
    AMOLED_PURE(
        label = "AMOLED",
        bgTopHex = "#000000",
        bgMidHex = "#07090C",
        bgBottomHex = "#000000",
        cardFillHex = "#11141A",
        cardBorderHex = "#222732",
        accentHex = "#2EE59D",
        glowRed = 46, glowGreen = 229, glowBlue = 157
    )
}

class MonthlySummaryCardGenerator(private val context: Context) {

    /**
     * Renderuje gotową bitmapę w pełnej rozdzielczości (1080×1920 lub 1080×1350)
     * zarówno do podglądu na żywo na ekranie, jak i do eksportu PNG.
     */
    suspend fun renderBitmap(
        yearMonth: YearMonth,
        format: ShareCardFormat,
        theme: ShareCardTheme,
        allWorkouts: List<WorkoutSessionWithDetails>,
        allMeasurements: List<BodyMeasurement>,
        allPhotos: List<ProgressPhoto>,
        insights: ActivityInsights,
        includePhotos: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = format.widthPx
        val h = format.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()

        val monthWorkouts = allWorkouts.filter { it.session.dateEpochDay in startDay..endDay }
        val monthWeights = allMeasurements
            .filter { it.dateEpochDay in startDay..endDay && it.weightKg != null }
            .sortedBy { it.dateEpochDay }

        val totalSessions = monthWorkouts.size
        val totalMinutes = monthWorkouts.sumOf { it.session.durationMinutes }
        val totalKcal = monthWorkouts.sumOf { it.session.caloriesBurned }
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        val durationStr = if (hours > 0) "${hours}h ${mins}m" else "${mins} min"

        val weightDeltaStr = if (monthWeights.size >= 2) {
            val delta = monthWeights.last().weightKg!! - monthWeights.first().weightKg!!
            val sign = if (delta > 0f) "+" else ""
            "$sign%.1f kg".format(delta)
        } else {
            monthWeights.lastOrNull()?.weightKg?.let { "%.1f kg".format(it) }
                ?: "${insights.dailyHabitStreak} dni"
        }
        val fourthTileLabel = when {
            monthWeights.size >= 2 -> "ZMIANA WAGI"
            monthWeights.isNotEmpty() -> "AKTUALNA WAGA"
            else -> "SERIA NAWYKÓW"
        }

        val accentInt = Color.parseColor(theme.accentHex)

        // 1. Tło: głęboki gradient z włączonym ditheringiem (eliminuje pierścienie kolorów)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            isDither = true
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.parseColor(theme.bgTopHex),
                    Color.parseColor(theme.bgMidHex),
                    Color.parseColor(theme.bgBottomHex)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        if (theme != ShareCardTheme.AMOLED_PURE) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
                isDither = true
                shader = RadialGradient(
                    w * 0.84f, h * 0.12f, w * 0.72f,
                    intArrayOf(
                        Color.argb(42, theme.glowRed, theme.glowGreen, theme.glowBlue),
                        Color.argb(14, theme.glowRed, theme.glowGreen, theme.glowBlue),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)
        }

        val padX = 72f
        val contentW = w - padX * 2f

        val poseGroup = allPhotos.filter { it.poseType == PoseType.FRONT }.sortedBy { it.dateEpochDay }
            .ifEmpty { allPhotos.sortedBy { it.dateEpochDay } }
        val afterPhoto = poseGroup.lastOrNull { it.dateEpochDay <= endDay } ?: poseGroup.lastOrNull()
        val beforePhoto = poseGroup.firstOrNull { it.id != afterPhoto?.id }
        val willDrawPhotos = includePhotos && beforePhoto != null && afterPhoto != null

        // Lepsze wyważenie pionowe w formacie 9:16, gdy nie ma sekcji zdjęć na dole
        var cursorY = when {
            format == ShareCardFormat.POST_4_5 -> 108f
            willDrawPhotos -> 148f
            else -> 250f
        }

        // 2. Nagłówek: Pigułka "FITLOG · PODSUMOWANIE" + Miesiąc i rok
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, theme.glowRed, theme.glowGreen, theme.glowBlue)
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 30f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeText = "FITLOG · PODSUMOWANIE"
        val badgeW = badgeTextPaint.measureText(badgeText) + 56f
        canvas.drawRoundRect(RectF(padX, cursorY, padX + badgeW, cursorY + 62f), 99f, 99f, badgePaint)
        canvas.drawText(badgeText, padX + 28f, cursorY + 42f, badgeTextPaint)

        cursorY += 135f
        val monthFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl", "PL"))
        val monthTitle = yearMonth.atDay(1).format(monthFmt).replaceFirstChar { it.uppercase() }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 76f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(monthTitle, padX, cursorY, titlePaint)
        cursorY += 64f

        // 3. Siatka Bento 2x2 z głównymi liczbami
        val tileGap = 28f
        val tileW = (contentW - tileGap) / 2f
        val tileH = if (format == ShareCardFormat.STORIES_9_16) 224f else 188f

        val tiles = listOf(
            Triple("TRENINGI", "$totalSessions", accentInt),
            Triple("CZAS AKTYWNOŚCI", durationStr, Color.parseColor("#58A6FF")),
            Triple("SPALONE KCAL", "$totalKcal", Color.parseColor("#F5A623")),
            Triple(fourthTileLabel, weightDeltaStr, Color.parseColor("#C084FC"))
        )

        tiles.forEachIndexed { idx, (label, value, accent) ->
            val col = idx % 2
            val row = idx / 2
            val left = padX + col * (tileW + tileGap)
            val top = cursorY + row * (tileH + tileGap)
            drawStatTile(canvas, RectF(left, top, left + tileW, top + tileH), label, value, accent, theme)
        }
        cursorY += 2 * tileH + tileGap + 44f

        // 4. Podział dyscyplin (pasek + top 4 sporty)
        val breakdown = monthWorkouts
            .groupBy { it.session.type }
            .map { (type, list) ->
                Triple(type, list.size, list.sumOf { it.session.durationMinutes })
            }
            .sortedByDescending { it.third }

        if (breakdown.isNotEmpty()) {
            val cardH = 126f + (breakdown.take(4).size * 56f)
            val cardRect = RectF(padX, cursorY, padX + contentW, cursorY + cardH)
            drawGlassCard(canvas, cardRect, theme)

            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8B949E")
                textSize = 26f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("PODZIAŁ AKTYWNOŚCI", padX + 36f, cursorY + 52f, sectionPaint)

            val barRect = RectF(padX + 36f, cursorY + 76f, padX + contentW - 36f, cursorY + 98f)
            val totalMinSafe = breakdown.sumOf { it.third }.coerceAtLeast(1).toFloat()
            val clipPath = Path().apply { addRoundRect(barRect, 99f, 99f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            var barX = barRect.left
            breakdown.forEach { (type, _, minsSport) ->
                val segW = barRect.width() * (minsSport.coerceAtLeast(1) / totalMinSafe)
                val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = workoutTypeColorInt(type) }
                canvas.drawRect(barX, barRect.top, barX + segW, barRect.bottom, segPaint)
                barX += segW
            }
            canvas.restore()

            var rowY = cursorY + 150f
            val rowNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#9BA3AF")
                textSize = 28f
                textAlign = Paint.Align.RIGHT
            }

            breakdown.take(4).forEach { (type, count, minsSport) ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = workoutTypeColorInt(type) }
                canvas.drawCircle(padX + 48f, rowY - 10f, 10f, dotPaint)
                canvas.drawText(type.label, padX + 76f, rowY, rowNamePaint)
                val pct = ((minsSport * 100f) / totalMinSafe).roundToInt().coerceAtLeast(1)
                val mh = minsSport / 60
                val mm = minsSport % 60
                val tStr = if (mh > 0) "${mh}h ${mm}m" else "${mm}m"
                canvas.drawText("$pct%  ·  $count×  ·  $tStr", padX + contentW - 36f, rowY, rowMetaPaint)
                rowY += 56f
            }

            cursorY += cardH + 36f
        }

        // 5. Opcjonalne zdjęcia Przed / Po
        if (willDrawPhotos) {
            val remainingSpace = h - cursorY - 130f
            if (remainingSpace >= 260f) {
                val photoGap = 24f
                val photoW = ((contentW - photoGap) / 2f).toInt()
                val photoH = remainingSpace.toInt().coerceAtMost(540)
                val dateFmt = DateTimeFormatter.ofPattern("d MMM yy", Locale("pl", "PL"))

                listOf(beforePhoto!! to 0, afterPhoto!! to 1).forEach { (photo, col) ->
                    val left = padX + col * (photoW + photoGap)
                    val rect = RectF(left, cursorY, left + photoW, cursorY + photoH)
                    val bmp = loadCroppedBitmap(photo, photoW, photoH)
                    if (bmp != null) {
                        val saveId = canvas.save()
                        val p = Path().apply { addRoundRect(rect, 32f, 32f, Path.Direction.CW) }
                        canvas.clipPath(p)
                        canvas.drawBitmap(bmp, left, cursorY, Paint(Paint.FILTER_BITMAP_FLAG))
                        bmp.recycle()

                        val pillRect = RectF(left + 18f, rect.bottom - 72f, left + 250f, rect.bottom - 18f)
                        canvas.drawRoundRect(pillRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(185, 11, 15, 21)
                        })
                        val lbl = LocalDate.ofEpochDay(photo.dateEpochDay).format(dateFmt)
                        canvas.drawText(
                            lbl,
                            left + 36f,
                            rect.bottom - 35f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = if (col == 1) accentInt else Color.WHITE
                                textSize = 26f
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                        )
                        canvas.restoreToCount(saveId)
                    }
                }
            }
        }

        // 6. Stopka z brandingiem FitLog i serią tygodniową
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7681")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val streakFooter = if (insights.weeklyWorkoutStreak > 0) {
            "Seria: ${insights.weeklyWorkoutStreak} tyg.  ·  FitLog"
        } else {
            "Wygenerowano w FitLog"
        }
        canvas.drawText(streakFooter, w / 2f, h - 62f, footerPaint)

        bitmap
    }

    suspend fun saveBitmapToCachePng(
        bitmap: Bitmap,
        yearMonth: YearMonth,
        format: ShareCardFormat
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "fitlog_summary_${yearMonth}_${format.name.lowercase()}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            outFile
        }
    }

    suspend fun saveBitmapToGallery(
        bitmap: Bitmap,
        yearMonth: YearMonth,
        format: ShareCardFormat
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "FitLog_${yearMonth}_${format.name.lowercase()}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FitLog")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Nie udało się utworzyć pliku w Galerii")

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Nie można zapisać obrazu")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Unit
        }
    }

    fun sharePngFile(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, "Udostępnij podsumowanie miesiąca").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun drawGlassCard(canvas: Canvas, rect: RectF, theme: ShareCardTheme) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(theme.cardFillHex) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(theme.cardBorderHex)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(rect, 34f, 34f, fill)
        canvas.drawRoundRect(rect, 34f, 34f, border)
    }

    private fun drawStatTile(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        accentColor: Int,
        theme: ShareCardTheme
    ) {
        drawGlassCard(canvas, rect, theme)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B949E")
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, rect.left + 32f, rect.top + 56f, labelPaint)
        canvas.drawText(value, rect.left + 32f, rect.bottom - 44f, valuePaint)
    }

    private fun workoutTypeColorInt(type: WorkoutType): Int = when (type) {
        WorkoutType.STRENGTH -> Color.parseColor("#2EE59D")
        WorkoutType.SWIMMING -> Color.parseColor("#2DD4BF")
        WorkoutType.CLIMBING -> Color.parseColor("#F5A623")
        WorkoutType.RUNNING -> Color.parseColor("#FB7185")
        WorkoutType.CYCLING -> Color.parseColor("#A78BFA")
        WorkoutType.HIKING -> Color.parseColor("#4ADE80")
        else -> Color.parseColor("#58A6FF")
    }

    private fun loadCroppedBitmap(photo: ProgressPhoto, targetW: Int, targetH: Int): Bitmap? {
        val raw = runCatching {
            if (photo.isExternalUri) {
                val uri = Uri.parse(photo.filePath)
                val dec = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: return null
                val orient = context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                rotateIfNeeded(dec, orient)
            } else {
                BitmapFactory.decodeFile(photo.filePath)
            }
        }.getOrNull() ?: return null

        val scale = max(targetW.toFloat() / raw.width, targetH.toFloat() / raw.height)
        val scaledW = raw.width * scale
        val scaledH = raw.height * scale
        val dx = (targetW - scaledW) / 2f
        val dy = (targetH - scaledH) / 2f

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(raw, Matrix().apply { postScale(scale, scale); postTranslate(dx, dy) }, Paint(Paint.FILTER_BITMAP_FLAG))
        raw.recycle()
        return out
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return bitmap
        val rot = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(deg) }, true)
        bitmap.recycle()
        return rot
    }
}