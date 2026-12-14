package dev.animeruu.playback

import android.os.Process
import androidx.media3.session.MediaSession

/**
 * Batas kepercayaan controller MediaSession.
 *
 * `ControllerInfo.packageName` berasal dari client dan bisa dipalsukan, jadi jangan
 * memakainya sebagai autentikasi. Yang dipercaya hanya:
 * - controller sistem (`isTrusted`),
 * - proses aplikasi ini (`uid == Process.myUid()`),
 * - legacy controller bawaan Android (headset/Bluetooth/notifikasi lama) yang
 *   dilaporkan Media3 dengan uid -1 dan package khusus.
 */
object MediaSessionTrust {
    fun allows(controller: MediaSession.ControllerInfo): Boolean = allows(
        uid = controller.uid,
        trusted = controller.isTrusted,
        packageName = controller.packageName,
        ownUid = Process.myUid(),
    )

    /** Versi murni agar bisa diuji JVM tanpa ControllerInfo/Android runtime. */
    fun allows(uid: Int, trusted: Boolean, packageName: String?, ownUid: Int): Boolean {
        if (trusted) return true
        if (uid == ownUid) return true
        return uid == -1 && packageName == MediaSession.ControllerInfo.LEGACY_CONTROLLER_PACKAGE_NAME
    }
}
