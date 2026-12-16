package com.inspirations.app

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppBackupArchive
import com.inspirations.app.data.AppData
import com.inspirations.app.data.AppRepository
import com.inspirations.app.data.CounterCheckIn
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryComment
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.DiaryMediaKind
import com.inspirations.app.data.Priority
import com.inspirations.app.data.ThemeMode
import com.inspirations.app.data.TodoItem
import com.inspirations.app.data.TrashEntry
import com.inspirations.app.data.TrashKind
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppBackupArchiveTest {

    private lateinit var app: Application
    private lateinit var repo: AppRepository
    private lateinit var store: DiaryImageStore
    private val tempFiles = mutableListOf<File>()
    private val createdImages = mutableListOf<String>()

    private val pngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4
    )
    private val gifBytes = "GIF89a".toByteArray() + byteArrayOf(1, 0, 1, 0, 0, 0, 0)
    private val mp4Bytes = byteArrayOf(
        0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70,
        0x6D, 0x70, 0x34, 0x32, 0x00, 0x00, 0x00, 0x00, 0x01, 0x02
    )

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        repo = AppRepository(app)
        store = DiaryImageStore(app)
        repo.save(AppData())
    }

    @After
    fun tearDown() {
        createdImages.forEach { store.delete(it) }
        tempFiles.forEach { runCatching { it.delete() } }
    }

    private fun tempFile(label: String): File {
        val file = File(app.cacheDir, "${label}_${System.nanoTime()}.zip")
        tempFiles += file
        return file
    }

    @Test
    fun exportAndImportZipPreservesAllDataAndOriginalMediaBytes() {
        val png = store.importFromStream("photo.png", pngBytes.inputStream())
        val gif = store.importFromStream("anim.gif", gifBytes.inputStream())
        val mp4 = store.importFromStream("clip.mp4", mp4Bytes.inputStream())
        assertNotNull(png)
        assertNotNull(gif)
        assertNotNull(mp4)
        createdImages += listOf(png!!, gif!!, mp4!!)

        val original = AppData(
            themeMode = ThemeMode.DARK,
            autoDiaryOnLaunch = true,
            diaries = listOf(
                DiaryEntry(
                    id = "d1",
                    date = "2026-12-15",
                    title = "带媒体的日记",
                    content = "今天拍了照片和视频",
                    tags = listOf("旅行", "摄影"),
                    images = listOf(png, gif, mp4),
                    comments = listOf(DiaryComment(id = "c1", text = "好看", createdAt = 123L))
                )
            ),
            todos = listOf(TodoItem(id = "t1", title = "整理照片", priority = Priority.HIGH)),
            counters = listOf(
                CounterItem(
                    id = "n1",
                    name = "喝水",
                    unit = "杯",
                    step = 1,
                    checkIns = listOf(CounterCheckIn(id = "ci1", date = "2026-12-15", amount = 2))
                )
            )
        )
        val zipFile = tempFile("roundtrip")
        AppBackupArchive(repo, store).export(app.contentResolver, Uri.fromFile(zipFile), original)

        ZipFile(zipFile).use { zip ->
            assertNotNull(zip.getEntry(AppBackupArchive.DATA_ENTRY))
            assertArrayEquals(pngBytes, zip.getInputStream(zip.getEntry("image/$png")).readBytes())
            assertArrayEquals(gifBytes, zip.getInputStream(zip.getEntry("image/$gif")).readBytes())
            assertArrayEquals(mp4Bytes, zip.getInputStream(zip.getEntry("image/$mp4")).readBytes())
        }

        val imported = AppBackupArchive(repo, store).import(app.contentResolver, Uri.fromFile(zipFile))
        assertNotNull(imported)
        imported!!
        imported.diaries.flatMap { it.images }.forEach { createdImages += it }
        assertEquals(1, imported.diaries.size)
        val diary = imported.diaries.first()
        assertEquals(original.diaries.first().copy(images = emptyList()), diary.copy(images = emptyList()))
        assertEquals(3, diary.images.size)
        val byKind = diary.images.associateBy { store.kindOf(it) }
        assertEquals(3, byKind.size)
        assertArrayEquals(pngBytes, store.fileFor(byKind.getValue(DiaryMediaKind.IMAGE)).readBytes())
        assertArrayEquals(gifBytes, store.fileFor(byKind.getValue(DiaryMediaKind.GIF)).readBytes())
        assertArrayEquals(mp4Bytes, store.fileFor(byKind.getValue(DiaryMediaKind.VIDEO)).readBytes())
        assertEquals(original.todos, imported.todos)
        assertEquals(original.counters, imported.counters)
        assertEquals(ThemeMode.DARK, imported.themeMode)
        assertTrue(imported.autoDiaryOnLaunch)
    }

    @Test
    fun viewModelBackupRoundTripRestoresOwnZipWithImagesAndVideo() = runBlocking {
        val png = store.importFromStream("photo.png", pngBytes.inputStream())
        val mp4 = store.importFromStream("clip.mp4", mp4Bytes.inputStream())
        assertNotNull(png)
        assertNotNull(mp4)
        createdImages += listOf(png!!, mp4!!)
        repo.save(
            AppData(
                diaries = listOf(
                    DiaryEntry(
                        id = "d1",
                        date = "2026-12-15",
                        title = "备份日记",
                        content = "图片与视频都要能恢复",
                        images = listOf(png, mp4)
                    )
                )
            )
        )
        val vm = AppViewModel(app)
        val zipFile = tempFile("vm_backup")
        vm.exportBackup(Uri.fromFile(zipFile)).getOrThrow()

        vm.clearAll()
        assertTrue(vm.data.diaries.isEmpty())
        val imported = vm.readBackup(Uri.fromFile(zipFile)).getOrThrow()
        imported.diaries.flatMap { it.images }.forEach { createdImages += it }
        assertEquals(1, imported.diaries.size)
        val images = imported.diaries.first().images
        assertEquals(2, images.size)
        val byKind = images.associateBy { store.kindOf(it) }
        assertEquals(2, byKind.size)
        assertArrayEquals(pngBytes, store.fileFor(byKind.getValue(DiaryMediaKind.IMAGE)).readBytes())
        assertArrayEquals(mp4Bytes, store.fileFor(byKind.getValue(DiaryMediaKind.VIDEO)).readBytes())

        vm.setThemeMode(ThemeMode.LIGHT)
        vm.applyImportedData(imported)
        assertEquals(ThemeMode.LIGHT, vm.data.themeMode)
        assertEquals(1, vm.data.diaries.size)
        images.forEach { assertTrue(store.exists(it)) }
        assertFalse(store.exists(png))
        assertFalse(store.exists(mp4))
    }

    @Test
    fun rejectsLegacyJsonAndForeignZipWithoutAppData() {
        val jsonFile = tempFile("legacy_json").also { it.writeText("{\"format\":\"inspirations-backup\"}") }
        val jsonError = assertThrows(Exception::class.java) {
            AppBackupArchive(repo, store).import(app.contentResolver, Uri.fromFile(jsonFile))
        }
        assertTrue(jsonError.message.orEmpty().contains("ZIP 备份"))

        val zipFile = tempFile("foreign_zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { out ->
            out.putNextEntry(ZipEntry("image/any.png"))
            out.write(pngBytes)
            out.closeEntry()
        }
        val zipError = assertThrows(Exception::class.java) {
            AppBackupArchive(repo, store).import(app.contentResolver, Uri.fromFile(zipFile))
        }
        assertTrue(zipError.message.orEmpty().contains("ZIP 备份"))
    }

    @Test
    fun backupKeepsMediaOfDiariesStoredInTrash() {
        val png = store.importFromStream("trash.png", pngBytes.inputStream())
        assertNotNull(png)
        createdImages += png!!
        val original = AppData(
            trash = listOf(
                TrashEntry(
                    id = "trash-1",
                    kind = TrashKind.DIARY,
                    deletedAt = 123L,
                    diary = DiaryEntry(
                        id = "d-trash",
                        date = "2026-12-15",
                        title = "回收站里的日记",
                        content = "带图",
                        images = listOf(png)
                    )
                )
            )
        )
        val zipFile = tempFile("trash_roundtrip")
        AppBackupArchive(repo, store).export(app.contentResolver, Uri.fromFile(zipFile), original)
        ZipFile(zipFile).use { zip ->
            assertNotNull(zip.getEntry("image/$png"))
        }
        val imported = AppBackupArchive(repo, store).import(app.contentResolver, Uri.fromFile(zipFile))
        imported.trash.mapNotNull { it.diary }.flatMap { it.images }.forEach { createdImages += it }
        assertEquals(1, imported.trash.size)
        val trashDiary = imported.trash.single().diary!!
        assertEquals("回收站里的日记", trashDiary.title)
        assertEquals(1, trashDiary.images.size)
        assertArrayEquals(pngBytes, store.fileFor(trashDiary.images.single()).readBytes())
    }

}
