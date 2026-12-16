@file:OptIn(ExperimentalMaterial3Api::class)

package com.talon.vault.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talon.vault.core.util.formatAddedAt
import com.talon.vault.core.util.formatBytes
import com.talon.vault.core.util.formatDuration
import com.talon.vault.core.util.isPdf
import com.talon.vault.core.util.isTextLike
import com.talon.vault.core.util.kindOfLabelKey
import com.talon.vault.domain.model.VaultItem
import com.talon.vault.domain.model.VaultKind
import com.talon.vault.ui.AppViewModel
import com.talon.vault.ui.ViewerState
import com.talon.vault.ui.components.IconCircle
import com.talon.vault.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_TEXT_PREVIEW_BYTES = 512L * 1024L

@Composable
fun ViewerScreen(vm: AppViewModel, onRequestExport: (VaultItem) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val state by vm.viewerState.collectAsStateWithLifecycle()
    BackHandler { vm.closeViewer() }

    val title = when (val s = state) {
        is ViewerState.Loading -> s.item.name
        is ViewerState.Ready -> s.item.name
        is ViewerState.Error -> s.item?.name ?: tr("viewer_title")
        else -> tr("viewer_title")
    }
    val ready = state as? ViewerState.Ready

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { vm.closeViewer() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("action_back")
                        )
                    }
                },
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (ready != null) {
                        IconButton(onClick = { vm.shareItem(ready.item.id) }) {
                            Icon(Icons.Rounded.Share, contentDescription = tr("viewer_share"))
                        }
                        IconButton(onClick = { onRequestExport(ready.item) }) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = tr("viewer_export"))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    scrolledContainerColor = scheme.background,
                    titleContentColor = scheme.onBackground,
                    navigationIconContentColor = scheme.onBackground,
                    actionIconContentColor = scheme.onSurfaceVariant
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val s = state) {
                is ViewerState.Empty -> {}
                is ViewerState.Loading -> ViewerLoading(s.item.name)
                is ViewerState.Error -> ViewerError(
                    message = s.message,
                    onRetry = { vm.retryViewer() },
                    onBack = { vm.closeViewer() }
                )
                is ViewerState.Ready -> ViewerReady(
                    item = s.item,
                    file = s.file,
                    onRequestExport = onRequestExport
                )
            }
        }
    }
}

