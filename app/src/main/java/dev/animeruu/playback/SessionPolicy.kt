package dev.animeruu.playback

/**
 * MediaSession hanya boleh mengendalikan audio bila ada permukaan yang terlihat/resumed
 * (layar Player), PiP, atau audio latar yang memang diaktifkan pengguna. Pause selalu
 * diizinkan oleh pemanggil; fungsi ini hanya untuk play/seek.
 */
object SessionPolicy {
    fun controlsAllowed(
        screenVisible: Boolean,
        screenResumed: Boolean,
        pipActive: Boolean,
        backgroundAudioActive: Boolean,
    ): Boolean = (screenVisible && screenResumed) || pipActive || backgroundAudioActive
}
