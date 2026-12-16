package com.inspirations.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppData
import com.inspirations.app.data.AppRepository
import com.inspirations.app.data.SampleData
import com.inspirations.app.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppRepositoryTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repo = AppRepository(context)
    private val dataFile = File(context.filesDir, "inspirations_data.json")

    @Test
    fun load_firstLaunchStartsEmptyWithoutSampleDataAndPersists() {
        dataFile.delete()
        val loaded = repo.load()
        assertTrue("首次启动不应生成示例日记", loaded.diaries.isEmpty())
        assertTrue(loaded.media.isEmpty())
        assertTrue("首次启动不应生成示例待办", loaded.todos.isEmpty())
        assertTrue("首次启动不应生成示例计数", loaded.counters.isEmpty())
        assertTrue("仓库应把首次加载的数据写入本地", dataFile.exists() && dataFile.length() > 0)
    }

    @Test
    fun saveAndLoad_roundTripKeepsAllFields() {
        val sample = SampleData.generate(LocalDate.of(2026, 12, 15), ThemeMode.DARK)
        repo.save(sample)
        val loaded = repo.load()
        assertEquals(sample, loaded)
        assertEquals(ThemeMode.DARK, loaded.themeMode)
    }

    @Test
    fun saveAndLoad_emptyDataIsNotReseeded() {
        val empty = AppData(themeMode = ThemeMode.LIGHT)
        repo.save(empty)
        val loaded = repo.load()
        assertTrue(loaded.diaries.isEmpty())
        assertTrue(loaded.media.isEmpty())
        assertTrue(loaded.todos.isEmpty())
        assertTrue(loaded.counters.isEmpty())
        assertEquals(ThemeMode.LIGHT, loaded.themeMode)
    }

    @Test
    fun decode_acceptsOwnBackupAndRejectsInvalidFiles() {
        val sample = SampleData.generate(LocalDate.of(2026, 12, 15))
        val text = repo.encode(sample)
        assertTrue(text.contains("\"format\": \"inspirations-backup\""))
        assertEquals(sample, repo.decode(text))

        assertThrows(IllegalArgumentException::class.java) { repo.decode("{}") }
        assertThrows(IllegalArgumentException::class.java) { repo.decode("{\"format\":\"other-app\"}") }
        assertThrows(Exception::class.java) { repo.decode("这不是 JSON") }
        assertFalse(repo.decode(text).diaries.isEmpty())
    }
}
