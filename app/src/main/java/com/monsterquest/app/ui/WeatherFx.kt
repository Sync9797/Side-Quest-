package com.monsterquest.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.monsterquest.app.ui.art.ArtQuality
import com.monsterquest.core.Weather
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/** Seconds between lightning strikes in a rainstorm (each one lands somewhere in its window). */
private const val LIGHTNING_EVERY = 7f
private const val FLASH_SECONDS = 0.35f

/**
 * The battle's weather over its backdrop: in Rain, dark storm clouds roll
 * across the top, rain streaks down and lightning now and then lights the
 * sky; in Drought, a hot haze, a glaring sun and heat shimmer near the
 * ground; in a Sandstorm, a tan haze with billowing dust and grit blowing
 * sideways; in a Miasma, a sickly fog with bubbles rising. Rain, Drought,
 * Sandstorm and Miasma grow heavier at each level. Clear weather draws nothing. Held still in screenshot tests, and
 * lighter (fewer drops, no flashes) on low-end art quality.
 */
@Composable
fun WeatherFx(weather: Weather, modifier: Modifier = Modifier, level: Int = 1) {
    if (weather == Weather.CLEAR) return
    val still = ArtQuality.stillForTests
    var t by remember { mutableFloatStateOf(2.5f) }
    LaunchedEffect(weather, still) {
        if (still) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = 2.5f + (it - start) / 1_000_000_000f }
    }
    val reduced = ArtQuality.reduced
    Canvas(modifier) {
        when (weather) {
            Weather.RAIN -> storm(t, reduced, flashes = !still && !reduced, level = level)
            Weather.DROUGHT -> drought(t, level)
            Weather.SANDSTORM -> sandstorm(t, reduced, level)
            Weather.MIASMA -> miasma(t, reduced, level)
            Weather.CLEAR -> Unit
        }
    }
}

private fun DrawScope.storm(t: Float, reduced: Boolean, flashes: Boolean, level: Int = 1) {
    // A heavy, darkened sky.
    drawRect(Brush.verticalGradient(0f to Color(0xCC1A2030), 0.45f to Color(0x661A2030), 1f to Color(0x331A2030)))

    // Lightning: a white flash over everything and a bolt from the clouds.
    if (flashes) {
        val every = LIGHTNING_EVERY / level
        val cycle = floor(t / every).toInt()
        val r = Random(cycle * 31 + 7)
        val at = cycle * every + r.nextFloat() * (every - FLASH_SECONDS).coerceAtLeast(0.1f)
        val since = t - at
        if (since in 0f..FLASH_SECONDS) {
            // Two quick pulses, the way real lightning flickers.
            val k = since / FLASH_SECONDS
            val a = if (k < 0.3f) 1f - k / 0.3f else (1f - k) * 0.7f
            drawRect(Color.White.copy(alpha = 0.35f * a))
            stormBolt(r, a)
        }
    }

    // Rolling clouds: three bands, the far ones slower and paler.
    val bands = listOf(
        Triple(Color(0xFF3A4152), 0.06f, 9f),
        Triple(Color(0xFF2C3242), 0.12f, 14f),
        Triple(Color(0xFF20252F), 0.17f, 22f),
    )
    bands.forEachIndexed { i, (color, y, speed) ->
        val r = Random(101 + i)
        val count = 4
        val span = size.width * 1.6f
        repeat(count) { k ->
            val s = size.width * (0.09f + r.nextFloat() * 0.06f)
            val base = span * k / count + r.nextFloat() * size.width * 0.2f
            val x = ((base + t * speed) % span) - size.width * 0.3f
            val c = Offset(x, size.height * (y + r.nextFloat() * 0.05f))
            drawCircle(color, s, c)
            drawCircle(color, s * 0.85f, c + Offset(s * 1.0f, s * 0.2f))
            drawCircle(color, s * 0.75f, c - Offset(s * 0.95f, -s * 0.25f))
            drawCircle(color, s * 0.7f, c + Offset(s * 0.3f, -s * 0.5f))
        }
    }

    // Rain: slanted streaks falling at a few speeds.
    // Heavier rain at each level.
    val drops = (if (reduced) 45 else 110) * (2 + level) / 3
    val r = Random(55)
    val slant = 0.22f
    repeat(drops) {
        val near = r.nextFloat()
        val len = size.height * (0.025f + near * 0.03f)
        val speed = size.height * (0.9f + near * 0.8f)
        val travel = size.height + len
        val y = ((r.nextFloat() * travel + t * speed) % travel) - len
        val x = ((r.nextFloat() * size.width * 1.3f + y * slant) % (size.width * 1.3f)) - size.width * 0.15f
        drawLine(
            Color(0xFFB8CCE8).copy(alpha = 0.25f + near * 0.35f),
            Offset(x, y), Offset(x + len * slant, y + len),
            strokeWidth = 1.5f + near * 1.5f, cap = StrokeCap.Round,
        )
    }

    // Splashes along the ground.
    repeat(if (reduced) 6 else 14) {
        val phase = (r.nextFloat() + t * (1.2f + r.nextFloat())) % 1f
        val x = size.width * r.nextFloat()
        val y = size.height * (0.9f + r.nextFloat() * 0.08f)
        val w = 6f + phase * 18f
        drawOval(
            Color(0xFFB8CCE8).copy(alpha = 0.35f * (1f - phase)),
            Offset(x - w / 2, y - w / 6), androidx.compose.ui.geometry.Size(w, w / 3),
            style = Stroke(width = 1.5f),
        )
    }
}

