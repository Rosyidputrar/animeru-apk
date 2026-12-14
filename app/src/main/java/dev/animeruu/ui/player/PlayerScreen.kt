package dev.animeruu.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.animeruu.core.formatDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import dev.animeruu.container
import dev.animeruu.data.repo.IntroMode
import dev.animeruu.data.repo.Settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import dev.animeruu.domain.StreamSource
import dev.animeruu.ui.components.AnimeArt
import dev.animeruu.ui.components.ArtKind
import dev.animeruu.ui.components.MetaChip
import dev.animeruu.ui.components.Pill
import dev.animeruu.ui.components.PrimaryButton
import dev.animeruu.ui.components.springClick
import dev.animeruu.ui.theme.Motion
import dev.animeruu.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * Hook khusus preview/screenshot test. Bila non-null, PlayerScreen memakai flow ini
 * dan melewati `AnimeruuApp`/Activity. Produksi selalu null.
 */
val LocalPlayerPreviewSettings = staticCompositionLocalOf<Flow<Settings>?> { null }

@Composable
fun PlayerScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val previewSettings = LocalPlayerPreviewSettings.current
    val activity = if (previewSettings != null) null else ctx as? Activity
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val view = LocalView.current

    // Layar penuh = lanskap + system bar disembunyikan. Dipulihkan saat keluar dari player.
    DisposableEffect(landscape) {
        val window = activity?.window
        if (window != null) {
            val ctl = WindowCompat.getInsetsController(window, view)
            if (landscape) {
                ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctl.hide(WindowInsetsCompat.Type.systemBars())
            } else ctl.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { }
    }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            // Kecerahan yang diatur lewat geser hanya berlaku di player.
            activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE } }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars()) }
        }
    }
    // Pause + simpan posisi saat aplikasi ke latar belakang.
    val owner = LocalLifecycleOwner.current
    val settingsFlow = previewSettings ?: ctx.container.settings.settings
    val bgAudio by settingsFlow.map { it.backgroundAudio }.collectAsStateWithLifecycle(false)
    val bgAudioState = androidx.compose.runtime.rememberUpdatedState(bgAudio)
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_STOP -> {
                    // Menutup jendela PiP = keinginan berhenti → selalu jeda.
                    val pipDismissed = activity?.isInPictureInPictureMode == true ||
                        android.os.SystemClock.elapsedRealtime() - PipTracker.lastExitAt < 1_500
                    vm.onBackground(keepAudio = bgAudioState.value && !pipDismissed)
                }
                Lifecycle.Event.ON_START -> vm.onForeground()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    fun toggleFullscreen() {
        activity?.requestedOrientation =
            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
    var sheet by remember { mutableStateOf(false) }
    val settings by settingsFlow.collectAsStateWithLifecycle(Settings())
    var videoRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val inPip = rememberPipState(vm, enabled = settings.autoPip && vm.phase == PlayerPhase.Playing, sourceRect = videoRect)
    // Layar pemutar keluar komposisi (mis. Detail/notifikasi didorong di atasnya) → pause.
    // Hanya PiP yang boleh melanjutkan; audio latar sudah ditangani observer ON_STOP di bawah.
    val keepAudioOnLeave = androidx.compose.runtime.rememberUpdatedState(inPip)
    LaunchedEffect(inPip) { vm.onPipChanged(inPip) }
    DisposableEffect(Unit) {
        vm.onScreenEntered()
        onDispose {
            // Recreate karena fontScale/locale bukan "keluar layar" → jangan pause.
            if (activity?.isChangingConfigurations != true) {
                vm.onScreenLeft(keepAudio = keepAudioOnLeave.value)
            }
        }
    }
    // Batas video di jendela → animasi masuk PiP tumbuh/menyusut dari posisi video.
    val trackBounds = Modifier.onGloballyPositioned { c ->
        val b = c.boundsInWindow()
        videoRect = android.graphics.Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
    }

    BackHandler(landscape && !inPip) { toggleFullscreen() }
    // Kunci layar hanya untuk layar penuh yang sedang memutar; lepas otomatis di luar itu.
    var locked by remember { mutableStateOf(false) }
    LaunchedEffect(landscape, inPip, vm.phase) { if (!landscape || inPip || vm.phase != PlayerPhase.Playing) locked = false }
    val stepMs = settings.seekStepSec * 1000L

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (inPip) {
            VideoBox(vm, true, onBack = onBack, onFullscreen = {}, onSettings = {}, modifier = Modifier.fillMaxSize(), pip = true)
        } else if (landscape) {
            VideoBox(
                vm, true, onBack = { toggleFullscreen() }, onFullscreen = ::toggleFullscreen, onSettings = { sheet = true },
                modifier = Modifier.fillMaxSize().then(trackBounds), seekStepMs = stepMs,
                locked = locked, onLock = { locked = it },
            )
        } else {
            Column(Modifier.fillMaxSize().background(Palette.Bg)) {
                Box(Modifier.background(Color.Black).statusBarsPadding()) {
                    VideoBox(vm, false, onBack = onBack, onFullscreen = ::toggleFullscreen, onSettings = { sheet = true }, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).then(trackBounds), seekStepMs = stepMs)
                }
                InfoPanel(vm, onSettings = { sheet = true })
            }
        }
    }
    if (sheet && !inPip) SourceSheet(vm) { sheet = false }
}