@Composable
private fun ViewerLoading(name: String) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = scheme.primary, strokeWidth = 3.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("viewer_loading"),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ViewerError(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconCircle(
            icon = Icons.Rounded.ErrorOutline,
            size = 84.dp,
            iconSize = 38.dp,
            container = scheme.errorContainer.copy(alpha = 0.5f),
            tint = scheme.error
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("viewer_error"),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
        ) {
            Text(tr("action_retry"))
        }
        TextButton(onClick = onBack) {
            Text(tr("action_back"), color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ViewerReady(item: VaultItem, file: File, onRequestExport: (VaultItem) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KindBadge(item.kind, size = 36, corner = 10, iconSize = 18)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = tr(kindOfLabelKey(item.kind)) + " · " + formatBytes(item.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface
                )
                if (item.addedAt > 0) {
                    Text(
                        text = formatAddedAt(item.addedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                item.kind == VaultKind.IMAGE -> ImagePreview(file, item.name)
                item.kind == VaultKind.VIDEO -> VideoPreview(file)
                item.kind == VaultKind.AUDIO -> AudioPreview(file, item.name)
                isPdf(item.name, item.mime) -> PdfPreview(file, item.name)
                isTextLike(item.name, item.mime) -> TextPreview(file)
                else -> UnsupportedPreview(item, onRequestExport)
            }
        }

        Text(
            text = tr("viewer_meta"),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun UnsupportedPreview(item: VaultItem, onRequestExport: (VaultItem) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconCircle(
            icon = Icons.Rounded.InsertDriveFile,
            size = 88.dp,
            iconSize = 40.dp,
            container = scheme.surfaceContainerHigh,
            tint = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("viewer_no_preview"),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { onRequestExport(item) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
        ) {
            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("viewer_export"))
        }
    }
}

/* ── Image ─────────────────────────────────────────────── */

@Composable
private fun ImagePreview(file: File, name: String) {
    val scheme = MaterialTheme.colorScheme
    var bitmap by remember(file.path) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file.path) { mutableStateOf(false) }
    LaunchedEffect(file.path) {
        val decoded = withContext(Dispatchers.IO) {
            try {
                decodeSampledBitmap(file, 2048)
            } catch (e: Exception) {
                null
            }
        }
        if (decoded == null) failed = true else bitmap = decoded
    }
    when {
        failed -> Text(tr("viewer_error"), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        bitmap == null -> CircularProgressIndicator(color = scheme.primary, strokeWidth = 3.dp)
        else -> ZoomableImage(bitmap = bitmap as Bitmap, contentDescription = name)
    }
}

private fun decodeSampledBitmap(file: File, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    var w = bounds.outWidth
    var h = bounds.outHeight
    while (w / 2 >= maxDimension && h / 2 >= maxDimension) {
        sample *= 2
        w /= 2
        h /= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeFile(file.absolutePath, options)
}

@Composable
private fun ZoomableImage(bitmap: Bitmap, contentDescription: String) {
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
        scale = newScale
        offset = if (newScale <= 1f) Offset.Zero else offset + panChange
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .transformable(state = transformState)
            .pointerInput(bitmap) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
    }
}

/* ── Video ─────────────────────────────────────────────── */

@Composable
private fun VideoPreview(file: File) {
    val scheme = MaterialTheme.colorScheme
    var ratio by remember(file.path) { mutableFloatStateOf(16f / 9f) }
    LaunchedEffect(file.path) {
        val measured = withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(file.absolutePath)
                val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (w > 0 && h > 0) {
                    if (rot == 90 || rot == 270) h.toFloat() / w else w.toFloat() / h
                } else {
                    16f / 9f
                }
            } catch (e: Exception) {
                16f / 9f
            } finally {
                try {
                    mmr.release()
                } catch (_: Exception) {
                }
            }
        }
        ratio = measured.coerceIn(0.3f, 3.2f)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = android.widget.MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoPath(file.absolutePath)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                }
            },
            onRelease = { view ->
                try {
                    view.stopPlayback()
                } catch (_: Exception) {
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr("viewer_meta"),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant
        )
    }
}

/* ── Audio ─────────────────────────────────────────────── */

@Composable
private fun AudioPreview(file: File, name: String) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var player by remember(file.path) { mutableStateOf<MediaPlayer?>(null) }
    var prepared by remember(file.path) { mutableStateOf(false) }
    var playing by remember(file.path) { mutableStateOf(false) }
    var failed by remember(file.path) { mutableStateOf(false) }
    var duration by remember(file.path) { mutableIntStateOf(0) }
    var position by remember(file.path) { mutableIntStateOf(0) }

    DisposableEffect(file.path) {
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { p ->
                duration = p.duration.coerceAtLeast(0)
                prepared = true
            }
            mp.setOnCompletionListener { p ->
                playing = false
                position = 0
                try {
                    p.seekTo(0)
                } catch (_: Exception) {
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                failed = true
                playing = false
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            failed = true
        }
        onDispose {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
            player = null
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            val mp = player
            if (mp != null) {
                try {
                    position = mp.currentPosition.coerceAtLeast(0)
                } catch (_: Exception) {
                }
            }
            delay(200L)
        }
    }

    if (failed) {
        Text(tr("viewer_error"), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(168.dp)
                .clip(CircleShape)
                .background(scheme.primaryContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Audiotrack,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(72.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(18.dp))
        Slider(
            value = position.toFloat().coerceIn(0f, maxOf(duration.toFloat(), 1f)),
            onValueChange = { value ->
                val target = value.toInt()
                position = target
                try {
                    if (prepared) player?.seekTo(target)
                } catch (_: Exception) {
                }
            },
            valueRange = 0f..maxOf(duration.toFloat(), 1f),
            enabled = prepared,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatDuration(position.toLong()), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Text(formatDuration(duration.toLong()), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(18.dp))
        FilledIconButton(
            onClick = {
                val mp = player ?: return@FilledIconButton
                if (!prepared) return@FilledIconButton
                try {
                    if (mp.isPlaying) {
                        mp.pause()
                        playing = false
                    } else {
                        mp.start()
                        playing = true
                    }
                } catch (_: Exception) {
                }
            },
            enabled = prepared,
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary
            )
        ) {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) tr("viewer_pause") else tr("viewer_play"),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

/* ── PDF ───────────────────────────────────────────────── */

@Composable
private fun PdfPreview(file: File, name: String) {
    val scheme = MaterialTheme.colorScheme
    var bitmap by remember(file.path) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(file.path) { mutableStateOf(false) }
    LaunchedEffect(file.path) {
        val rendered = withContext(Dispatchers.IO) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (renderer.pageCount <= 0) return@withContext null
                val page = renderer.openPage(0)
                try {
                    val targetWidth = 1240
                    val scale = targetWidth.toFloat() / page.width.toFloat()
                    val targetHeight = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                } finally {
                    try {
                        page.close()
                    } catch (_: Exception) {
                    }
                }
            } catch (e: Exception) {
                null
            } finally {
                try {
                    renderer?.close()
                } catch (_: Exception) {
                }
                try {
                    pfd?.close()
                } catch (_: Exception) {
                }
            }
        }
        if (rendered == null) failed = true else bitmap = rendered
    }
    when {
        failed -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconCircle(
                    icon = Icons.Rounded.InsertDriveFile,
                    size = 80.dp,
                    iconSize = 36.dp,
                    container = scheme.surfaceContainerHigh,
                    tint = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr("viewer_no_preview"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        bitmap == null -> CircularProgressIndicator(color = scheme.primary, strokeWidth = 3.dp)
        else -> {
            val bmp = bitmap as Bitmap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = name,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

/* ── Text ──────────────────────────────────────────────── */

private sealed interface TextPreviewState {
    data object Loading : TextPreviewState
    data object TooLarge : TextPreviewState
    data object Error : TextPreviewState
    data class Content(val text: String) : TextPreviewState
}

@Composable
private fun TextPreview(file: File) {
    val scheme = MaterialTheme.colorScheme
    val state by produceState<TextPreviewState>(initialValue = TextPreviewState.Loading, key1 = file.path) {
        value = withContext(Dispatchers.IO) {
            try {
                if (file.length() > MAX_TEXT_PREVIEW_BYTES) {
                    TextPreviewState.TooLarge
                } else {
                    TextPreviewState.Content(file.readText(Charsets.UTF_8))
                }
            } catch (e: Exception) {
                TextPreviewState.Error
            }
        }
    }
    when (val s = state) {
        is TextPreviewState.Loading -> CircularProgressIndicator(color = scheme.primary, strokeWidth = 3.dp)
        is TextPreviewState.TooLarge -> InfoMessage(tr("viewer_too_large"))
        is TextPreviewState.Error -> InfoMessage(tr("viewer_error"))
        is TextPreviewState.Content -> {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceContainerLow,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                SelectionContainer {
                    Text(
                        text = s.text.ifEmpty { " " },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 21.sp,
                            fontSize = 13.sp
                        ),
                        color = scheme.onSurface,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoMessage(message: String) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp)
    )
}
