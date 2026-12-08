package app.cineshelf.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import app.cineshelf.data.PlayItem
import app.cineshelf.data.UiState
import app.cineshelf.data.resolvePlayItem
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    state: UiState,
    itemId: String,
    onBack: () -> Unit,
    onSaveProgress: (String, Long, Long) -> Unit,
    onPlayNext: (String) -> Unit,
) {
    val item = remember(itemId, state.titles) { state.resolvePlayItem(itemId) }
    val startPosition = remember(itemId) { state.progress[itemId]?.positionMs ?: 0L }

    if (item == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            MessageState(
                Icons.Filled.Info, "This title can't be played",
                "It has no authorized playable asset, or it was removed from its catalog.",
                actionLabel = "Go back", onAction = onBack,
            )
        }
    } else {
        PlayerContent(item, startPosition, onBack, onSaveProgress, onPlayNext)
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerContent(
    item: PlayItem,
    startPositionMs: Long,
    onBack: () -> Unit,
    onSaveProgress: (String, Long, Long) -> Unit,
    onPlayNext: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var error by remember(item.itemId) { mutableStateOf<String?>(null) }
    var buffering by remember(item.itemId) { mutableStateOf(true) }
    var ended by remember(item.itemId) { mutableStateOf(false) }
    val exo = remember(item.itemId) { ExoPlayer.Builder(context).build() }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { error = describe(e) }
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
                ended = playbackState == Player.STATE_ENDED
            }
        }
        exo.addListener(listener)
        val media = MediaItem.Builder().setUri(item.url).apply { item.mimeType?.let { setMimeType(it) } }.build()
        exo.setMediaItem(media, startPositionMs)
        exo.prepare()
        exo.playWhenReady = true
        onDispose {
            val d = exo.duration
            if (d > 0) onSaveProgress(item.itemId, exo.currentPosition, d)
            exo.removeListener(listener)
            exo.release()
        }
    }

    // Pause when the app goes to the background.
    DisposableEffect(lifecycleOwner, exo) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) exo.pause() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Save watch progress every few seconds while playing.
    LaunchedEffect(exo) {
        while (true) {
            delay(5_000)
            val d = exo.duration
            if (exo.isPlaying && d > 0) onSaveProgress(item.itemId, exo.currentPosition, d)
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text(item.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exo
                        useController = true
                        controllerShowTimeoutMs = 3_000
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update = { it.player = exo },
            )
            val err = error
            if (err != null) {
                Column(
                    Modifier.fillMaxSize().background(Color(0xE6000000)).padding(16.dp).semantics { liveRegion = LiveRegionMode.Assertive },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(6.dp))
                    Text(err, color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { error = null; exo.prepare(); exo.play() }) { Text("Try again") }
                        OutlinedButton(onClick = onBack) { Text("Go back") }
                    }
                }
            } else if (buffering) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = Amber)
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.title, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            item.subtitle?.let { Text(it, color = Muted, style = MaterialTheme.typography.titleMedium) }
            val next = item.nextItemId
            if (ended && next != null) {
                Button(onClick = { onPlayNext(next) }, modifier = Modifier.padding(top = 8.dp)) { Text("Play next episode") }
            }
        }
    }
}

private fun describe(e: PlaybackException): String = when (e.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Can't reach the video server. Check your connection and try again."
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "The server couldn't provide this video. It may have been moved or removed."
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED ->
        "This video's format isn't supported on this device."
    else -> "Playback failed (${e.errorCodeName})."
}