@Composable
private fun VideoBox(
    vm: PlayerViewModel,
    fullscreen: Boolean,
    onBack: () -> Unit,
    onFullscreen: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier,
    /** Di jendela PiP: hanya video (+ indikator buffering); kontrol lewat tombol sistem PiP. */
    pip: Boolean = false,
    /** Lompatan ketuk-dua-kali & tombol mundur/maju (ms). */
    seekStepMs: Long = 10_000,
    /** Layar terkunci: semua gestur & kontrol dimatikan sampai gembok diketuk. */
    locked: Boolean = false,
    onLock: (Boolean) -> Unit = {},
) {
    val p = vm.player
    val touchExploration = dev.animeruu.ui.components.rememberTouchExplorationEnabled()
    var visible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(p.isPlaying) }
    var buffering by remember { mutableStateOf(p.playbackState == Player.STATE_BUFFERING) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var scrubbing by remember { mutableStateOf(false) }
    var interact by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableStateOf(false) }
    var topRowPx by remember { mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    DisposableEffect(p) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(v: Boolean) { isPlaying = v }
            override fun onPlaybackStateChanged(s: Int) { buffering = s == Player.STATE_BUFFERING }
        }
        p.addListener(l)
        onDispose { p.removeListener(l) }
    }
    LaunchedEffect(p) {
        while (true) {
            if (!scrubbing) position = p.currentPosition.coerceAtLeast(0)
            duration = p.duration.coerceAtLeast(0)
            buffered = p.bufferedPosition
            delay(if (visible) 200 else 500)
        }
    }
    // Sembunyikan kontrol otomatis saat sedang memutar dan tidak disentuh.
    // Saat TalkBack/touch exploration aktif, jangan auto-hide: kontrol harus tetap bisa dicapai.
    LaunchedEffect(visible, isPlaying, interact, scrubbing, touchExploration) {
        if (visible && isPlaying && !scrubbing && !touchExploration) { delay(3500); visible = false }
    }

    Box(modifier.background(Color.Black)) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setKeepContentOnPlayerReset(true)
                    player = p
                }
            },
            update = { it.resizeMode = if (zoom) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        if (pip) {
            if ((buffering || vm.phase == PlayerPhase.LoadingStream) && vm.phase !is PlayerPhase.AllFailed) {
                CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = Color.White, strokeWidth = 2.5.dp, strokeCap = StrokeCap.Round)
            }
            when (val ph = vm.phase) {
                // Episode berikutnya tetap jalan otomatis di dalam PiP.
                is PlayerPhase.Ended -> if (ph.next != null && vm.autoplay) LaunchedEffect(ph.next.id) { delay(2500); vm.playNext() }
                is PlayerPhase.AllFailed -> Text(
                    "Video gagal diputar", style = MaterialTheme.typography.labelMedium, color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> Unit
            }
            return@Box
        }

        // Status bar tetap terbaca saat kontrol tersembunyi (frame video bisa terang).
        if (!visible) {
            Box(
                Modifier.fillMaxWidth().height(72.dp)
                    .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.62f), 1f to Color.Transparent))
            )
        }

        // Zona gestur: ketuk = tampil/sembunyi, ketuk dua kali kiri/kanan = ±10 dtk,
        // tahan = 2×, geser vertikal (layar penuh) = kecerahan kiri / volume kanan.
        fun seekBy(delta: Long) { p.seekTo((p.currentPosition + delta).coerceIn(0, p.duration.coerceAtLeast(0))); interact++ }
        if (!locked) SeekGestureLayer(
            onToggle = { visible = !visible; interact++ },
            onSeek = ::seekBy,
            onBoost = { on -> if (vm.phase == PlayerPhase.Playing) vm.boost(on) else vm.boost(false) },
            swipeEnabled = fullscreen,
            controlsVisible = visible,
            stepMs = seekStepMs,
        )
        BoostPill(vm.boosting, Modifier.align(Alignment.TopCenter).padding(top = if (fullscreen) 24.dp else 12.dp))

        // Poster selagi memuat stream supaya tidak ada layar hitam kosong.
        val anime = vm.anime
        AnimatedVisibility(vm.phase == PlayerPhase.LoadingStream && anime != null, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                if (anime != null) AnimeArt(anime.title, anime.coverUrl ?: anime.posterUrl, ArtKind.COVER, Modifier.fillMaxSize().graphicsLayer { alpha = 0.35f }, small = false, showMonogram = false)
            }
        }

        if ((buffering || vm.phase == PlayerPhase.LoadingStream) && vm.phase !is PlayerPhase.AllFailed) {
            CircularProgressIndicator(Modifier.align(Alignment.Center).size(46.dp), color = Color.White, strokeWidth = 3.dp, strokeCap = StrokeCap.Round)
        }

        // Kontrol
        AnimatedVisibility(visible && !locked && vm.phase == PlayerPhase.Playing, enter = fadeIn(Motion.gentle()), exit = fadeOut(Motion.gentle())) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.6f), 0.3f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f)))) {
                // Band scrim mengikuti tinggi baris atas aktual (font 100/200%). Bagian solid
                // 82% pertama menjamin judul/sub-judul tetap ≥4,5:1 di atas frame putih.
                val bandHeight = if (topRowPx > 0) with(density) { topRowPx.toDp() } + 24.dp else 120.dp
                Box(
                    Modifier.fillMaxWidth().height(bandHeight)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.82f),
                                0.82f to Color.Black.copy(alpha = 0.82f),
                                1f to Color.Transparent,
                            )
                        )
                )
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (fullscreen) Modifier.displayCutoutPadding() else Modifier)
                        .padding(horizontal = if (fullscreen) 28.dp else 8.dp, vertical = if (fullscreen) 16.dp else 6.dp)
                        .onGloballyPositioned { topRowPx = it.size.height },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CtrlIcon(Icons.AutoMirrored.Rounded.ArrowBack, if (fullscreen) "Keluar layar penuh" else "Kembali", onBack)
                    Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        if (fullscreen) {
                            Text(vm.anime?.title ?: "", style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(vm.stream?.episode?.title ?: "", style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1)
                        }
                    }
                    if (fullscreen) CtrlIcon(Icons.Rounded.Lock, "Kunci layar", { vm.boost(false); onLock(true) })
                    if (fullscreen) CtrlIcon(
                        Icons.Rounded.Fullscreen,
                        if (zoom) "Pas layar" else "Isi layar",
                        {
                            zoom = !zoom
                            vm.flash(if (zoom) "Isi layar" else "Pas layar")
                        },
                    )
                    // Potret: pindahkan layar penuh ke baris atas agar baris waktu + chip episode
                    // tidak kehabisan ruang di layar 360 dp.
                    if (!fullscreen) CtrlIcon(Icons.Rounded.Fullscreen, "Layar penuh", onFullscreen)
                    CtrlIcon(Icons.Rounded.Settings, "Pengaturan pemutar", onSettings)
                }
                Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
                    val stepSec = (seekStepMs / 1000).toInt()
                    StepButton(forward = false, stepSec = stepSec) { seekBy(-seekStepMs) }
                    Box(
                        Modifier.size(66.dp).springClick(pressedScale = 0.86f, haptic = true) {
                            if (p.isPlaying) p.pause() else { if (p.playbackState == Player.STATE_ENDED) p.seekTo(0); p.play() }
                            interact++
                        }.clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(isPlaying, transitionSpec = { (scaleIn(Motion.press()) + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "pp") { playing ->
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Jeda" else "Putar", tint = Color.White, modifier = Modifier.size(38.dp))
                        }
                    }
                    StepButton(forward = true, stepSec = stepSec) { seekBy(seekStepMs) }
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .then(if (fullscreen) Modifier.displayCutoutPadding() else Modifier)
                        .padding(horizontal = if (fullscreen) 28.dp else 12.dp, vertical = if (fullscreen) 18.dp else 4.dp)
                ) {
                    // Rentang intro seri ini ditandai di seek bar (kuning) bila sudah disimpan.
                    val introMark = vm.intro?.takeIf { vm.introMode != IntroMode.OFF && duration > 0 && it.startMs < duration }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${formatDuration(position)} / ${formatDuration(duration)}",
                            style = MaterialTheme.typography.labelMedium, color = Color.White,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        // Label "Intro" saat posisi (atau titik geser) berada di dalam tanda kuning.
                        AnimatedVisibility(introMark != null && position in introMark.startMs until introMark.endMs, enter = fadeIn(), exit = fadeOut()) {
                            Text(
                                "Intro", style = MaterialTheme.typography.labelSmall, color = Color.Black,
                                modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(6.dp)).background(Palette.Warning).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        // Portrait: chip prev/next dipindah ke InfoPanel di bawah video.
                        // Di 360 dp / font 200% chip berlabel menabrak tombol play.
                        if (fullscreen) {
                            // Time di kiri, chip episode di tengah, keluar fullscreen di kanan.
                            Spacer(Modifier.weight(1f))
                            if (vm.stream?.prev != null) {
                                EpisodeNavChip(Icons.Rounded.SkipPrevious, "Sebelumnya", vm::playPrev)
                                Spacer(Modifier.width(4.dp))
                            }
                            if (vm.stream?.next != null) {
                                EpisodeNavChip(Icons.Rounded.SkipNext, "Berikutnya", vm::playNext)
                            }
                            Spacer(Modifier.weight(1f))
                            CtrlIcon(Icons.Rounded.FullscreenExit, "Keluar layar penuh", onFullscreen)
                        }
                    }
                    SeekBar(
                        position = position, duration = duration, buffered = buffered, intro = introMark,
                        onScrub = { scrubbing = true; position = it; interact++ },
                        onCommit = { p.seekTo(it); scrubbing = false },
                    )
                }
            }
        }

        // Lanskap: "Lewati intro" tampil walau kontrol tersembunyi, di atas kolom kontrol
        // (48+48+padding 18×2 = 132 dp). Di potret, chip dipindah ke InfoPanel di bawah video
        // agar tidak menabrak baris transport tengah pada video 16:9 yang pendek.
        val introSpot = Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = 132.dp)
        if (fullscreen && vm.phase == PlayerPhase.Playing && vm.introMode != IntroMode.OFF && !locked) {
            if (!vm.introSkipped) {
                val r = vm.intro
                val show = if (r != null) position in (r.startMs - 1_000)..(r.endMs - 3_000)
                // Tebakan 85 dtk hanya untuk seri; film tidak punya opening berulang.
                else vm.anime?.kind != dev.animeruu.domain.AnimeKind.MOVIE && duration > 8 * 60_000 && position in 20_000L..180_000L
                IntroButton(
                    visible = show, learned = r != null,
                    onClick = { vm.skipIntro(); interact++ },
                    modifier = introSpot,
                )
            }
            IntroPromptChip(
                prompt = vm.introPrompt,
                onRemember = vm::rememberIntro,
                onWatch = vm::watchIntro,
                onDismiss = vm::dismissIntroPrompt,
                modifier = introSpot,
            )
        }

        if (locked) {
            var hint by remember { mutableIntStateOf(0) }
            BackHandler { hint++ } // kembali = tampilkan gembok, bukan keluar
            LockLayer(onUnlock = { onLock(false); visible = true; interact++ }, hint = hint)
        }

        // Pesan sementara (beralih server, kecepatan…)
        AnimatedVisibility(
            vm.toast != null, Modifier.align(Alignment.TopCenter).padding(top = if (fullscreen) 72.dp else 48.dp),
            enter = fadeIn() + slideInVertically(Motion.snappy()) { -it }, exit = fadeOut() + slideOutVertically { -it },
        ) {
            Text(
                vm.toast ?: "", style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.7f)).border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        when (val ph = vm.phase) {
            is PlayerPhase.AllFailed -> FailedOverlay(ph.message, vm, onBack, onSettings)
            is PlayerPhase.Ended -> EndedOverlay(vm, ph)
            else -> Unit
        }
    }
}

