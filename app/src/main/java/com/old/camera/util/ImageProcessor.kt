package com.old.camera.util

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

object ImageProcessor {

    enum class CameraType(val displayName: String, val icon: ImageVector, val year: String) {
        SEPIA("1920s Sepia", Icons.Default.HistoryEdu, "1922"),
        BW_GRAIN("1940s B&W", Icons.Default.Portrait, "1945"),
        KODAK_70S("1970s Kodak", Icons.Default.CameraRoll, "1972"),
        POLAROID("Polaroid", Icons.Default.PhotoCamera, "1980"),
        VINTAGE_LOMO("Lomo", Icons.Default.Style, "1990"),
        TECH_90S("90s Tech", Icons.Default.Movie, "1995"),
        DAGUERREOTYPE("Daguerre", Icons.Default.Timer, "1839"),
        PENTAX_AP("Pentax AP", Icons.Default.Camera, "1957"),
        BOLTAX_I("Boltax I", Icons.Default.FilterFrames, "1938"),
        ADLOFF_NOVA("Adloff Nova", Icons.Default.Photo, "1938"),
        KIEV_II("Kiev II", Icons.Default.ViewInAr, "1953"),
        ENSIGN_MIDGET("Ensign Midget", Icons.Default.CropOriginal, "1934"),
        MERCURY_I("Mercury I", Icons.Default.FilterTiltShift, "1938"),
        EXAKTA_IA("Exakta Ia", Icons.Default.PhotoSizeSelectLarge, "1933"),
        ASAHIFLEX_IA("Asahiflex Ia", Icons.Default.PanoramaHorizontal, "1953"),
        TICKA("Ticka", Icons.Default.Watch, "1905"),
        LE_FRANCEVILLE("Le Franceville", Icons.Default.Layers, "1908"),
        MINI_FEX("Mini-Fex", Icons.Default.Search, "1933"),
        CONTAFLEX_TLR("Contaflex TLR", Icons.Default.Flip, "1936"),
        CALYPSO("Calypso", Icons.Default.Waves, "1960"),
        MECAFLEX("Mecaflex", Icons.Default.Square, "1958"),
        WIDELUX_F6("Widelux F6", Icons.Default.Panorama, "1964"),
        CYCLOPE("Cyclope", Icons.Default.Visibility, "1952"),
        MECILUX("Mecilux", Icons.Default.Lightbulb, "1955")
    }

    suspend fun applyVintageFilters(original: Bitmap, type: CameraType): Bitmap = withContext(Dispatchers.Default) {
        val width = original.width
        val height = original.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Apply Color Matrix (Live Filter base)
        val cm = ColorMatrix(getColorMatrix(type))
        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(original, 0f, 0f, paint)
        paint.colorFilter = null

        // 2. Add Grain (Post-process only)
        val grainDensity = when(type) {
            CameraType.DAGUERREOTYPE, CameraType.MINI_FEX -> 0.25f
            CameraType.BW_GRAIN, CameraType.TICKA, CameraType.ENSIGN_MIDGET -> 0.15f
            else -> 0.05f
        }
        applyGrainOverlay(canvas, width, height, grainDensity)

        // 3. Add Vignette
        val vignetteStrength = when(type) {
            CameraType.DAGUERREOTYPE, CameraType.TICKA, CameraType.LE_FRANCEVILLE -> 1.5f
            CameraType.VINTAGE_LOMO, CameraType.MINI_FEX -> 1.2f
            else -> 0.8f
        }
        applyVignetteOverlay(canvas, width, height, vignetteStrength)

        // 4. Special Effects
        if (type == CameraType.TECH_90S) {
            applyScanlinesOverlay(canvas, width, height)
        }

        result
    }

    private fun applyGrainOverlay(canvas: Canvas, w: Int, h: Int, density: Float) {
        val paint = Paint()
        val random = Random(System.currentTimeMillis())
        repeat((w * h * density).toInt() / 10) {
            val x = random.nextInt(w).toFloat()
            val y = random.nextInt(h).toFloat()
            paint.color = Color.argb(random.nextInt(30, 80), 128, 128, 128)
            canvas.drawPoint(x, y, paint)
        }
    }

    private fun applyVignetteOverlay(canvas: Canvas, w: Int, h: Int, strength: Float) {
        val radius = (w.coerceAtMost(h) * 1.2f)
        val gradient = RadialGradient(
            w / 2f, h / 2f, radius,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.BLACK),
            floatArrayOf(0f, 0.7f - (strength * 0.1f), 1.0f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint()
        paint.shader = gradient
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun applyScanlinesOverlay(canvas: Canvas, w: Int, h: Int) {
        val paint = Paint().apply {
            color = Color.argb(40, 0, 0, 0)
            strokeWidth = 2f
        }
        for (i in 0 until h step 6) {
            canvas.drawLine(0f, i.toFloat(), w.toFloat(), i.toFloat(), paint)
        }
    }

    fun getColorMatrix(type: CameraType): FloatArray {
        return when (type) {
            CameraType.SEPIA, CameraType.TICKA -> floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraType.BW_GRAIN, CameraType.BOLTAX_I, CameraType.ADLOFF_NOVA, 
            CameraType.KIEV_II, CameraType.ENSIGN_MIDGET, CameraType.MERCURY_I, 
            CameraType.EXAKTA_IA, CameraType.DAGUERREOTYPE, CameraType.MINI_FEX, 
            CameraType.CONTAFLEX_TLR, CameraType.LE_FRANCEVILLE, CameraType.MECILUX -> {
                val contrast = if (type == CameraType.DAGUERREOTYPE) 1.8f else 1.4f
                val t = -128f * (contrast - 1)
                floatArrayOf(
                    0.213f * contrast, 0.715f * contrast, 0.072f * contrast, 0f, t,
                    0.213f * contrast, 0.715f * contrast, 0.072f * contrast, 0f, t,
                    0.213f * contrast, 0.715f * contrast, 0.072f * contrast, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            }
            CameraType.KODAK_70S, CameraType.PENTAX_AP, CameraType.ASAHIFLEX_IA, 
            CameraType.CYCLOPE, CameraType.MECAFLEX -> floatArrayOf(
                1.1f, 0f, 0f, 0f, 10f,
                0f, 1.0f, 0f, 0f, 10f,
                0f, 0f, 0.8f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraType.POLAROID -> floatArrayOf(
                1.1f, 0f, 0f, 0f, 0f,
                0f, 1.0f, 0f, 0f, 0f,
                0f, 0f, 0.8f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraType.VINTAGE_LOMO -> floatArrayOf(
                1.2f, 0.1f, 0f, 0f, 0f,
                0f, 1.1f, 0f, 0f, 0f,
                0.1f, 0f, 1.3f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraType.TECH_90S, CameraType.CALYPSO -> floatArrayOf(
                0.9f, 0f, 0f, 0f, 0f,
                0f, 1.0f, 0f, 0f, 0f,
                0f, 0f, 1.2f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
            CameraType.WIDELUX_F6 -> {
                val contrast = 1.3f
                val t = -128f * (contrast - 1)
                floatArrayOf(
                    contrast, 0f, 0f, 0f, t,
                    0f, contrast, 0f, 0f, t,
                    0f, 0f, contrast, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            }
        }
    }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        val name = "OldCamera_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/OldCamera")
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        uri?.let {
            resolver.openOutputStream(it)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            uri
        }
    }
}
