package com.inspirations.app.data

import android.content.ContentResolver
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Inspirations 自有备份归档：ZIP 内 app_data.json + image/ 原始图片、GIF 与视频。 */
class AppBackupArchive(
    private val repository: AppRepository,
    private val images: DiaryImageStore
) {

    fun export(resolver: ContentResolver, uri: Uri, data: AppData) {
        val stream = resolver.openOutputStream(uri, "wt") ?: error("无法打开输出文件")
        ZipOutputStream(BufferedOutputStream(stream)).use { zip ->
            val json = repository.encode(data).toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry(DATA_ENTRY))
            zip.write(json)
            zip.closeEntry()

            val names = (data.diaries + data.trash.mapNotNull { it.diary })
                .flatMap { it.images }
                .map { File(it).name }
                .filter { it.isNotBlank() }
                .distinct()
            names.forEach { name ->
                val file = images.fileFor(name)
                if (!file.isFile || file.length() <= 0L) return@forEach
                val entry = ZipEntry("$IMAGE_DIR$name").apply {
                    method = ZipEntry.STORED
                    size = file.length()
                    compressedSize = file.length()
                    crc = crc32(file)
                }
                zip.putNextEntry(entry)
                file.inputStream().use { input -> input.copyTo(zip, 64 * 1024) }
                zip.closeEntry()
            }
        }
    }

    /** 读取本应用导出的 ZIP 备份；不是自有 ZIP 归档时直接报错。 */
    fun import(resolver: ContentResolver, uri: Uri): AppData {
        val jsonText = try {
            readEntryText(resolver, uri, DATA_ENTRY)
        } catch (t: Throwable) {
            throw IllegalStateException("备份文件无效，请选择由本应用导出的 ZIP 备份", t)
        } ?: error("备份文件无效，请选择由本应用导出的 ZIP 备份")
        val decoded = repository.decode(jsonText)
        val needed = (decoded.diaries + decoded.trash.mapNotNull { it.diary })
            .flatMap { it.images }
            .map { File(it).name }
            .filter { it.isNotBlank() }
            .toSet()
        if (needed.isEmpty()) return decoded

        val created = mutableListOf<String>()
        val mapping = mutableMapOf<String, String>()
        try {
            val stream = resolver.openInputStream(uri) ?: error("无法读取备份文件")
            stream.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zip ->
                    val remaining = needed.toMutableSet()
                    while (remaining.isNotEmpty()) {
                        val entry = zip.nextEntry ?: break
                        if (!entry.isDirectory) {
                            val path = entry.name.replace('\\', '/')
                            if (path.startsWith(IMAGE_DIR)) {
                                val name = path.substringAfterLast('/')
                                if (name in remaining) {
                                    val stored = images.importFromStream(name, zip)
                                    if (stored != null) {
                                        mapping[name] = stored
                                        created += stored
                                    }
                                    remaining.remove(name)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
            val diaries = decoded.diaries.map { diary ->
                diary.copy(images = diary.images.mapNotNull { mapping[File(it).name] }.distinct())
            }
            val trash = decoded.trash.map { item ->
                item.copy(
                    diary = item.diary?.let { diary ->
                        diary.copy(images = diary.images.mapNotNull { mapping[File(it).name] }.distinct())
                    }
                )
            }
            return decoded.copy(diaries = diaries, trash = trash)
        } catch (t: Throwable) {
            created.forEach { images.delete(it) }
            throw t
        }
    }

    private fun readEntryText(resolver: ContentResolver, uri: Uri, entryName: String): String? {
        val stream = resolver.openInputStream(uri) ?: error("无法读取所选文件")
        stream.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!entry.isDirectory) {
                        val path = entry.name.replace('\\', '/')
                        if (path == entryName || path.endsWith("/$entryName")) {
                            return zip.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                    zip.closeEntry()
                }
            }
        }
        return null
    }

    private fun crc32(file: File): Long {
        val crc = CRC32()
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                crc.update(buffer, 0, read)
            }
        }
        return crc.value
    }

    companion object {
        const val DATA_ENTRY = "app_data.json"
        const val IMAGE_DIR = "image/"
    }
}