@Composable
private fun SeekBar(
    position: Long,
    duration: Long,
    buffered: Long,
    onScrub: (Long) -> Unit,
    onCommit: (Long) -> Unit,
    /** Rentang intro yang ditandai di atas trek (null = tanpa tanda). */
    intro: dev.animeruu.feature.IntroRange? = null,
) {
    var dragging by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var keyPos by remember { mutableLongStateOf(0L) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val h by animateDpAsState(if (dragging) 8.dp else 4.dp, Motion.press(), label = "h")
    val thumb by animateDpAsState(if (dragging) 18.dp else 12.dp, Motion.press(), label = "t")
    val frac = if (dragging) dragFrac else if (duration > 0) position.toFloat() / duration else 0f
    val bufFrac = if (duration > 0) buffered.toFloat() / duration else 0f
    val safeDuration = duration.coerceAtLeast(0)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .onFocusChanged { f ->
                focused = f.isFocused
                if (f.isFocused) keyPos = position
            }
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || safeDuration <= 0) return@onPreviewKeyEvent false
                val base = if (focused) keyPos else position
                when (e.key) {
                    Key.DirectionLeft -> {
                        keyPos = (base - 5_000).coerceIn(0, safeDuration)
                        onCommit(keyPos); true
                    }
                    Key.DirectionRight -> {
                        keyPos = (base + 5_000).coerceIn(0, safeDuration)
                        onCommit(keyPos); true
                    }
                    else -> false
                }
            }
            .then(if (focused) Modifier.border(2.dp, Palette.Text, RoundedCornerShape(6.dp)) else Modifier)
            .semantics {
                stateDescription = if (safeDuration > 0) {
                    "${formatDuration(position)} dari ${formatDuration(safeDuration)}"
                } else {
                    "Durasi belum tersedia"
                }
                if (safeDuration > 0) {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        position.coerceIn(0, safeDuration).toFloat(),
                        0f..safeDuration.toFloat(),
                        0,
                    )
                    setProgress { target ->
                        onCommit(target.coerceIn(0f, safeDuration.toFloat()).toLong())
                        true
                    }
                }
            }
            .pointerInput(duration) {
                detectTapGestures { o -> if (duration > 0) onCommit(((o.x / size.width).coerceIn(0f, 1f) * duration).toLong()) }
            }
            .pointerInput(duration) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragging = true; dragFrac = (o.x / size.width).coerceIn(0f, 1f); onScrub((dragFrac * duration).toLong()) },
                    onDragEnd = { dragging = false; onCommit((dragFrac * duration).toLong()) },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { ch, d -> ch.consume(); dragFrac = (dragFrac + d / size.width).coerceIn(0f, 1f); onScrub((dragFrac * duration).toLong()) },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (dragging && duration > 0) {
            val t = (dragFrac * duration).toLong()
            // Ukuran 0×0 di tengah-kiri bar; gelembung digeser ke atas jempol & dijaga dalam lebar bar.
            Box(
                Modifier.layout { m, c ->
                    val pl = m.measure(c.copy(minWidth = 0, minHeight = 0))
                    val total = c.maxWidth
                    layout(0, 0) {
                        val x = (dragFrac * total - pl.width / 2f).roundToInt().coerceIn(0, (total - pl.width).coerceAtLeast(0))
                        pl.place(x, -(15.dp.roundToPx()) - pl.height - 6.dp.roundToPx())
                    }
                }
            ) { ScrubBubble(t, intro != null && t in intro.startMs until intro.endMs) }
        }
        Canvas(Modifier.fillMaxWidth().height(thumb)) {
            val y = size.height / 2
            val sw = h.toPx()
            drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), sw, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.4f), Offset(0f, y), Offset(size.width * bufFrac.coerceIn(0f, 1f), y), sw, StrokeCap.Round)
            drawLine(Brush.horizontalGradient(listOf(Palette.Accent, Palette.Accent2)), Offset(0f, y), Offset(size.width * frac.coerceIn(0f, 1f), y), sw, StrokeCap.Round)
            if (intro != null && duration > 0) {
                // Di atas progres supaya tetap terlihat setelah dilewati; celah gelap di kedua ujung
                // memisahkannya dari trek (gaya penanda bab).
                val x0 = size.width * (intro.startMs.toFloat() / duration).coerceIn(0f, 1f)
                val x1 = size.width * (intro.endMs.toFloat() / duration).coerceIn(0f, 1f)
                if (x1 - x0 >= 1f) {
                    drawLine(Palette.Warning.copy(alpha = 0.85f), Offset(x0, y), Offset(x1, y), sw, StrokeCap.Butt)
                    val gap = 1.5.dp.toPx()
                    for (x in floatArrayOf(x0, x1)) {
                        drawLine(Color.Black.copy(alpha = 0.7f), Offset(x, y - sw / 2), Offset(x, y + sw / 2), gap)
                    }
                }
            }
            drawCircle(Color.White, thumb.toPx() / 2, Offset(size.width * frac.coerceIn(0f, 1f), y))
        }
    }
}