private fun DrawScope.stormBolt(r: Random, alpha: Float) {
    var x = size.width * (0.15f + r.nextFloat() * 0.7f)
    var y = size.height * 0.12f
    val p = Path().apply { moveTo(x, y) }
    while (y < size.height * 0.55f) {
        x += (r.nextFloat() - 0.5f) * size.width * 0.08f
        y += size.height * (0.04f + r.nextFloat() * 0.04f)
        p.lineTo(x, y)
    }
    drawPath(p, Color(0xFF9EC2FF).copy(alpha = 0.5f * alpha), style = Stroke(width = 10f, cap = StrokeCap.Round))
    drawPath(p, Color.White.copy(alpha = 0.95f * alpha), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
}

private fun DrawScope.drought(t: Float, level: Int = 1) {
    // A hot, hazy sky, hotter at each level.
    drawRect(Brush.verticalGradient(0f to Color(0x66FF9A3C), 0.5f to Color(0x22FFB46A), 1f to Color(0x33C27A2E)))
    if (level >= 2) drawRect(Color(0xFFFF6A2A).copy(alpha = 0.08f * (level - 1)))
    // The glaring sun, breathing slowly.
    val pulse = 1f + 0.06f * sin(t * 1.3f)
    val c = Offset(size.width * 0.82f, size.height * 0.1f)
    val radius = size.width * 0.32f * pulse
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFE7A0), Color(0x33FFC060), Color.Transparent), center = c, radius = radius), radius, c)
    drawCircle(Color(0xCCFFF2C8), size.width * 0.05f, c)
    // Heat shimmer: faint wavy lines rising off the ground.
    repeat(7) { i ->
        val baseY = size.height * (0.97f - i * 0.05f)
        val rise = (t * 12f + i * 9f) % (size.height * 0.05f)
        val y0 = baseY - rise
        val p = Path()
        val steps = 24
        for (s in 0..steps) {
            val x = size.width * s / steps
            val y = y0 + sin((s / steps.toFloat()) * 4f * PI.toFloat() + t * 2.2f + i) * 4f
            if (s == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        drawPath(p, Color(0xFFFFE2B0).copy(alpha = 0.10f + 0.04f * (7 - i) / 7f), style = Stroke(width = 2f))
    }
}

private fun DrawScope.sandstorm(t: Float, reduced: Boolean, level: Int = 1) {
    // A thick, dusty sky, heaviest near the ground.
    drawRect(Brush.verticalGradient(0f to Color(0x66B88A4E), 0.6f to Color(0x80A87A44), 1f to Color(0xAA8C6234)))
    if (level >= 2) drawRect(Color(0xFF9A6A30).copy(alpha = 0.1f * (level - 1)))
    // Billowing dust clouds rolling across fast.
    val r = Random(77)
    repeat((if (reduced) 4 else 7) + level) { i ->
        val span = size.width * 1.8f
        val speed = size.width * (0.18f + r.nextFloat() * 0.12f)
        val x = ((r.nextFloat() * span + t * speed) % span) - size.width * 0.4f
        val y = size.height * (0.15f + r.nextFloat() * 0.75f)
        val w = size.width * (0.35f + r.nextFloat() * 0.3f)
        val h = size.height * (0.06f + r.nextFloat() * 0.05f)
        val wobble = sin(t * 1.7f + i) * h * 0.2f
        drawOval(
            Brush.radialGradient(listOf(Color(0x55D9B47A), Color.Transparent), center = Offset(x + w / 2, y + wobble + h / 2), radius = w / 2),
            Offset(x, y + wobble), androidx.compose.ui.geometry.Size(w, h),
        )
    }
    // Grit: short streaks blown almost sideways.
    val grains = (if (reduced) 60 else 150) * (2 + level) / 3
    repeat(grains) {
        val near = r.nextFloat()
        val len = size.width * (0.015f + near * 0.035f)
        val speed = size.width * (0.8f + near * 1.2f)
        val travel = size.width + len
        val x = ((r.nextFloat() * travel + t * speed) % travel) - len
        val baseY = r.nextFloat() * size.height
        val y = baseY + sin(t * 3f + baseY) * 6f + (x / size.width) * size.height * 0.04f
        drawLine(
            Color(0xFFE8CFA0).copy(alpha = 0.2f + near * 0.35f),
            Offset(x, y), Offset(x + len, y + len * 0.12f),
            strokeWidth = 1f + near * 1.8f, cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.miasma(t: Float, reduced: Boolean, level: Int) {
    // A sickly green-violet sky, thicker at each level.
    val thick = 0.7f + 0.3f * level
    drawRect(Brush.verticalGradient(0f to Color(0xFF3A2650).copy(alpha = 0.45f * thick), 0.6f to Color(0xFF2E4A2A).copy(alpha = 0.3f * thick), 1f to Color(0xFF4A6A2E).copy(alpha = 0.45f * thick)))
    // Slow fog banks drifting both ways.
    val r = Random(91)
    repeat((if (reduced) 4 else 7) + level) { i ->
        val dir = if (i % 2 == 0) 1f else -1f
        val span = size.width * 1.8f
        val speed = size.width * (0.03f + r.nextFloat() * 0.04f)
        val raw = (r.nextFloat() * span + dir * t * speed) % span
        val x = (if (raw < 0) raw + span else raw) - size.width * 0.4f
        val y = size.height * (0.1f + r.nextFloat() * 0.85f)
        val w = size.width * (0.4f + r.nextFloat() * 0.4f)
        val h = size.height * (0.07f + r.nextFloat() * 0.06f)
        val tint = if (r.nextBoolean()) Color(0xFF9B7FD0) else Color(0xFF8FC46A)
        drawOval(
            Brush.radialGradient(listOf(tint.copy(alpha = 0.22f * thick), Color.Transparent), center = Offset(x + w / 2, y + h / 2), radius = w / 2),
            Offset(x, y), androidx.compose.ui.geometry.Size(w, h),
        )
    }
    // Bubbles rising off the ground and popping.
    repeat((if (reduced) 8 else 18) * level) {
        val speed = 0.12f + r.nextFloat() * 0.18f
        val phase = (r.nextFloat() + t * speed) % 1f
        val x = size.width * r.nextFloat() + sin(t * 2f + it) * 8f
        val y = size.height * (1f - phase * 0.7f)
        val radius = 3f + r.nextFloat() * 7f
        drawCircle(Color(0xFFB4E08A).copy(alpha = 0.45f * (1f - phase)), radius, Offset(x, y), style = Stroke(width = 1.5f))
    }
}
