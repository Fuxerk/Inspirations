package com.inspirations.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.content.Intent
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image as ImageIcon
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.DiaryMediaKind
import com.inspirations.app.ui.theme.LocalInspoPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private fun decodeSampledBitmap(file: File, target: Int = 512): ImageBitmap? = runCatching {
    if (!file.isFile) return@runCatching null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth > 0 && bounds.outHeight > 0 &&
        (bounds.outWidth / (sample * 2) >= target || bounds.outHeight / (sample * 2) >= target)
    ) {
        sample *= 2
    }
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?.asImageBitmap()
}.getOrNull()

private fun decodeImageRatio(file: File): Float {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 1.5f
    return (bounds.outWidth.toFloat() / bounds.outHeight.toFloat()).coerceIn(0.6f, 2.2f)
}

private fun videoFrame(file: File): ImageBitmap? = runCatching {
    if (!file.isFile) return@runCatching null
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(file.path)
        val frame = retriever.getFrameAtTime(-1)
        frame?.let { bitmap ->
            val maxSide = maxOf(bitmap.width, bitmap.height)
            val scaled = if (maxSide > 720) {
                val scale = 720f / maxSide
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            scaled.asImageBitmap()
        }
    } finally {
        runCatching { retriever.release() }
    }
}.getOrNull()

private val bitmapCache = object : LruCache<String, ImageBitmap>(
    (Runtime.getRuntime().maxMemory() / 8L)
        .coerceIn(8L * 1024 * 1024, 32L * 1024 * 1024)
        .toInt()
) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        value.asAndroidBitmap().allocationByteCount.coerceAtLeast(1)
}

private val ratioCache = LruCache<String, Float>(64)

private fun cachedBitmap(key: String, decode: () -> ImageBitmap?): ImageBitmap? {
    bitmapCache.get(key)?.let { return it }
    val bitmap = decode() ?: return null
    bitmapCache.put(key, bitmap)
    return bitmap
}

private fun cachedRatio(name: String, file: File): Float {
    val key = "ratio:$name"
    ratioCache.get(key)?.let { return it }
    return decodeImageRatio(file).also { ratioCache.put(key, it) }
}

@Composable
fun DiaryThumbnail(
    name: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val palette = LocalInspoPalette.current
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    val kind = remember(name) { store.kindOf(name) }
    val cacheKey = if (kind == DiaryMediaKind.VIDEO) "video:$name" else "thumb:$name"
    val bitmap by produceState<ImageBitmap?>(initialValue = bitmapCache.get(cacheKey), name) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                cachedBitmap(cacheKey) {
                    val file = store.fileFor(name)
                    if (kind == DiaryMediaKind.VIDEO) videoFrame(file) else decodeSampledBitmap(file)
                }
            }
        }
    }
    val label = when (kind) {
        DiaryMediaKind.IMAGE -> "日记图片"
        DiaryMediaKind.GIF -> "日记 GIF"
        DiaryMediaKind.VIDEO -> "日记视频"
    }
    Box(
        modifier = modifier.background(palette.inset),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = label,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = when (kind) {
                    DiaryMediaKind.VIDEO -> Icons.Rounded.Videocam
                    DiaryMediaKind.GIF -> Icons.Rounded.GifBox
                    DiaryMediaKind.IMAGE -> Icons.Rounded.ImageIcon
                },
                contentDescription = label,
                tint = palette.textTertiary,
                modifier = Modifier.size(22.dp)
            )
        }
        when (kind) {
            DiaryMediaKind.VIDEO -> {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            DiaryMediaKind.GIF -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "GIF",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            DiaryMediaKind.IMAGE -> Unit
        }
    }
}