@Composable
private fun EpisodeNavChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val compact = LocalDensity.current.fontScale >= 1.5f
    Row(
        Modifier.heightIn(min = 48.dp).springClick(contentDescription = label) { onClick() }
            .clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.14f)).padding(horizontal = if (compact) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        if (!compact) {
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
private fun StepButton(forward: Boolean, stepSec: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).springClick(pressedScale = 0.82f, haptic = true, onClick = onClick)
            .semantics { contentDescription = if (forward) "Maju $stepSec detik" else "Mundur $stepSec detik" },
        contentAlignment = Alignment.Center,
    ) { SeekStepIcon(forward, stepSec, 48.dp * 0.62f) }
}

@Composable
private fun CtrlIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(Modifier.size(size).springClick(pressedScale = 0.82f, haptic = true, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = Color.White, modifier = Modifier.size(size * 0.62f))
    }
}

@Composable
private fun FailedOverlay(message: String, vm: PlayerViewModel, onBack: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.CloudOff, null, tint = Color.White, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text("Video tidak dapat diputar", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 3)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Coba lagi", vm::retry, icon = Icons.Rounded.Refresh)
                if (vm.chain.isNotEmpty()) PrimaryButton("Pilih server", onSettings, brush = androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.14f)))
                else PrimaryButton("Kembali", onBack, brush = androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.14f)))
            }
        }
    }
}

