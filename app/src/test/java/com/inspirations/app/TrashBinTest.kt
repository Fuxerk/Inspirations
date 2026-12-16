package com.inspirations.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppData
import com.inspirations.app.data.AppRepository
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.TodoItem
import com.inspirations.app.data.TrashBin
import com.inspirations.app.data.TrashEntry
import com.inspirations.app.data.TrashKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class TrashBinTest {

    private lateinit var app: Application
    private lateinit var repo: AppRepository
    private lateinit var store: DiaryImageStore
    private val createdImages = mutableListOf<String>()

    private val pngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4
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
        repo.save(AppData())
    }

    @Test
    fun retentionHelpersRespectThirtyDayBoundary() {
        val day = 24L * 60L * 60L * 1000L
        val now = 1_800_000_000_000L
        val entry = TrashEntry(
            kind = TrashKind.TODO,
            deletedAt = now - 30 * day,
            todo = TodoItem(id = "t1", title = "边界")
        )
        assertTrue(TrashBin.isExpired(entry, now))
        assertFalse(TrashBin.isExpired(entry, now - 1))
        assertEquals(0, TrashBin.remainingDays(entry, now))
        assertEquals(1, TrashBin.remainingDays(entry, now - 1))
        assertEquals(30, TrashBin.remainingDays(entry.copy(deletedAt = now), now))
        assertEquals(30, TrashBin.remainingDays(entry.copy(deletedAt = now), now + 1))
        assertEquals(1, TrashBin.remainingDays(entry.copy(deletedAt = now), now + 29 * day))
    }

    @Test
    fun viewModelMovesDeletedRecordsToTrashAndRestoresThem() {
        val diary = DiaryEntry(id = "d1", date = "2026-12-15", title = "回收日记", content = "正文")
        val todo = TodoItem(id = "t1", title = "回收待办")
        val counter = CounterItem(id = "c1", name = "回收计数")
        repo.save(AppData(diaries = listOf(diary), todos = listOf(todo), counters = listOf(counter)))
        val vm = AppViewModel(app)
        vm.setAutoDiaryOnLaunch(false)

        vm.deleteDiary(diary.id)
        vm.deleteTodo(todo.id)
        vm.deleteCounter(counter.id)
        assertTrue(vm.data.diaries.isEmpty())
        assertTrue(vm.data.todos.isEmpty())
        assertTrue(vm.data.counters.isEmpty())
        assertEquals(3, vm.data.trash.size)
        assertEquals(setOf(TrashKind.DIARY, TrashKind.TODO, TrashKind.COUNTER), vm.data.trash.map { it.kind }.toSet())

        val trashEntries = vm.data.trash.associateBy { it.kind }
        assertTrue(vm.restoreTrash(trashEntries.getValue(TrashKind.DIARY).id))
        assertTrue(vm.restoreTrash(trashEntries.getValue(TrashKind.TODO).id))
        assertTrue(vm.restoreTrash(trashEntries.getValue(TrashKind.COUNTER).id))
        assertEquals(listOf(diary), vm.data.diaries)
        assertEquals(listOf(todo), vm.data.todos)
        assertEquals(listOf(counter), vm.data.counters)
        assertTrue(vm.data.trash.isEmpty())
    }

    @Test
    fun expiredTrashIsPurgedAndDiaryMediaReleasedOnlyWhenPermanentlyDeleted() {
        val now = System.currentTimeMillis()
        val image = store.importFromStream("trash.png", pngBytes.inputStream())
        assertTrue(image != null)
        createdImages += image!!
        val diary = DiaryEntry(
            id = "d-media",
            date = "2026-12-15",
            title = "带图日记",
            content = "",
            images = listOf(image)
        )
        val expired = TrashEntry(
            kind = TrashKind.TODO,
            deletedAt = now - TrashBin.RETENTION_MS - 1000L,
            todo = TodoItem(id = "old", title = "过期")
        )
        val fresh = TrashEntry(
            kind = TrashKind.TODO,
            deletedAt = now - 1000L,
            todo = TodoItem(id = "new", title = "未过期")
        )
        repo.save(AppData(diaries = listOf(diary), trash = listOf(expired, fresh)))
        val vm = AppViewModel(app)
        vm.setAutoDiaryOnLaunch(false)
        assertEquals(listOf("new"), vm.data.trash.mapNotNull { it.todo?.id })
        assertEquals(0, vm.purgeExpiredTrash())

        vm.deleteDiary(diary.id)
        assertTrue("回收站中的日记图片应先保留", store.exists(image))
        val trashDiaryId = vm.data.trash.first { it.kind == TrashKind.DIARY }.id
        vm.deleteTrashForever(trashDiaryId)
        assertFalse("彻底删除日记后应释放图片文件", store.exists(image))
    }

    @Test
    fun emptyTrashRemovesRemainingEntriesAndFiles() {
        val image = store.importFromStream("empty.png", pngBytes.inputStream())
        assertTrue(image != null)
        createdImages += image!!
        val diary = DiaryEntry(
            id = "d-empty",
            date = "2026-12-15",
            title = "清空日记",
            content = "",
            images = listOf(image)
        )
        repo.save(AppData(diaries = listOf(diary)))
        val vm = AppViewModel(app)
        vm.setAutoDiaryOnLaunch(false)
        vm.deleteDiary(diary.id)
        assertEquals(1, vm.data.trash.size)
        vm.emptyTrash()
        assertTrue(vm.data.trash.isEmpty())
        assertFalse(store.exists(image))
    }
}