@Composable
fun DiaryImageFull(name: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val palette = LocalInspoPalette.current
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    val state by produceState<Pair<ImageBitmap?, Float>?>(initialValue = null, name) {
        val cacheKey = "full:$name:1280"
        val readyBitmap = bitmapCache.get(cacheKey)
        val readyRatio = ratioCache.get("ratio:$name")
        if (readyBitmap != null && readyRatio != null) {
            value = readyBitmap to readyRatio
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val file = store.fileFor(name)
            val ratio = cachedRatio(name, file)
            cachedBitmap(cacheKey) { decodeSampledBitmap(file, target = 1280) } to ratio
        }
    }
    val ratio = state?.second ?: 1.5f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.inset)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick).testTag("diary-media-viewable")
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val image = state?.first
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = "日记图片",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.ImageIcon,
                contentDescription = "日记图片",
                tint = palette.textTertiary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun DiaryGifPlayer(name: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val palette = LocalInspoPalette.current
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    val ratio by produceState(initialValue = ratioCache.get("ratio:$name") ?: 1.5f, name) {
        if (ratioCache.get("ratio:$name") == null) {
            value = withContext(Dispatchers.IO) { cachedRatio(name, store.fileFor(name)) }
        }
    }
    var loaded by remember(name) { mutableStateOf(false) }
    var failed by remember(name) { mutableStateOf(false) }
    val gifCacheKey = "gif:$name:1280"
    val staticBitmap by produceState<ImageBitmap?>(initialValue = bitmapCache.get(gifCacheKey), name) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                cachedBitmap(gifCacheKey) { decodeSampledBitmap(store.fileFor(name), target = 1280) }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.inset),
        contentAlignment = Alignment.Center
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !failed) {
            AndroidView(
                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                update = { imageView ->
                    if (!loaded) {
                        loaded = true
                        runCatching {
                            val file = store.fileFor(name)
                            val source = ImageDecoder.createSource(file)
                            val drawable = ImageDecoder.decodeDrawable(source)
                            imageView.contentDescription = "日记 GIF"
                            imageView.setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        }.onFailure { failed = true }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || failed) {
            val image = staticBitmap
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "日记 GIF",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.GifBox,
                    contentDescription = "日记 GIF",
                    tint = palette.textTertiary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onClick)
                    .testTag("diary-media-viewable")
            )
        }
    }
}

fun openDiaryVideoExternally(context: Context, name: String) {
    val store = DiaryImageStore(context)
    val file = store.fileFor(name)
    if (!file.isFile) {
        Toast.makeText(context, "视频文件不存在", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, "选择播放器").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }.onFailure {
        Toast.makeText(context, "没有可用的视频播放器", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun DiaryVideoPlayer(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    fun openExternally() = openDiaryVideoExternally(context, name)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
            .testTag("diary-video-player"),
        contentAlignment = Alignment.Center
    ) {
        DiaryThumbnail(
            name = name,
            modifier = Modifier
                .fillMaxSize()
                .clickable { openExternally() },
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { openExternally() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = "播放视频",
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }
    }
}

@Composable
fun DiaryRichMedia(name: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    when (remember(name) { store.kindOf(name) }) {
        DiaryMediaKind.VIDEO -> DiaryVideoPlayer(name, modifier)
        DiaryMediaKind.GIF -> DiaryGifPlayer(name, modifier, onClick)
        DiaryMediaKind.IMAGE -> DiaryImageFull(name, modifier, onClick)
    }
}

@Composable
private fun ViewerBitmap(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    val cacheKey = "viewer:$name:2048"
    val bitmap by produceState<ImageBitmap?>(initialValue = bitmapCache.get(cacheKey), name) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                cachedBitmap(cacheKey) { decodeSampledBitmap(store.fileFor(name), target = 2048) }
            }
        }
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = "查看图片",
            contentScale = ContentScale.Fit,
            modifier = modifier.testTag("diary-media-viewer-image")
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.ImageIcon,
                contentDescription = "查看图片",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

@Composable
private fun ViewerGif(name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    var loaded by remember(name) { mutableStateOf(false) }
    var failed by remember(name) { mutableStateOf(false) }
    val gifCacheKey = "viewer-gif:$name:2048"
    val fallback by produceState<ImageBitmap?>(initialValue = bitmapCache.get(gifCacheKey), name) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                cachedBitmap(gifCacheKey) { decodeSampledBitmap(store.fileFor(name), target = 2048) }
            }
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !failed) {
            AndroidView(
                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                update = { imageView ->
                    if (!loaded) {
                        loaded = true
                        runCatching {
                            val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(store.fileFor(name)))
                            imageView.contentDescription = "查看图片"
                            imageView.setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        }.onFailure { failed = true }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || failed) {
            val image = fallback
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "查看图片",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().testTag("diary-media-viewer-image")
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.GifBox,
                    contentDescription = "查看图片",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun DiaryMediaViewer(name: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { DiaryImageStore(context) }
    val kind = remember(name) { store.kindOf(name) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .tapHapticFeedback()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("diary-media-viewer"),
            contentAlignment = Alignment.Center
        ) {
            when (kind) {
                DiaryMediaKind.VIDEO -> DiaryThumbnail(
                    name = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                DiaryMediaKind.GIF -> ViewerGif(name = name, modifier = Modifier.fillMaxSize())
                DiaryMediaKind.IMAGE -> ViewerBitmap(name = name, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(onClick = onDismiss)
                    .testTag("diary-media-viewer-close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭大图",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
