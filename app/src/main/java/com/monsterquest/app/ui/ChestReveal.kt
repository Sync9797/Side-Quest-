package com.monsterquest.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.BoxReveal
import com.monsterquest.app.ui.art.AnimatedItemIcon
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.color
import com.monsterquest.core.Reward
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A chest opening: it shakes harder and harder, bursts open in light of its
 * rarity's colour, and what came out pops up one by one with its icon. Tap
 * anywhere to skip ahead; Collect closes it.
 */
@Composable
fun ChestReveal(reveal: BoxReveal, onCollect: () -> Unit) = RewardReveal(
    key = reveal,
    title = reveal.rarity.let { "Level ${it.level} ${it.label} box" },
    tint = reveal.rarity.color(),
    rewards = reveal.rewards,
    chest = true,
    button = "Collect",
    onDone = onCollect,
)

/**
 * What you got, on one screen: the [title], each reward popping in with its
 * icon, an optional [note] below, and one [button] to close it. With [chest],
 * a chest shakes and bursts open first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardReveal(
    key: Any,
    title: String,
    tint: Color,
    rewards: List<Reward>,
    chest: Boolean = false,
    note: String? = null,
    button: String = "Next",
    onDone: () -> Unit,
) {
    val open = remember(key) { Animatable(if (chest) 0f else 1f) }
    val shown = remember(key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val n = rewards.size
    LaunchedEffect(key) {
        open.animateTo(1f, tween(1_300, easing = LinearEasing))
        shown.animateTo(n.toFloat(), tween(180 * n.coerceAtLeast(1), easing = LinearEasing))
    }
    val p = open.value
    // Shaking (to 0.6), then it bursts (to 0.8), then the loot.
    val shake = if (p < 0.6f) sin(p * 70f) * 14f * (p / 0.6f) else 0f
    val burst = ((p - 0.6f) / 0.2f).coerceIn(0f, 1f)
    val done = p >= 1f && shown.value >= n
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                // Tap to skip ahead.
                scope.launch { open.snapTo(1f); shown.snapTo(n.toFloat()) }
            }
            .safeDrawingPadding()
            .testTag(if (chest) "chest-reveal" else "reward-reveal"),
        contentAlignment = Alignment.Center,
    ) {
        // Rays of the box's colour once it bursts.
        Canvas(Modifier.fillMaxSize()) {
            if (burst <= 0f) return@Canvas
            val c = Offset(size.width / 2, size.height * 0.3f)
            val r = size.minDimension * 0.55f
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.45f * burst), Color.Transparent), c, r), r, c)
            for (i in 0 until 14) {
                val a = i / 14f * 2 * PI.toFloat()
                drawLine(tint.copy(alpha = 0.3f * burst), c, c + Offset(cos(a), sin(a)) * (r * (0.5f + 0.5f * burst)), strokeWidth = if (i % 2 == 0) 5f else 2f)
            }
        }
        Column(
            Modifier.widthIn(max = 420.dp).padding(20.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            if (chest) GIcon(
                GameIcon.CHEST,
                Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        rotationZ = shake
                        val pop = 1f + 0.25f * sin(burst * PI.toFloat())
                        scaleX = pop
                        scaleY = pop
                    },
                tint,
            )
            Spacer(Modifier.height(12.dp))
            if (p >= 0.8f) Text("You found", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rewards.forEachIndexed { i, r ->
                    val a = if (p < 0.8f) 0f else (shown.value - i).coerceIn(0f, 1f)
                    val l = look(r)
                    Column(
                        Modifier
                            .widthIn(min = 84.dp, max = 96.dp)
                            .alpha(a)
                            .scale(0.5f + 0.5f * a)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .border(1.dp, l.color.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Items move the way they do in the Bag.
                        if (r is Reward.Items) AnimatedItemIcon(r.item, 40.dp) else GIcon(l.icon, Modifier.size(40.dp), l.color)
                        Spacer(Modifier.height(4.dp))
                        Text(l.text, fontSize = 11.sp, color = l.color, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            note?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            Button(onClick = onDone, enabled = done, modifier = Modifier.width(200.dp).testTag(if (chest) "chest-collect" else "reveal-next")) { Text(button) }
        }
    }
}
