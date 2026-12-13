package dev.animeruu.ui.components

import android.content.Context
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
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        android.provider.Settings.Global.getFloat(
            ctx.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}
