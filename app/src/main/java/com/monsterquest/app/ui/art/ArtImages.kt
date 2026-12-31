package com.monsterquest.app.ui.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import com.monsterquest.app.R

/**
 * Hand-drawn monster art (pictures, not shapes drawn in code). Loaded once
 * from the app's resources; [init] gives it the app to load from.
 */
object ArtImages {
    @Volatile private var app: Context? = null
    private val cache = HashMap<String, Bitmap?>()

    fun init(context: Context) {
        app = context.applicationContext
    }

    /** The picture for a species, or null when it's drawn in code (or the app isn't ready). */
    fun forSpecies(id: String): Bitmap? {
        val res = when (id) {
            "worldroot_colossus" -> R.drawable.monster_worldroot
            else -> return null
        }
        val ctx = app ?: return null
        return synchronized(cache) {
            cache.getOrPut(id) {
                runCatching { BitmapFactory.decodeResource(ctx.resources, res, BitmapFactory.Options().apply { inScaled = false }) }.getOrNull()
            }
        }
    }

    /**
     * Draws [bmp] fitted into [box] (keeping its shape, standing on the box's bottom).
     * [dim]: a flat silhouette in [tint] (not yet seen). [shiny]: its colours turned
     * round the wheel, as shiny monsters are.
     */
    fun draw(c: Canvas, bmp: Bitmap, box: RectF, dim: Boolean, shiny: Boolean, tint: Int) {
        val scale = minOf(box.width() / bmp.width, box.height() / bmp.height)
        val w = bmp.width * scale
        val h = bmp.height * scale
        val dst = RectF(box.centerX() - w / 2, box.bottom - h, box.centerX() + w / 2, box.bottom)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when {
            dim -> paint.colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
            shiny -> paint.colorFilter = ColorMatrixColorFilter(hueRotate(150f))
        }
        c.drawBitmap(bmp, null, dst, paint)
    }

    /** A colour matrix turning hues by [degrees]. */
    private fun hueRotate(degrees: Float): ColorMatrix {
        val r = Math.toRadians(degrees.toDouble())
        val cos = Math.cos(r).toFloat()
        val sin = Math.sin(r).toFloat()
        val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
        return ColorMatrix(
            floatArrayOf(
                lr + cos * (1 - lr) + sin * -lr, lg + cos * -lg + sin * -lg, lb + cos * -lb + sin * (1 - lb), 0f, 0f,
                lr + cos * -lr + sin * 0.143f, lg + cos * (1 - lg) + sin * 0.140f, lb + cos * -lb + sin * -0.283f, 0f, 0f,
                lr + cos * -lr + sin * -(1 - lr), lg + cos * -lg + sin * lg, lb + cos * (1 - lb) + sin * lb, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }
}
