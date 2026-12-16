package com.inspirations.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.DiaryMediaKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class DiaryImageStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store = DiaryImageStore(context)

    private val pngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4
    )
    private val gifBytes = "GIF89a".toByteArray() + byteArrayOf(1, 0, 1, 0, 0, 0, 0)
    private val mp4Bytes = byteArrayOf(
        0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70,
        0x6D, 0x70, 0x34, 0x32, 0x00, 0x00, 0x00, 0x00
    )

    @Test
    fun importFromUriCopiesBytesAndDeleteOrphansRemovesUnused() {
        val source = File(context.cacheDir, "clip_source_${System.nanoTime()}.png")
        source.writeBytes(pngBytes)
        try {
            val first = store.importFromUri(Uri.fromFile(source))
            val second = store.importFromUri(Uri.fromFile(source))
            assertNotNull("应能从 URI 导入图片", first)
            assertNotNull(first)
            assertNotNull(second)
            assertTrue(store.exists(first!!))
            assertTrue(store.exists(second!!))
            assertTrue(first.startsWith("img_"))
            assertEquals(DiaryMediaKind.IMAGE, store.kindOf(first))
            assertEquals(pngBytes.size.toLong(), store.fileFor(first).length())

            store.deleteOrphans(setOf(first))
            assertTrue("仍被引用的图片应保留", store.exists(first))
            assertFalse("未被引用的图片应清理", store.exists(second))
            store.delete(first)
            assertFalse(store.exists(first))
        } finally {
            source.delete()
        }
    }

    @Test
    fun importFromUriDetectsGifVideoAndRejectsUnsupported() {
        val gifSource = File(context.cacheDir, "clip_${System.nanoTime()}.gif")
        val videoSource = File(context.cacheDir, "clip_${System.nanoTime()}.mp4")
        val badSource = File(context.cacheDir, "clip_${System.nanoTime()}.bin")
        gifSource.writeBytes(gifBytes)
        videoSource.writeBytes(mp4Bytes)
        badSource.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        try {
            val gif = store.importFromUri(Uri.fromFile(gifSource))
            assertNotNull("应能导入 GIF", gif)
            assertTrue(gif!!.startsWith("gif_"))
            assertTrue(gif.endsWith(".gif"))
            assertEquals(DiaryMediaKind.GIF, store.kindOf(gif))
            assertArrayEquals(gifBytes, store.fileFor(gif).readBytes())

            val video = store.importFromUri(Uri.fromFile(videoSource))
            assertNotNull("应能导入视频", video)
            assertTrue(video!!.startsWith("vid_"))
            assertEquals(DiaryMediaKind.VIDEO, store.kindOf(video))
            assertArrayEquals(mp4Bytes, store.fileFor(video).readBytes())

            assertNull("不支持的文件类型应被拒绝", store.importFromUri(Uri.fromFile(badSource)))

            store.delete(gif)
            store.delete(video)
        } finally {
            gifSource.delete()
            videoSource.delete()
            badSource.delete()
        }
    }

    @Test
    fun importFromStreamCopiesOriginalBytesAndDetectsKinds() {
        val png = store.importFromStream("source.png", pngBytes.inputStream())
        val gif = store.importFromStream("source.gif", gifBytes.inputStream())
        val mp4 = store.importFromStream("source.mp4", mp4Bytes.inputStream())
        assertNotNull(png)
        assertNotNull(gif)
        assertNotNull(mp4)
        try {
            assertTrue(png!!.startsWith("img_"))
            assertArrayEquals(pngBytes, store.fileFor(png).readBytes())
            assertTrue(gif!!.startsWith("gif_"))
            assertArrayEquals(gifBytes, store.fileFor(gif).readBytes())
            assertTrue(mp4!!.startsWith("vid_"))
            assertArrayEquals(mp4Bytes, store.fileFor(mp4).readBytes())
            assertNull(store.importFromStream("bad.bin", byteArrayOf(1, 2, 3, 4).inputStream()))
        } finally {
            png?.let { store.delete(it) }
            gif?.let { store.delete(it) }
            mp4?.let { store.delete(it) }
        }
    }

    @Test
    fun importFromClipboardDecodesHtmlDataImage() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val encoded = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        val html = "<p>看这里</p><img src=\"data:image/png;base64,$encoded\">"
        clipboard.setPrimaryClip(ClipData.newHtmlText("图文", "看这里", html))

        assertTrue("应识别剪贴板 HTML 中的图片", store.hasClipboardImage())
        val name = store.importFromClipboard()
        assertNotNull("应能从剪贴板 HTML 图片导入", name)
        assertNotNull(name)
        assertTrue(store.exists(name!!))
        assertArrayEquals(pngBytes, store.fileFor(name).readBytes())
        store.delete(name)
    }

    @Test
    fun importFromClipboardGifDataUrlIsNamedAsGif() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val encoded = Base64.encodeToString(gifBytes, Base64.NO_WRAP)
        val html = "<p>动图</p><img src=\"data:image/gif;base64,$encoded\">"
        clipboard.setPrimaryClip(ClipData.newHtmlText("动图", "动图", html))

        val name = store.importFromClipboard()
        assertNotNull(name)
        assertTrue(name!!.startsWith("gif_"))
        assertEquals(DiaryMediaKind.GIF, store.kindOf(name))
        store.delete(name)
    }

    @Test
    fun importFromClipboardHandlesUriAndRejectsPlainText() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val source = File(context.cacheDir, "clip_uri_${System.nanoTime()}.png")
        source.writeBytes(pngBytes)
        try {
            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "图片", Uri.fromFile(source)))
            assertTrue("应识别剪贴板图片 URI", store.hasClipboardImage())
            val name = store.importFromClipboard()
            assertNotNull("应能从剪贴板 URI 导入图片", name)
            assertNotNull(name)
            assertTrue(store.exists(name!!))
            assertArrayEquals(pngBytes, store.fileFor(name).readBytes())
            store.delete(name)
        } finally {
            source.delete()
        }

        clipboard.setPrimaryClip(ClipData.newPlainText("文字", "今天没有图片"))
        assertFalse("纯文字不应被识别为图片", store.hasClipboardImage())
        assertNull(store.importFromClipboard())
    }
}
