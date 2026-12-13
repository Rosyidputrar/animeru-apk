package dev.animeruu.ui.components

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Compose 1.7 belum mengekspos `isTouchExplorationEnabled` lewat
 * `LocalAccessibilityManager`; baca langsung dari AccessibilityManager dan ikuti
 * perubahannya agar auto-hide kontrol/motion bisa dimatikan saat TalkBack aktif.
 */
@Composable
fun rememberTouchExplorationEnabled(): Boolean {
    val ctx = LocalContext.current
    val manager = remember(ctx) {
        ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var enabled by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val m = manager ?: return@DisposableEffect onDispose { }
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        m.addTouchExplorationStateChangeListener(listener)
        onDispose { m.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}

/**
 * Compose 1.7 belum punya `LocalMotionDurationScale`; proxy "reduced motion" sistem
 * adalah skala animator 0×. Dibaca saat komposisi (bukan hot path).
 */
/**
 * Reduced-motion dibaca dari skala animator sistem dan DIOBSERVASI perubahannya, supaya
 * auto-advance Hero berhenti saat setelan diubah ketika layar sedang hidup.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    var reduced by remember(ctx) { mutableStateOf(isReducedMotion(ctx)) }
    DisposableEffect(ctx) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = isReducedMotion(ctx)
            }
        }
        ctx.contentResolver.registerContentObserver(uri, false, observer)
        onDispose { ctx.contentResolver.unregisterContentObserver(observer) }
    }
    return reduced
}

private fun isReducedMotion(ctx: Context): Boolean =
    android.provider.Settings.Global.getFloat(
        ctx.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
