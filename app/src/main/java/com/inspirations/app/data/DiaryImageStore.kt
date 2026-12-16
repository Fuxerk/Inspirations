package com.inspirations.app.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

enum class DiaryMediaKind(val label: String) {
    IMAGE("图片"),
    GIF("GIF"),
    VIDEO("视频")
}

class DiaryImageStore(context: Context) {

    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "diary_images").apply { mkdirs() }

    fun fileFor(name: String): File = File(dir, File(name).name)

    fun exists(name: String): Boolean = fileFor(name).isFile

    fun kindOf(name: String): DiaryMediaKind {
        val lower = name.lowercase()
        val ext = lower.substringAfterLast('.', "")
        if (ext == "gif" || lower.startsWith("gif_")) return DiaryMediaKind.GIF
        if (ext in VIDEO_EXTENSIONS || lower.startsWith("vid_")) return DiaryMediaKind.VIDEO
        return DiaryMediaKind.IMAGE
    }

    fun importFromUri(uri: Uri): String? {
        var temp: File? = null
        return try {
            val resolver = appContext.contentResolver
            val mime = runCatching { resolver.getType(uri) }.getOrNull()
                ?.lowercase()?.substringBefore(';')?.trim().orEmpty()
            if (mime.isNotEmpty() && !mime.startsWith("image/") && !mime.startsWith("video/") &&
                mime != "application/octet-stream" && mime != "binary/octet-stream"
            ) {
                return null
            }
            val displayName = runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()
            val tmp = File(dir, "tmp_${UUID.randomUUID()}")
            temp = tmp
            var total = 0L
            val input = resolver.openInputStream(uri) ?: return null
            input.use { source ->
                tmp.outputStream().use { sink ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) return null
                        sink.write(buffer, 0, read)
                    }
                }
            }
            if (tmp.length() <= 0L) return null
            val kind = detectKind(tmp, mime, displayName) ?: return null
            val ext = extensionFor(kind, mime, displayName)
            val prefix = when (kind) {
                DiaryMediaKind.IMAGE -> "img"
                DiaryMediaKind.GIF -> "gif"
                DiaryMediaKind.VIDEO -> "vid"
            }
            val name = newName(prefix, ext)
            val target = File(dir, name)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
            }
            temp = null
            name
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { temp?.delete() }
        }
    }

    fun importFromStream(sourceName: String, input: InputStream): String? {
        var temp: File? = null
        return try {
            val tmp = File(dir, "tmp_${UUID.randomUUID()}")
            temp = tmp
            var total = 0L
            tmp.outputStream().use { sink ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_IMPORT_BYTES) return null
                    sink.write(buffer, 0, read)
                }
            }
            if (tmp.length() <= 0L) return null
            val kind = detectKind(tmp, "", sourceName) ?: return null
            val ext = extensionFor(kind, "", sourceName)
            val prefix = when (kind) {
                DiaryMediaKind.IMAGE -> "img"
                DiaryMediaKind.GIF -> "gif"
                DiaryMediaKind.VIDEO -> "vid"
            }
            val name = newName(prefix, ext)
            val target = File(dir, name)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
            }
            temp = null
            name
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { temp?.delete() }
        }
    }

    fun importFromClipboard(): String? {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip ?: return null
        val resolver = appContext.contentResolver

        for (uri in extractUris(clip)) {
            val type = runCatching { resolver.getType(uri) }.getOrNull()?.lowercase()
            if (type == null || type.startsWith("image/") || type.startsWith("text/uri-list") || type == "application/octet-stream") {
                importFromUri(uri)?.let { return it }
            }
        }

        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i)
            val candidates = mutableListOf<String>()
            item.htmlText?.toString()?.let { html ->
                candidates += extractHtmlImageSources(html)
                candidates += extractTextImageSources(html)
            }
            item.text?.toString()?.let { text ->
                candidates += extractTextImageSources(text)
            }
            val coerced = runCatching { item.coerceToText(appContext)?.toString() }.getOrNull()
            if (!coerced.isNullOrBlank()) {
                candidates += extractHtmlImageSources(coerced)
                candidates += extractTextImageSources(coerced)
            }
            for (candidate in candidates.distinct()) {
                importFromSource(candidate)?.let { return it }
            }
        }
        return null
    }

    fun hasClipboardImage(): Boolean {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        val clip = clipboard.primaryClip ?: return false
        if (extractUris(clip).isNotEmpty()) return true
        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i)
            val texts = listOfNotNull(item.htmlText?.toString(), item.text?.toString())
            if (texts.any { extractHtmlImageSources(it).isNotEmpty() || extractTextImageSources(it).isNotEmpty() }) {
                return true
            }
        }
        return false
    }

    private fun newName(prefix: String, ext: String): String =
        "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"

    private fun detectKind(file: File, mime: String, displayName: String?): DiaryMediaKind? {
        val header = ByteArray(16)
        val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(-1)
        fun startsWith(vararg bytes: Int): Boolean =
            read >= bytes.size && bytes.indices.all { header[it] == bytes[it].toByte() }
        fun ascii(offset: Int, length: Int): String =
            if (read >= offset + length) String(header, offset, length, Charsets.US_ASCII) else ""

        if (read >= 3) {
            if (ascii(0, 3) == "GIF") return DiaryMediaKind.GIF
            if (startsWith(0xFF, 0xD8, 0xFF) || startsWith(0x89, 0x50, 0x4E, 0x47) || startsWith(0x42, 0x4D)) {
                return DiaryMediaKind.IMAGE
            }
            if (ascii(0, 4) == "RIFF") {
                val form = ascii(8, 4)
                if (form == "WEBP") return DiaryMediaKind.IMAGE
                if (form == "AVI ") return DiaryMediaKind.VIDEO
            }
            if (ascii(4, 4) == "ftyp") {
                val brand = ascii(8, 4).lowercase()
                return if (brand in IMAGE_FTYP_BRANDS) DiaryMediaKind.IMAGE else DiaryMediaKind.VIDEO
            }
            if (startsWith(0x1A, 0x45, 0xDF, 0xA3)) return DiaryMediaKind.VIDEO
            if (ascii(0, 3) == "FLV") return DiaryMediaKind.VIDEO
            if (startsWith(0x00, 0x00, 0x01, 0xBA) || startsWith(0x00, 0x00, 0x01, 0xB3)) return DiaryMediaKind.VIDEO
        }
        if (mime.startsWith("image/")) {
            return if (mime == "image/gif") DiaryMediaKind.GIF else DiaryMediaKind.IMAGE
        }
        if (mime.startsWith("video/")) return DiaryMediaKind.VIDEO
        val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return when (ext) {
            "gif" -> DiaryMediaKind.GIF
            "jpg", "jpeg", "png", "webp", "bmp", "heic", "heif", "avif" -> DiaryMediaKind.IMAGE
            in VIDEO_EXTENSIONS -> DiaryMediaKind.VIDEO
            else -> null
        }
    }

    private fun extensionFor(kind: DiaryMediaKind, mime: String, displayName: String?): String {
        val fromMime = when (mime) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/bmp" -> "bmp"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/avif" -> "avif"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "video/quicktime" -> "mov"
            "video/3gpp" -> "3gp"
            "video/x-matroska" -> "mkv"
            "video/x-msvideo" -> "avi"
            "video/x-flv" -> "flv"
            "video/mpeg" -> "mpg"
            else -> null
        }
        if (fromMime != null) return fromMime
        val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return when (kind) {
            DiaryMediaKind.GIF -> "gif"
            DiaryMediaKind.IMAGE -> if (ext in IMAGE_EXTENSIONS) ext else "img"
            DiaryMediaKind.VIDEO -> if (ext in VIDEO_EXTENSIONS) ext else "mp4"
        }
    }

    private fun extractUris(clip: ClipData): List<Uri> {
        val result = LinkedHashSet<Uri>()
        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i)
            item.uri?.let { result += it }
            val intent = item.intent ?: continue
            intent.data?.let { result += it }
            intent.clipData?.let { inner ->
                for (j in 0 until inner.itemCount) {
                    inner.getItemAt(j).uri?.let { result += it }
                }
            }
            val extras = intent.extras ?: continue
            val stream = extras.get(Intent.EXTRA_STREAM)
            when (stream) {
                is Uri -> result += stream
                is ArrayList<*> -> stream.filterIsInstance<Uri>().forEach { result += it }
                is Array<*> -> stream.filterIsInstance<Uri>().forEach { result += it }
                is String -> contentUriOrNull(stream)?.let { result += it }
            }
            extras.getCharSequence(Intent.EXTRA_TEXT)?.toString()?.let { text ->
                contentUriOrNull(text.trim())?.let { result += it }
            }
        }
        return result.toList()
    }

    private fun contentUriOrNull(value: String): Uri? {
        if (!value.startsWith("content://", ignoreCase = true) && !value.startsWith("file://", ignoreCase = true)) {
            return null
        }
        return runCatching { Uri.parse(value) }.getOrNull()
    }

    private fun extractHtmlImageSources(html: String): List<String> {
        val result = mutableListOf<String>()
        val attrRegex = Regex(
            "(?is)(?:data-original|data-src|src)\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)'|([^\\s>]+))"
        )
        Regex("(?is)<img\\b[^>]*>").findAll(html).forEach { tag ->
            attrRegex.findAll(tag.value).forEach { match ->
                val value = match.groupValues[1]
                    .ifEmpty { match.groupValues[2] }
                    .ifEmpty { match.groupValues[3] }
                    .trim()
                if (value.isNotEmpty() && !value.startsWith("data:image/svg", ignoreCase = true)) {
                    result += decodeHtmlEntities(value)
                }
            }
        }
        Regex("(?is)url\\(\\s*['\"]?((?:https?:)?//[^)'\"]+|data:image/[^)'\"]+)['\"]?\\s*\\)").findAll(html).forEach { match ->
            result += decodeHtmlEntities(match.groupValues[1].trim())
        }
        return result.map { if (it.startsWith("//")) "https:$it" else it }.distinct()
    }

    private fun extractTextImageSources(raw: String): List<String> {
        val text = raw.trim()
        if (text.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        DATA_URL_REGEX.findAll(text).forEach { result += it.value }
        URI_REGEX.findAll(text).forEach { match ->
            result += match.value.trimEnd(')', ']', '}', ',', '.', ';', '，', '。', '；', '、', '"', '\'')
        }
        HTTP_URL_REGEX.findAll(text).forEach { match ->
            result += match.value.trimEnd(')', ']', '}', ',', '.', ';', '，', '。', '；', '、', '"', '\'')
        }
        return result.filter { it.length > 4 }.distinct()
    }

    private fun decodeHtmlEntities(input: String): String {
        if ('&' !in input) return input
        var text = input
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
        text = NUMERIC_ENTITY_REGEX.replace(text) { match ->
            val code = runCatching {
                if (match.groupValues[1].isNotEmpty()) match.groupValues[2].toInt(16) else match.groupValues[2].toInt()
            }.getOrNull()
            if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
        }
        return text.replace("&amp;", "&")
    }

    private fun importFromSource(source: String): String? {
        val value = source.trim().trim('"', '\'')
        if (value.isEmpty()) return null
        if (value.startsWith("data:image/", ignoreCase = true)) return importFromDataUrl(value)
        if (value.startsWith("content://", ignoreCase = true) || value.startsWith("file://", ignoreCase = true)) {
            val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return null
            return importFromUri(uri)
        }
        val normalized = if (value.startsWith("//")) "https:$value" else value
        if (normalized.startsWith("http://", ignoreCase = true) || normalized.startsWith("https://", ignoreCase = true)) {
            return importFromHttp(normalized)
        }
        return null
    }

    private fun importFromDataUrl(dataUrl: String): String? = runCatching {
        val comma = dataUrl.indexOf(',')
        if (comma <= 0) return null
        val header = dataUrl.substring(0, comma).lowercase()
        if (!header.startsWith("data:image/") || ";base64" !in header) return null
        val mime = header.removePrefix("data:").substringBefore(';')
        val bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT)
        if (bytes.isEmpty()) return null
        val isGif = mime == "image/gif" ||
            (bytes.size >= 3 && String(bytes, 0, 3, Charsets.US_ASCII) == "GIF")
        val ext = when {
            isGif -> "gif"
            mime == "image/png" -> "png"
            mime == "image/jpeg" || mime == "image/jpg" -> "jpg"
            mime == "image/webp" -> "webp"
            else -> "img"
        }
        val name = newName(if (isGif) "gif" else "img", ext)
        val target = File(dir, name)
        target.outputStream().use { it.write(bytes) }
        if (target.length() <= 0L) {
            target.delete()
            null
        } else {
            name
        }
    }.getOrNull()

    private fun importFromHttp(rawUrl: String): String? {
        var connection: HttpURLConnection? = null
        var temp: File? = null
        return try {
            val url = URL(rawUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 12_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", DESKTOP_USER_AGENT)
                setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/gif,image/*,*/*;q=0.8")
                setRequestProperty("Referer", "https://${url.host}/")
            }
            connection = conn
            if (conn.responseCode !in 200..299) return null
            val contentType = conn.contentType.orEmpty().lowercase().substringBefore(';').trim()
            if (contentType.isNotEmpty()
                && !contentType.startsWith("image/")
                && contentType != "application/octet-stream"
                && contentType != "binary/octet-stream"
            ) {
                return null
            }
            val contentLength = runCatching { conn.contentLengthLong }.getOrDefault(-1L)
            if (contentLength > MAX_HTTP_IMAGE_BYTES) return null
            val tmp = File(dir, "tmp_${UUID.randomUUID()}")
            temp = tmp
            var total = 0L
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_HTTP_IMAGE_BYTES) throw IllegalStateException("图片过大")
                        output.write(buffer, 0, read)
                    }
                }
            }
            if (tmp.length() <= 0L) return null
            val fallbackName = url.path.substringAfterLast('/').substringBefore('?')
            val kind = detectKind(tmp, contentType, fallbackName) ?: return null
            if (kind == DiaryMediaKind.VIDEO) return null
            val ext = extensionFor(kind, contentType, fallbackName)
            val name = newName(if (kind == DiaryMediaKind.GIF) "gif" else "img", ext)
            val target = File(dir, name)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
            }
            temp = null
            name
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { connection?.disconnect() }
            runCatching { temp?.delete() }
        }
    }

    fun delete(name: String) {
        runCatching { fileFor(name).delete() }
    }

    fun deleteOrphans(used: Set<String>) {
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name !in used) file.delete()
            }
        }
    }

    companion object {
        private const val MAX_HTTP_IMAGE_BYTES = 25L * 1024 * 1024
        private const val MAX_IMPORT_BYTES = 512L * 1024 * 1024
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val DATA_URL_REGEX = Regex("(?is)data:image/[a-z0-9.+-]+;base64,[A-Za-z0-9+/=]+")
        private val HTTP_URL_REGEX = Regex("(?i)https?://[^\\s\"'<>]+")
        private val URI_REGEX = Regex("(?i)(?:content|file)://[^\\s\"'<>]+")
        private val NUMERIC_ENTITY_REGEX = Regex("&#(x?)([0-9a-fA-F]+);")
        private val IMAGE_FTYP_BRANDS = setOf("heic", "heix", "hevc", "hevx", "mif1", "msf1", "avif", "avis")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic", "heif", "avif", "img")
        private val VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mov", "webm", "mkv", "3gp", "3g2", "avi", "flv", "ts", "mpg", "mpeg")
    }
}
