package com.inspirations.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppData
import com.inspirations.app.data.AppRepository
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AutoDiaryLaunchTest {

    private lateinit var app: Application
    private lateinit var repo: AppRepository
    private val todayIso = Dates.iso(Dates.today())

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        repo = AppRepository(app)
        repo.save(AppData())
    }

    private fun manualDiary(id: String = "manual-1") = DiaryEntry(
        id = id,
        date = todayIso,
        title = "手写日记",
        content = "手动写下的内容"
    )

    @Test
    fun launchRequestsNewDiaryPromptWithoutAutoCreatingDiary() {
        repo.save(AppData(autoDiaryOnLaunch = true, diaries = listOf(manualDiary())))
        val vm = AppViewModel(app)

        assertTrue(vm.data.autoDiaryOnLaunch)
        assertEquals(1, vm.data.diaries.size)
        assertEquals("manual-1", vm.data.diaries.single().id)
        assertTrue(vm.consumeAutoDiaryLaunchPrompt())
        assertFalse(vm.consumeAutoDiaryLaunchPrompt())
        assertEquals(1, vm.data.diaries.size)
    }

    @Test
    fun everyNewLaunchRequestsPromptAgain() {
        repo.save(AppData(autoDiaryOnLaunch = true))
        val first = AppViewModel(app)
        assertTrue(first.consumeAutoDiaryLaunchPrompt())
        assertTrue(first.data.diaries.isEmpty())
        repo.save(first.data)

        val second = AppViewModel(app)
        assertTrue(second.consumeAutoDiaryLaunchPrompt())
        assertFalse(second.consumeAutoDiaryLaunchPrompt())
        assertTrue(second.data.diaries.isEmpty())
    }

    @Test
    fun launchDoesNotRequestPromptWhenDisabled() {
        repo.save(AppData(autoDiaryOnLaunch = false, diaries = listOf(manualDiary())))
        val vm = AppViewModel(app)

        assertFalse(vm.consumeAutoDiaryLaunchPrompt())
        assertFalse(vm.data.autoDiaryOnLaunch)
        assertEquals(1, vm.data.diaries.size)
    }

    @Test
    fun enablingSettingDoesNotCreateDiaryAndNextLaunchPrompts() {
        repo.save(AppData(autoDiaryOnLaunch = false, diaries = listOf(manualDiary())))
        val vm = AppViewModel(app)
        assertFalse(vm.consumeAutoDiaryLaunchPrompt())

        vm.setAutoDiaryOnLaunch(true)
        assertTrue(vm.data.autoDiaryOnLaunch)
        assertEquals(1, vm.data.diaries.size)
        assertFalse(vm.consumeAutoDiaryLaunchPrompt())
        repo.save(vm.data)

        val relaunched = AppViewModel(app)
        assertTrue(relaunched.consumeAutoDiaryLaunchPrompt())
        assertEquals(1, relaunched.data.diaries.size)
        relaunched.setAutoDiaryOnLaunch(false)
        assertFalse(relaunched.data.autoDiaryOnLaunch)
        assertFalse(relaunched.consumeAutoDiaryLaunchPrompt())
    }

    @Test
    fun autoDiarySettingRoundTripsThroughRepository() {
        repo.save(AppData(autoDiaryOnLaunch = true))
        assertTrue(repo.load().autoDiaryOnLaunch)

        repo.save(AppData(autoDiaryOnLaunch = false))
        assertFalse(repo.load().autoDiaryOnLaunch)
    }
}
