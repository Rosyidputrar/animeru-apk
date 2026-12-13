package dev.animeruu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.animeruu.ui.theme.Motion
import dev.animeruu.ui.theme.Palette

/**
 * Klik dengan umpan balik fisik ala iOS: elemen mengecil dengan pegas saat ditekan dan
 * memantul kembali saat dilepas. Skala dibaca di fase draw (graphicsLayer) → tanpa
 * rekomposisi per frame.
 *
 * Dibangun di atas [clickable]/[combinedClickable]/[selectable] supaya mendapat:
 * - satu node semantik dengan nama dari teks/ikon anak (`semantics(mergeDescendants)`),
 * - fokus keyboard/D-pad/switch dan aksi onClick yang benar,
 * - state `selected` untuk tab/pil/toggle (bila [selected] tidak null),
 * - state `disabled` saat [enabled] false,
 * - indikator fokus 2dp saat difokus keyboard.
 */
fun Modifier.springClick(
    pressedScale: Float = 0.955f,
    haptic: Boolean = false,
    enabled: Boolean = true,
    /** Non-null = jadikan item selectable (tab/pil/radio) dan ekspos state-nya. */
    selected: Boolean? = null,
    role: Role? = Role.Button,
    /** Diperlukan untuk ikon tanpa teks di dalamnya. Teks anak tetap digabung otomatis. */
    contentDescription: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed, enabled) {
        scale.animateTo(if (pressed && enabled) pressedScale else 1f, Motion.press())
    }
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLongClick)
    val hf = LocalHapticFeedback.current

    fun fire() {
        if (!enabled) return
        if (haptic) hf.performHapticFeedback(HapticFeedbackType.LongPress)
        click()
    }

    val interactionModifier = when {
        selected != null -> Modifier.selectable(
            selected = selected,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role ?: Role.Tab,
            onClick = { fire() },
        )
        onLongClick != null -> Modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onLongClick = {
                if (enabled) {
                    hf.performHapticFeedback(HapticFeedbackType.LongPress)
                    long?.invoke()
                }
            },
            onClick = { fire() },
        )
        else -> Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = { fire() },
        )
    }

    this
        .then(interactionModifier)
        .semantics(mergeDescendants = true) {
            if (contentDescription != null) this.contentDescription = contentDescription
        }
        .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .then(
            if (focused && enabled) {
                Modifier.border(2.dp, Palette.Accent, RoundedCornerShape(12.dp))
            } else {
                Modifier
            }
        )
}

/** Shimmer halus untuk skeleton; satu gradien bergerak, digambar di fase draw. */
fun Modifier.shimmer(base: Color = Palette.SurfaceHigh, highlight: Color = Palette.SurfaceHigher): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "x",
    )
    drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        onDrawBehind {
            val start = w * x
            drawRect(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(start - w * 0.6f, 0f),
                    end = Offset(start, size.height),
                )
            )
        }
    }
}