@Composable
private fun EndedOverlay(vm: PlayerViewModel, ph: PlayerPhase.Ended) {
    val next = ph.next
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
        if (next == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Selesai ditonton", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Tonton ulang", vm::replay, icon = Icons.Rounded.Refresh)
            }
        } else {
            val ring = remember(next.id) { Animatable(0f) }
            LaunchedEffect(next.id, vm.autoplay) {
                if (vm.autoplay) {
                    ring.animateTo(1f, tween(5000, easing = LinearEasing))
                    vm.playNext()
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Berikutnya", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.7f))
                Text(next.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.size(72.dp).springClick(haptic = true) { vm.playNext() }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, style = Stroke(4.dp.toPx()))
                        drawArc(Palette.Accent, -90f, 360f * ring.value, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Icon(Icons.Rounded.PlayArrow, "Putar berikutnya", tint = Color.White, modifier = Modifier.size(36.dp))
                }
                if (vm.autoplay) {
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.heightIn(min = 48.dp).springClick { vm.cancelAutoNext() }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Batal", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoPanel(vm: PlayerViewModel, onSettings: () -> Unit) {
    val anime = vm.anime
    val st = vm.stream
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding()) {
        Text(anime?.title ?: "", style = MaterialTheme.typography.titleLarge, color = Palette.Text)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(st?.episode?.title ?: "Memuat…", style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            st?.episode?.releasedAt?.let { Text("  •  $it", style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint) }
        }
        // Potret: kontrol intro dipindah ke panel ini (area video 16:9 terlalu pendek untuk
        // chip 48 dp tanpa menabrak baris transport tengah).
        if (vm.phase == PlayerPhase.Playing && vm.introMode != IntroMode.OFF) {
            var introPos by remember { mutableLongStateOf(vm.player.currentPosition.coerceAtLeast(0)) }
            val introDuration = vm.player.duration.takeIf { it > 0 } ?: 0L
            LaunchedEffect(vm.introMode, vm.introSkipped, vm.phase) {
                if (vm.phase != PlayerPhase.Playing || vm.introSkipped) return@LaunchedEffect
                while (true) {
                    introPos = vm.player.currentPosition.coerceAtLeast(0)
                    delay(1_000)
                }
            }
            val r = vm.intro
            val show = if (r != null) introPos in (r.startMs - 1_000)..(r.endMs - 3_000)
            else vm.anime?.kind != dev.animeruu.domain.AnimeKind.MOVIE &&
                introDuration > 8 * 60_000 && introPos in 20_000L..180_000L
            Spacer(Modifier.height(12.dp))
            if (!vm.introSkipped) {
                IntroButton(visible = show, learned = r != null, onClick = { vm.skipIntro() })
            }
            if (vm.introPrompt != null) {
                Spacer(Modifier.height(8.dp))
                IntroPromptChip(
                    prompt = vm.introPrompt,
                    onRemember = vm::rememberIntro,
                    onWatch = vm::watchIntro,
                    onDismiss = vm::dismissIntroPrompt,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (vm.offline) {
            Spacer(Modifier.height(8.dp))
            MetaChip("Diputar dari unduhan (offline)", tint = Palette.Success)
        }
        Spacer(Modifier.height(20.dp))
        Text("Kualitas", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
            if (vm.chain.isEmpty()) repeat(3) { Box(Modifier.width(70.dp).height(36.dp).clip(CircleShape).background(Palette.SurfaceHigh)) }
            vm.chain.sortedByDescending { it.height ?: 0 }.forEach { s ->
                Pill(s.qualityLabel + if (vm.chain.count { it.qualityLabel == s.qualityLabel } > 1) " · ${s.server}" else "", s.url == vm.current?.url, { vm.select(s) })
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Episode", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EpisodeNavButton(
                icon = Icons.Rounded.SkipPrevious, label = "Sebelumnya",
                enabled = st?.prev != null, modifier = Modifier.weight(1f),
            ) { vm.playPrev() }
            EpisodeNavButton(
                icon = Icons.Rounded.SkipNext, label = "Berikutnya",
                enabled = st?.next != null, modifier = Modifier.weight(1f),
            ) { vm.playNext() }
        }
        val next = st?.next
        if (next != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().springClick(pressedScale = 0.97f) { vm.playNext() }
                    .clip(RoundedCornerShape(16.dp)).background(Palette.Surface).border(0.5.dp, Palette.Stroke, RoundedCornerShape(16.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
                    AnimeArt(anime?.title ?: next.title, next.thumbUrl, ArtKind.COVER, Modifier.fillMaxSize(), showMonogram = false)
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(30.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(next.title, style = MaterialTheme.typography.titleSmall, color = Palette.Text)
                    next.releasedAt?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint) }
                }
                Icon(Icons.Rounded.SkipNext, null, tint = Palette.TextDim)
            }
        } else if (st != null) {
            Spacer(Modifier.height(10.dp))
            Text("Ini episode terbaru yang tersedia.", style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint)
        }
        Spacer(Modifier.height(20.dp))
        Text("Cari episode", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
        Spacer(Modifier.height(8.dp))
        EpisodeSearchSection(vm)
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.springClick(onClick = onSettings).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Palette.SurfaceHigh).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Kecepatan, server & intro hanya diatur di satu tempat: lembar ⚙.
            Icon(Icons.Rounded.Settings, null, tint = Palette.TextDim, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Kecepatan, server & intro", style = MaterialTheme.typography.labelLarge, color = Palette.Text)
                Text(
                    listOfNotNull(if (vm.speed == 1f) "Kecepatan normal" else "Kecepatan ${vm.speed}×", vm.current?.displayName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = Palette.TextDim,
                )
            }
        }
    }
}

/** Tombol navigasi episode di panel info (potret): nonaktif di ujung daftar. */
@Composable
private fun EpisodeNavButton(icon: ImageVector, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // Di font besar label satu kata ("Sebelumnya") pecah di tengah. Ikon + a11y
    // description lebih baik daripada teks terpotong.
    val compact = LocalDensity.current.fontScale >= 1.5f
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.SurfaceHigh)
            .border(0.5.dp, Palette.Stroke, RoundedCornerShape(12.dp))
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .springClick(haptic = true, enabled = enabled, contentDescription = if (compact) label else null, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
        if (!compact) {
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Palette.Text, maxLines = 1)
        }
    }
}

/** Pencarian episode di bawah pemutar: nomor atau judul, debounce 350 ms (lihat ViewModel). */
@Composable
private fun EpisodeSearchSection(vm: PlayerViewModel) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .background(Palette.SurfaceHigh).border(0.5.dp, Palette.Stroke, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Palette.TextFaint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (vm.episodeQuery.isEmpty()) Text("Cari nomor atau judul episode…", style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint)
            BasicTextField(
                vm.episodeQuery, vm::onEpisodeQueryChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Palette.Text),
                cursorBrush = SolidColor(Palette.Accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (vm.episodeSearching) {
            CircularProgressIndicator(Modifier.size(18.dp), color = Palette.TextDim, strokeWidth = 2.dp)
        } else if (vm.episodeQuery.isNotEmpty()) {
            Box(Modifier.size(48.dp).springClick(contentDescription = "Hapus pencarian episode") { vm.onEpisodeQueryChange("") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = Palette.TextDim, modifier = Modifier.size(22.dp))
            }
        }
    }
    val results = vm.episodeResults
    if (vm.episodeQuery.isNotBlank() && !vm.episodeSearching && results.isEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text("Tidak ada episode yang cocok dengan “${vm.episodeQuery}”.", style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint)
    }
    results.forEach { ep ->
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().springClick(pressedScale = 0.98f) { vm.playEpisode(ep) }
                .clip(RoundedCornerShape(12.dp)).background(Palette.Surface).border(0.5.dp, Palette.Stroke, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ep ${ep.numberLabel}", style = MaterialTheme.typography.labelLarge, color = Palette.Accent, modifier = Modifier.width(76.dp))
            Column(Modifier.weight(1f)) {
                Text(ep.title, style = MaterialTheme.typography.bodyMedium, color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ep.releasedAt?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint) }
            }
            Icon(Icons.Rounded.PlayArrow, null, tint = Palette.TextDim, modifier = Modifier.size(20.dp))
        }
    }
    if (vm.episodeSearchHasMore) {
        Spacer(Modifier.height(6.dp))
        Text("Menampilkan 30 hasil pertama — persempit pencarian untuk hasil lain.", style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceSheet(vm: PlayerViewModel, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismiss, sheetState = state, containerColor = Palette.Surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Pengaturan pemutar", style = MaterialTheme.typography.titleLarge, color = Palette.Text)
            Spacer(Modifier.height(12.dp))
            Text("Kualitas & server", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
            Text("Urutan di bawah adalah rantai cadangan otomatis — bila satu gagal, berikutnya dicoba.", style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.selectableGroup()) {
                vm.chain.forEachIndexed { i, s ->
                    SourceRow(i, s, s.url == vm.current?.url) {
                        vm.select(s)
                        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Kecepatan putar", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.selectableGroup()) {
                SPEEDS.forEach { sp -> Pill(if (sp == 1f) "Normal" else "${sp}×", vm.speed == sp, { vm.changeSpeed(sp) }) }
            }
            Spacer(Modifier.height(18.dp))
            IntroSection(vm)
        }
    }
}

/**
 * Semua hal tentang intro di satu tempat: mode (berlaku untuk semua seri) dan posisi intro
 * seri ini, yang bisa ditandai langsung dari posisi putar sekarang.
 */
@Composable
private fun IntroSection(vm: PlayerViewModel) {
    Text("Lewati intro", style = MaterialTheme.typography.labelLarge, color = Palette.TextDim)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.selectableGroup()) {
        listOf(IntroMode.OFF to "Mati", IntroMode.BUTTON to "Tombol", IntroMode.AUTO to "Otomatis").forEach { (m, l) ->
            Pill(l, vm.introMode == m, { vm.chooseIntroMode(m) })
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        when (vm.introMode) {
            IntroMode.OFF -> "Tidak ada tombol lewati intro dan tidak ada tawaran menyimpan posisi."
            IntroMode.BUTTON -> "Tombol \u201cLewati intro\u201d muncul saat intro berjalan."
            IntroMode.AUTO -> "Intro langsung dilewati bila posisinya sudah disimpan untuk seri ini."
        },
        style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint,
    )
    if (vm.introMode == IntroMode.OFF) return

    var pos by remember { mutableLongStateOf(vm.player.currentPosition.coerceAtLeast(0)) }
    LaunchedEffect(Unit) { while (true) { pos = vm.player.currentPosition.coerceAtLeast(0); delay(500) } }
    val r = vm.intro
    Spacer(Modifier.height(12.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.SurfaceHigh)
            .border(0.5.dp, Palette.Stroke, RoundedCornerShape(14.dp)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Intro seri ini", style = MaterialTheme.typography.titleSmall, color = Palette.Text)
                Text(
                    r?.let { "${formatDuration(it.startMs)} – ${formatDuration(it.endMs)}  (${formatDuration(it.lengthMs)}) · kuning di seek bar" } ?: "Belum diatur",
                    style = MaterialTheme.typography.bodySmall, color = if (r != null) Palette.Warning else Palette.TextDim,
                )
            }
            if (r != null) {
                Text(
                    "Hapus", style = MaterialTheme.typography.labelLarge, color = Palette.Danger,
                    modifier = Modifier.springClick { vm.forgetIntro() }.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Mulai di ${formatDuration(pos)}", false, vm::markIntroStart, selectable = false)
            Pill("Selesai di ${formatDuration(pos)}", false, vm::markIntroEnd, selectable = false)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Putar sampai opening mulai, ketuk \u201cMulai\u201d; saat opening selesai, ketuk \u201cSelesai\u201d. " +
                "Bisa juga: lewati opening sendiri (geser atau ketuk-dua-kali) lalu ketuk \u201cSimpan\u201d di chip yang muncul.",
            style = MaterialTheme.typography.bodySmall, color = Palette.TextFaint,
        )
    }
}

@Composable
private fun SourceRow(i: Int, s: StreamSource, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .springClick(pressedScale = 0.98f, selected = selected, role = Role.RadioButton, onClick = onClick)
            .clip(RoundedCornerShape(14.dp)).background(if (selected) Palette.Accent.copy(alpha = 0.14f) else Palette.SurfaceHigh)
            .border(if (selected) 1.5.dp else 0.5.dp, if (selected) Palette.Accent else Palette.Stroke, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Palette.TextFaint, modifier = Modifier.width(22.dp))
        Column(Modifier.weight(1f)) {
            Text(s.qualityLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Palette.Text)
            Text(listOfNotNull(s.server, s.sizeMb?.let { "%.0f MB".format(it) }).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Palette.TextDim)
        }
        if (selected) MetaChip("Diputar", tint = Palette.Accent)
    }
}
