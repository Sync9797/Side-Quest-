package com.monsterquest.app.ui

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.monsterquest.app.GameViewModel
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon

/**
 * Walking mode: the game keeps going in the background while you walk.
 * Swipe home or lock the phone; a live notification (the Now Bar on Samsung)
 * shows your steps this walk, and "Ambushed!" when a monster leaps out.
 * This screen says so, with the walk so far, and ends the walk.
 */
@Composable
fun BatterySaverOverlay(vm: GameViewModel) {
    val activity = LocalContext.current as? Activity
    val context = LocalContext.current
    // Back steps out of the game instead of closing it (closing would end the walk).
    BackHandler { activity?.moveTaskToBack(true) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val pulse by rememberInfiniteTransition(label = "walk").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse",
    )
    val s = vm.state
    val visitor = com.monsterquest.core.GameEngine.activeVisitors(s, now).firstOrNull()
    val walked = ((now - com.monsterquest.app.walk.WalkService.startMs) / 60_000).coerceAtLeast(0)
    Surface(Modifier.fillMaxSize().testTag("walking_mode"), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 480.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GIcon(GameIcon.WALK, Modifier.size(64.dp).alpha(pulse), Mint)
                Spacer(Modifier.height(12.dp))
                Text("Walking mode", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    "%,d steps this walk · %d min".format(vm.walkSteps, walked),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    "Swipe home or lock your phone and start walking. The game keeps going in the background: your steps show in the live notification (the Now Bar on Samsung), and if a monster leaps out it changes to Ambushed! and the phone buzzes. Tap it to fight.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                visitor?.let {
                    Text(
                        "A rare ${it.species.name} is out looking for you.",
                        textAlign = TextAlign.Center,
                        color = Gold,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(onClick = { activity?.moveTaskToBack(true) }, modifier = Modifier.fillMaxWidth().testTag("walk_go_home")) { Text("Go to home screen") }
                OutlinedButton(onClick = { vm.batterySaver = false }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("walk_end")) { Text("End walk") }
                Text(
                    com.monsterquest.app.walk.WalkService.diagnose(context),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp).testTag("walk_status"),
                )
                if (vm.saverByFlip) {
                    Text("Turn your phone upright to end the walk.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/**
 * Watches which way the phone faces while the map is open. Holding it upside
 * down (top pointing at the ground) for a moment turns on walking mode;
 * turning it back upright turns it off. Uses the gravity sensor (gyroscope and
 * accelerometer fused), or the plain accelerometer on phones without one.
 */
@Composable
fun UpsideDownSaver(vm: GameViewModel) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        // After an unlock by press-and-hold, wait until the phone is upright before arming again.
        var armed = true
        var wasOn = false
        var downSince = 0L
        var upSince = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val y = event.values[1] // + when the top of the phone points up, - when it points down
                val now = SystemClock.elapsedRealtime()
                val upsideDown = y < UPSIDE_DOWN_Y
                val upright = y > UPRIGHT_Y
                downSince = if (upsideDown) (if (downSince == 0L) now else downSince) else 0L
                upSince = if (upright) (if (upSince == 0L) now else upSince) else 0L
                // Turned off some other way (press and hold) while we weren't looking.
                if (wasOn && !vm.batterySaver) armed = false
                if (vm.batterySaver) {
                    if (vm.saverByFlip && upright && now - upSince >= HOLD_UP_MS) {
                        vm.batterySaver = false
                        vm.saverByFlip = false
                    }
                } else {
                    if (upright) armed = true
                    if (armed && upsideDown && now - downSince >= HOLD_DOWN_MS) {
                        vm.batterySaver = true
                        vm.saverByFlip = true
                    }
                }
                wasOn = vm.batterySaver
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
}

/** Gravity along the phone's long axis (m/s²) that counts as upside down / upright. */
private const val UPSIDE_DOWN_Y = -6.5f
private const val UPRIGHT_Y = -1.5f
private const val HOLD_DOWN_MS = 800L
private const val HOLD_UP_MS = 300L
