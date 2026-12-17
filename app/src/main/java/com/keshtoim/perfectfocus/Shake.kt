package com.keshtoim.perfectfocus

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner

internal fun Context.accelerometer() = getSystemService(SensorManager::class.java)
    ?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

@Composable
internal fun ObserveAcceleration(sample: (Float, Float, Float) -> Unit) {
    MotionListener { event -> sample(event.values[0], event.values[1], event.values[2]) }
}

@Composable
internal fun ShakeToFlip(flip: () -> Unit) = MotionListener(flip, null)

@Composable
private fun MotionListener(flip: (() -> Unit)? = null, sample: ((SensorEvent) -> Unit)?) {
    val context = LocalContext.current
    val owner = LocalView.current.findViewTreeLifecycleOwner() ?: return
    val onShake by rememberUpdatedState(flip)
    val onSample by rememberUpdatedState(sample)
    DisposableEffect(context, owner) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = context.accelerometer()
        val listener = object : DefaultLifecycleObserver, SensorEventListener {
            private var firstPeak: Long? = null
            private var armed = true

            override fun onResume(owner: LifecycleOwner) {
                if (sensor != null) manager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
            }

            override fun onPause(owner: LifecycleOwner) {
                manager?.unregisterListener(this)
                firstPeak = null
                armed = true
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

            override fun onSensorChanged(event: SensorEvent) {
                onSample?.let { it(event); return }
                val (x, y, z) = event.values
                val g = SensorManager.GRAVITY_EARTH
                val forceSquared = (x*x + y*y + z*z) / (g*g)
                // Два отдельных толчка, чтобы не реагировать на одиночный удар.
                if (forceSquared < 1.5f * 1.5f) armed = true
                if (!armed || forceSquared < 2.2f * 2.2f) return
                armed = false
                val now = event.timestamp / 1_000_000L
                val first = firstPeak
                if (first == null || now - first > 550L) firstPeak = now
                else if (now - first >= 65L) {
                    firstPeak = null
                    onShake?.invoke()
                }
            }
        }
        owner.lifecycle.addObserver(listener)
        onDispose {
            owner.lifecycle.removeObserver(listener)
            manager?.unregisterListener(listener)
        }
    }
}
