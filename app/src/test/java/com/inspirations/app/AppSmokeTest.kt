package com.inspirations.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DiaryImageStore
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.Priority
import com.inspirations.app.data.TodoItem
import com.inspirations.app.util.Dates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetAppState() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.setAutoDiaryOnLaunch(false)
        vm.clearAll()
        rule.waitForIdle()
    }

    private fun clickNav(tab: String) {
        rule.onNodeWithTag("nav-item-$tab").performClick()
        rule.waitForIdle()
    }

    private fun createDiaryViaComposer(text: String) {
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        val title = text.substringBefore("\n").trim()
        val body = if (text.contains("\n")) text.substringAfter("\n").trim() else ""
        if (title.isNotEmpty()) {
            rule.onNodeWithTag("composer-diary-title").performTextInput(title)
        }
        if (body.isNotEmpty()) {
            rule.onNodeWithTag("composer-input").performTextInput(body)
        } else if (title.isNotEmpty()) {
            rule.onNodeWithTag("composer-input").performTextInput(title)
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
    }

    private fun openDiaryDetailAndEdit(title: String) {
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText(title))
        rule.onNodeWithText(title).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
    }

    private fun closeTopOverlay() {
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
    }

    private fun setDiaryTags(title: String, tags: String) {
        openDiaryDetailAndEdit(title)
        rule.onAllNodes(hasSetTextAction())[2].performTextInput(tags)
        rule.waitForIdle()
        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        closeTopOverlay()
    }

    private fun openSearchFromHeader() {
        rule.onNodeWithTag("header-search").performClick()
        rule.waitForIdle()
    }

    @Test
    fun launchAndNavigateMainTabs() {
        rule.waitForIdle()
        val todayPrefix = "${Dates.monthDay(Dates.today())} ${Dates.weekdayShort(Dates.today())} ·"
        rule.onNodeWithText("本周").assertDoesNotExist()
        rule.onNodeWithText("最近记录").assertDoesNotExist()
        rule.onNodeWithText("还没有日记").assertDoesNotExist()
        rule.onNodeWithText("共 0 篇").assertExists()
        rule.onNodeWithText(todayPrefix, substring = true).assertDoesNotExist()
        rule.onNodeWithTag("header-search").assertExists()
        rule.onNodeWithContentDescription("搜索").assertExists()

        clickNav("MEDIA")
        rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
        rule.onNodeWithContentDescription("新建").assertExists()

        clickNav("TODO")
        rule.onNodeWithText("今日完成 0 项").assertExists()
        rule.onNodeWithText(todayPrefix, substring = true).assertDoesNotExist()
        rule.onNodeWithText("待完成 0").assertExists()

        clickNav("COUNTER")
        rule.onNodeWithText("今日计数 0 次").assertExists()
        rule.onNodeWithText(todayPrefix, substring = true).assertDoesNotExist()
        rule.onNodeWithText("全部计数").assertDoesNotExist()

        clickNav("STATS")
        rule.onNodeWithText(Dates.fullDate(Dates.today())).assertDoesNotExist()
        rule.onNodeWithText("THIS YEAR", substring = true).assertExists()
        rule.onNodeWithText("书影音游").assertExists()
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("随机漫步"))
        rule.onNodeWithText("随机漫步").assertExists()
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("记录热力图"))
        rule.onNodeWithText("记录热力图").assertExists()
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("那年今天"))
        rule.onNodeWithText("那年今天").assertExists()
        rule.onNodeWithText("月度总结").assertDoesNotExist()
        rule.onNodeWithText("年度总结").assertDoesNotExist()
        rule.onNodeWithText("心情分布").assertDoesNotExist()
    }

    @Test
    fun openSearchAndSettings() {
        rule.waitForIdle()
        createDiaryViaComposer("海边的日出与冰咖啡\n清晨的海面很安静")
        openSearchFromHeader()
        rule.onNodeWithText("搜索范围").assertExists()
        assertTrue(
            "搜索页应使用「书影音游」标签",
            rule.onAllNodesWithText("书影音游").fetchSemanticsNodes().isNotEmpty()
        )

        rule.onNode(hasSetTextAction()).performTextInput("海")
        rule.waitForIdle()
        rule.onAllNodesWithText("海边的日出与冰咖啡", substring = true)[0].assertExists()

        rule.onNodeWithContentDescription("返回").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("本周").assertDoesNotExist()

        clickNav("STATS")
        rule.onNodeWithContentDescription("设置").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("外观").assertExists()
        rule.onNodeWithText("数据管理").assertExists()
        rule.onNodeWithText("深色").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("当前正在使用深色外观", substring = true).assertExists()
        rule.onNodeWithText("浅色").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("当前正在使用浅色外观", substring = true).assertExists()

        rule.onNodeWithTag("settings-list", useUnmergedTree = true)
            .performScrollToNode(hasText("外观：浅色 / 深色随心切换，图标与启动页跟随系统"))
        rule.onNodeWithTag("about-logo", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("版本 1.0.0").assertExists()
        rule.onNodeWithText("Android 16", substring = true).assertDoesNotExist()
        rule.onNodeWithText("书影音游：同步豆瓣标记，集中整理你的标记").assertExists()
        rule.onNodeWithText("统计：总计 / 年度 / 月度总览，活跃与连续天数、分布柱状图、53 周热力图、那年今天与随机漫步").assertExists()
        rule.onNodeWithText("收藏", substring = true).assertDoesNotExist()
    }

    @Test
    fun diaryWithoutTitleKeepsFullContentAndNoPlaceholderTitle() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("只有正文没有标题")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("只有正文没有标题"))
        rule.onNodeWithText("只有正文没有标题").assertExists()
        rule.onNodeWithText("无题").assertDoesNotExist()
        rule.onNodeWithText("只有正文没有标题").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-title", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("diary-detail-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        val fields = rule.onAllNodes(hasSetTextAction())
        assertEquals("", fields[0].fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        closeTopOverlay()
    }

    @Test
    fun headerHasSearchAndNoThemeToggle() {
        rule.waitForIdle()
        rule.onNodeWithTag("header-search").assertExists()
        rule.onNodeWithContentDescription("搜索").assertExists()
        rule.onNodeWithContentDescription("切换到深色模式").assertDoesNotExist()
        rule.onNodeWithContentDescription("切换到浅色模式").assertDoesNotExist()
        rule.onNodeWithTag("header-actions").assertDoesNotExist()
        rule.onNodeWithTag("header-title").assertExists()
    }

    @Test
    fun horizontalSwipeDoesNotSwitchPages() {
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performTouchInput {
            swipeLeft(startX = right - 100f, endX = left + 100f, durationMillis = 700)
        }
        rule.waitForIdle()
        rule.onNodeWithText("共 0 篇").assertExists()
        rule.onNodeWithText("登录后查看豆瓣标记").assertDoesNotExist()
        val diaryIndicator = rule.onNodeWithTag("nav-indicator").fetchSemanticsNode().boundsInRoot
        val diaryItem = rule.onNodeWithTag("nav-item-DIARY").fetchSemanticsNode().boundsInRoot
        assertTrue("左滑后不应切页，指示片仍应在日记", abs(diaryIndicator.center.x - diaryItem.center.x) < 3f)

        rule.onNodeWithTag("diary-list").performTouchInput {
            swipeRight(startX = left + 100f, endX = right - 100f, durationMillis = 700)
        }
        rule.waitForIdle()
        rule.onNodeWithText("共 0 篇").assertExists()
        rule.onNodeWithText("登录后查看豆瓣标记").assertDoesNotExist()
        val rightIndicator = rule.onNodeWithTag("nav-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue("右滑后不应切页，指示片仍应在日记", abs(rightIndicator.center.x - diaryItem.center.x) < 3f)
    }

    @Test
    fun navIndicatorStaysOnCurrentTabWhileDragging() {
        rule.waitForIdle()
        val diaryItem = rule.onNodeWithTag("nav-item-DIARY").fetchSemanticsNode().boundsInRoot

        rule.onNodeWithTag("diary-list").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.18f, 0f), delayMillis = 60)
        }
        rule.waitForIdle()
        val midIndicator = rule.onNodeWithTag("nav-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "拖动时指示片不应跟随位移：diary=${diaryItem.center.x} mid=${midIndicator.center.x}",
            abs(midIndicator.center.x - diaryItem.center.x) < 3f
        )

        rule.onNodeWithTag("diary-list").performTouchInput { up() }
        rule.waitForIdle()
        rule.onNodeWithText("共 0 篇").assertExists()
    }

    @Test
    fun longPressDiaryShowsEditAndDelete() {
        rule.waitForIdle()
        createDiaryViaComposer("长按日记\n正文内容")
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val diaryId = vm.data.diaries.single().id
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("长按日记"))
        rule.waitForIdle()

        rule.onNodeWithTag("diary-card-$diaryId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-sheet").assertExists()
        rule.onNodeWithTag("item-action-edit").assertExists()
        rule.onNodeWithTag("item-action-delete").assertExists()
        rule.onNodeWithTag("item-action-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        closeTopOverlay()
        rule.waitForIdle()
        rule.onNodeWithText("长按日记").assertExists()

        rule.onNodeWithTag("diary-card-$diaryId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-delete").performClick()
        rule.waitForIdle()
        assertEquals(0, vm.data.diaries.size)
        rule.onNodeWithText("共 0 篇").assertExists()
    }

    @Test
    fun swipeLeftOnDiaryCardDoesNotOpenEditor() {
        rule.waitForIdle()
        createDiaryViaComposer("左滑不编辑日记\n正文内容")
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val diaryId = vm.data.diaries.single().id
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("左滑不编辑日记"))
        rule.waitForIdle()
        rule.onNodeWithTag("diary-card-$diaryId").performTouchInput {
            swipeLeft(startX = right - 24f, endX = left + 24f, durationMillis = 300)
        }
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertDoesNotExist()
        rule.onNodeWithTag("diary-card-$diaryId", useUnmergedTree = true).assertExists()
    }

    @Test
    fun overviewModeSwitchIndicatorTracksSelectedMode() {
        rule.waitForIdle()
        clickNav("STATS")
        val yearBounds = rule.onNodeWithTag("overview-mode-year").fetchSemanticsNode().boundsInRoot
        val initialIndicator = rule.onNodeWithTag("overview-mode-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(initialIndicator.center.x - yearBounds.center.x) < 3f)

        rule.onNodeWithTag("overview-mode-month").performClick()
        rule.waitForIdle()
        val monthBounds = rule.onNodeWithTag("overview-mode-month").fetchSemanticsNode().boundsInRoot
        val monthIndicator = rule.onNodeWithTag("overview-mode-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(monthIndicator.center.x - monthBounds.center.x) < 3f)

        rule.onNodeWithTag("overview-mode-all").performClick()
        rule.waitForIdle()
        val allBounds = rule.onNodeWithTag("overview-mode-all").fetchSemanticsNode().boundsInRoot
        val allIndicator = rule.onNodeWithTag("overview-mode-indicator").fetchSemanticsNode().boundsInRoot
        assertTrue(abs(allIndicator.center.x - allBounds.center.x) < 3f)
    }

    @Test
    fun longPressTodoShowsEditAndDelete() {
        rule.waitForIdle()
        clickNav("TODO")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("长按待办")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val todoId = vm.data.todos.single().id
        rule.onNodeWithTag("todo-list").performScrollToNode(hasText("长按待办"))
        rule.waitForIdle()

        rule.onNodeWithTag("todo-card-$todoId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-sheet").assertExists()
        rule.onNodeWithTag("item-action-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑待办").assertExists()
        closeTopOverlay()
        rule.waitForIdle()
        rule.onNodeWithText("长按待办").assertExists()

        rule.onNodeWithTag("todo-card-$todoId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-delete").performClick()
        rule.waitForIdle()
        assertEquals(0, vm.data.todos.size)
        rule.onNodeWithText("长按待办").assertDoesNotExist()
        rule.onNodeWithText("待完成 0").assertExists()
    }

    @Test
    fun longPressCounterShowsEditAndDelete() {
        rule.waitForIdle()
        clickNav("COUNTER")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("长按计数")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val counterId = vm.data.counters.single().id
        rule.waitForIdle()

        rule.onNodeWithTag("counter-card-$counterId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-sheet").assertExists()
        rule.onNodeWithTag("item-action-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑计数").assertExists()
        closeTopOverlay()
        rule.waitForIdle()
        rule.onNodeWithText("长按计数").assertExists()

        rule.onNodeWithTag("counter-card-$counterId").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithTag("item-action-delete").performClick()
        rule.waitForIdle()
        assertEquals(0, vm.data.counters.size)
        rule.onNodeWithText("长按计数").assertDoesNotExist()
    }

    @Test
    fun newButtonOpensComposerAndCreatesForCurrentTab() {
        rule.waitForIdle()

        // 日记页：新建 -> 底部大圆角面板 -> 发送后生成日记
        createDiaryViaComposer("冒烟测试日记\n今天的正文")
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("冒烟测试日记"))
        rule.onNodeWithText("冒烟测试日记").assertExists()

        // 待办页：新建 -> 输入面板 -> 发送后生成待办
        clickNav("TODO")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("要做什么？").assertExists()
        rule.onNodeWithTag("composer-input").performTextInput("冒烟测试待办")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("todo-list").performScrollToNode(hasText("冒烟测试待办"))
        rule.onNodeWithText("冒烟测试待办").assertExists()

        // 计数页：新建 -> 输入面板 -> 发送后生成计数
        clickNav("COUNTER")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("计数名称").assertExists()
        rule.onNodeWithTag("composer-input").performTextInput("冒烟测试计数")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("counter-list").performScrollToNode(hasText("冒烟测试计数"))
        rule.onNodeWithText("冒烟测试计数").assertExists()

        // 书影音游页：同一位置为新建，弹出添加书影音游面板
        clickNav("MEDIA")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("添加到书影音游").assertExists()
        rule.onNodeWithText("去登录豆瓣").assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("添加到书影音游").assertDoesNotExist()

        // 统计页：同一位置变为设置
        clickNav("STATS")
        rule.onNodeWithContentDescription("新建").assertDoesNotExist()
        rule.onNodeWithContentDescription("设置").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("外观").assertExists()
    }

    @Test
    fun mediaComposerLoginPromptLeadsToDoubanLogin() {
        rule.waitForIdle()
        clickNav("MEDIA")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("添加到书影音游").assertExists()
        rule.onNodeWithText("去登录豆瓣").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("在下方登录豆瓣账号").assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
    }

    @Test
    fun diaryEditorCreatesAndDeletesEntry() {
        rule.waitForIdle()
        createDiaryViaComposer("罗博测试日记\n这是一条用于验证保存与删除流程的正文。")

        openDiaryDetailAndEdit("罗博测试日记")
        rule.onNodeWithText("删除这篇日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("删除这篇日记？").assertExists()
        rule.onNodeWithText("删除").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("罗博测试日记").assertDoesNotExist()
        rule.onNodeWithText("本周").assertDoesNotExist()
    }

    @Test
    fun diaryShowsMinutePrecisionTimeAndNoMood() {
        rule.waitForIdle()
        createDiaryViaComposer("时间测试日记\n正文")
        val timeNodes = rule.onAllNodesWithTag("diary-time", useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("应显示日记时间", timeNodes.isNotEmpty())
        timeNodes.forEach { node ->
            val text = node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
            assertTrue("时间应精确到分钟：$text", Regex(".*\\d{2}:\\d{2}.*").matches(text))
        }
        rule.onNodeWithText("本周心情").assertDoesNotExist()
        openDiaryDetailAndEdit("时间测试日记")
        rule.onNodeWithText("此刻的心情").assertDoesNotExist()
        closeTopOverlay()
        rule.onNodeWithText("日记详情").assertExists()
        closeTopOverlay()
    }

    @Test
    fun todoQuickAddIsRemovedAndCounterIncrementWorks() {
        rule.waitForIdle()
        clickNav("TODO")
        rule.onNodeWithText("待完成 0").assertExists()
        rule.onNodeWithText("添加待办").assertDoesNotExist()
        rule.onNodeWithContentDescription("添加待办").assertDoesNotExist()
        assertTrue(
            "待办页不应再有快捷添加输入框",
            rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty()
        )

        clickNav("COUNTER")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("喝水")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("counter-list").performScrollToNode(hasText("喝水"))
        rule.onNodeWithText("每次 +1 次 · 今日还没有记录").assertExists()
        rule.onNodeWithText("加 1 次").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("每次 +1 次 · 今日 +1 次").assertExists()
    }

    @Test
    fun pullDownDoesNotOpenSearchAndHeaderSearchDoes() {
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performTouchInput {
            swipeDown(startY = top + 80f, endY = bottom - 80f, durationMillis = 350)
        }
        rule.waitForIdle()
        rule.onNodeWithText("搜索范围").assertDoesNotExist()
        openSearchFromHeader()
        rule.onNodeWithText("搜索范围").assertExists()
    }

    @Test
    fun pullSearchIndicatorIsRemoved() {
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performTouchInput {
            down(Offset(centerX, top + 80f))
            moveBy(Offset(0f, 90f), delayMillis = 60)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("pull-search-indicator").assertDoesNotExist()
        rule.onNodeWithTag("diary-list").performTouchInput {
            moveBy(Offset(0f, 220f), delayMillis = 60)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list", useUnmergedTree = true).performTouchInput { up() }
        rule.waitForIdle()
        rule.onNodeWithText("搜索范围").assertDoesNotExist()
        rule.onNodeWithTag("pull-search-indicator").assertDoesNotExist()
    }

    @Test
    fun searchFilterAndResultOpenEditor() {
        rule.waitForIdle()
        createDiaryViaComposer("海边的日出与冰咖啡\n清晨的海面很安静")
        openSearchFromHeader()
        rule.onNode(hasSetTextAction()).performTextInput("海")
        rule.waitForIdle()
        rule.onNodeWithText("日记 1").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("在日记中找到 1 条与「海」相关的内容").assertExists()
        rule.onAllNodesWithText("海边的日出与冰咖啡", substring = true)[0].performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        closeTopOverlay()
        rule.onNodeWithText("日记详情").assertExists()
        closeTopOverlay()
        rule.onNodeWithText("在日记中找到 1 条与「海」相关的内容").assertExists()
    }

    @Test
    fun doubanLoginDialogOpensAndSwitchesToCookieMode() {
        rule.waitForIdle()
        clickNav("MEDIA")
        rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
        rule.onNodeWithText("登录豆瓣").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("在下方登录豆瓣账号").assertExists()
        rule.onNodeWithText("使用 Cookie 登录").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("验证并登录").assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
    }

    @Test
    fun mediaTabIsDoubanOnly() {
        rule.waitForIdle()
        clickNav("MEDIA")
        rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
        rule.onNodeWithText("我的标记").assertDoesNotExist()
        rule.onNodeWithText("正在进行").assertDoesNotExist()
        rule.onNodeWithText("我与地坛", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("新建").assertExists()
        rule.onNodeWithContentDescription("刷新豆瓣标记").assertDoesNotExist()
    }

    @Test
    fun floatingNavIndicatorAndHeaderAlignOnEveryTab() {
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val nav = rule.onNodeWithTag("floating-nav").fetchSemanticsNode().boundsInRoot
        assertTrue("悬浮导航应位于屏幕内", nav.left >= root.left && nav.right <= root.right + 1f)
        assertTrue("悬浮导航应贴近底部", nav.bottom <= root.bottom + 1f && nav.top > root.bottom * 0.75f)

        val action = rule.onNodeWithTag("nav-action").fetchSemanticsNode().boundsInRoot
        assertTrue("右侧按钮应位于屏幕内", action.right <= root.right + 1f)

        listOf("DIARY", "MEDIA", "TODO", "COUNTER", "STATS").forEach { tab ->
            clickNav(tab)
            rule.mainClock.advanceTimeBy(800)
            rule.waitForIdle()
            if (tab == "MEDIA") {
                rule.onNodeWithText("登录后查看豆瓣标记").assertExists()
                rule.onNodeWithContentDescription("新建").assertExists()
            }
            val item = rule.onNodeWithTag("nav-item-$tab").fetchSemanticsNode().boundsInRoot
            val indicator = rule.onNodeWithTag("nav-indicator").fetchSemanticsNode().boundsInRoot
            assertTrue("$tab 标签宽度应足够", item.width >= 45f)
            assertTrue(
                "$tab 选中指示片中心应与图标中心对齐：indicator=${indicator.center} item=${item.center}",
                abs(indicator.center.x - item.center.x) < 3f
            )
            assertTrue("$tab 指示片宽度应与标签项一致", abs(indicator.width - item.width) < 3f)
            assertTrue("$tab 指示片应位于左侧胶囊内", indicator.right <= action.left + 1f)

            val title = rule.onNodeWithTag("header-title").fetchSemanticsNode().boundsInRoot
            assertTrue("$tab 标题应位于屏幕内", title.right <= root.right + 1f)
            assertTrue("$tab 标题应紧贴左侧留白", title.left >= root.left)
        }
    }

    @Test
    fun diaryTagFilterShowsMatchingEntries() {
        rule.waitForIdle()
        createDiaryViaComposer("旅行日记\n第一次记录旅行")
        setDiaryTags("旅行日记", "旅行，日常")
        createDiaryViaComposer("读书笔记\n下午读完一章")
        setDiaryTags("读书笔记", "阅读")

        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#旅行 1"))
        rule.onNodeWithContentDescription("添加日记").assertDoesNotExist()
        rule.onNodeWithText("#旅行 1").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("读书笔记").assertDoesNotExist()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("旅行日记"))
        rule.onNodeWithText("旅行日记").assertExists()

        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("全部 2"))
        rule.onNodeWithText("全部 2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("读书笔记"))
        rule.onNodeWithText("读书笔记").assertExists()
    }

    @Test
    fun composerEntryOpensEditableDiaryEditor() {
        rule.waitForIdle()
        createDiaryViaComposer("新建条目\n原始正文")
        openDiaryDetailAndEdit("新建条目")
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextClearance()
        fields[0].performTextInput("修改后的标题")
        rule.waitForIdle()
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("\n补充一行")
        rule.onAllNodes(hasSetTextAction())[2].performScrollTo().performTextInput("灵感")
        rule.waitForIdle()
        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-title", useUnmergedTree = true).assertTextEquals("修改后的标题")
        closeTopOverlay()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("修改后的标题"))
        rule.onNodeWithText("修改后的标题").assertExists()
        rule.onNodeWithText("新建条目").assertDoesNotExist()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#灵感 1"))
        rule.onNodeWithText("#灵感 1").assertExists()
    }

    @Test
    fun diaryEditorShowsImageAddInBodyWithoutPasteOrDatePicker() {
        rule.waitForIdle()
        createDiaryViaComposer("图片测试\n正文")
        openDiaryDetailAndEdit("图片测试")
        rule.onNodeWithTag("diary-paste-image").assertDoesNotExist()
        rule.onNodeWithText("粘贴图片").assertDoesNotExist()
        rule.onNodeWithTag("diary-add-image").performScrollTo().assertExists()
        rule.onNodeWithText("添加图片、视频或 GIF").assertExists()
        rule.onNodeWithText("日期").assertDoesNotExist()
        rule.onNodeWithContentDescription("前一天").assertDoesNotExist()
        rule.onNodeWithContentDescription("后一天").assertDoesNotExist()
    }

    @Test
    fun diaryCommentsCanBeAddedPersistedAndDeleted() {
        rule.waitForIdle()
        createDiaryViaComposer("评论测试\n正文")
        openDiaryDetailAndEdit("评论测试")
        rule.onNodeWithTag("diary-comment-input").assertDoesNotExist()
        rule.onNodeWithTag("diary-comment-toggle").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-comment-input").performScrollTo().performTextInput("第一条评论")
        rule.onNodeWithTag("diary-add-comment").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第一条评论").assertExists()
        rule.onNodeWithText("1 条").assertExists()
        rule.onNodeWithTag("diary-comment-input").assertDoesNotExist()

        rule.onNodeWithTag("diary-comment-toggle").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-comment-input").performScrollTo().performTextInput("第二条评论")
        rule.onNodeWithTag("diary-add-comment").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第二条评论").assertExists()
        rule.onAllNodesWithContentDescription("删除评论")[0].performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第一条评论").assertDoesNotExist()
        rule.onNodeWithText("第二条评论").assertExists()

        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithText("第二条评论").assertExists()
        closeTopOverlay()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("评论测试"))
        rule.onNodeWithText("第二条评论").assertExists()
        rule.onNodeWithText("评论 1").assertExists()
        rule.onNodeWithText("评论测试").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithText("第二条评论").assertExists()
        rule.onNodeWithText("第一条评论").assertDoesNotExist()
    }

    @Test
    fun diaryCardCommentsCollapseAndExpand() {
        rule.waitForIdle()
        createDiaryViaComposer("折叠评论日记\n正文")
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("折叠评论日记"))
        rule.onNodeWithTag("diary-comment-button").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-comment-input").performTextInput("第一条卡片评论")
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-add-comment").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-comment-input").performTextInput("第二条卡片评论")
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-add-comment").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第一条卡片评论").assertExists()
        rule.onNodeWithText("第二条卡片评论").assertDoesNotExist()
        rule.onNodeWithText("展开 2 条").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第二条卡片评论").assertExists()
        rule.onNodeWithText("收起").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("第二条卡片评论").assertDoesNotExist()
    }

    @Test
    fun diaryCardShowsCommentButtonAndSheetAddsComment() {
        rule.waitForIdle()
        createDiaryViaComposer("卡片评论日记\n正文")
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("卡片评论日记"))
        rule.onNodeWithTag("diary-comment-button").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("还没有评论，写下第一条吧").assertExists()
        rule.onNodeWithTag("diary-sheet-comment-input").performTextInput("从卡片添加的评论")
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-add-comment").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("从卡片添加的评论")[0].assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("从卡片添加的评论").assertExists()
        rule.onNodeWithText("评论 1").assertExists()

        rule.onNodeWithTag("diary-comment-button").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("删除评论")[0].performClick()
        rule.waitForIdle()
        rule.onNodeWithText("还没有评论，写下第一条吧").assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("从卡片添加的评论").assertDoesNotExist()
        rule.onNodeWithText("添加评论").assertExists()
    }

    @Test
    fun searchDefaultsToCurrentTabScope() {
        rule.waitForIdle()
        createDiaryViaComposer("共享关键词日记\n正文内容")
        clickNav("TODO")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("共享关键词待办")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()

        openSearchFromHeader()
        rule.onNodeWithText("搜索范围").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("共享关键词")
        rule.waitForIdle()
        rule.onNodeWithText("在待办中找到 1 条与「共享关键词」相关的内容").assertExists()
        rule.onNodeWithText("共享关键词日记").assertDoesNotExist()
        rule.onNodeWithContentDescription("返回").performClick()
        rule.waitForIdle()

        clickNav("STATS")
        openSearchFromHeader()
        rule.onNodeWithText("搜索范围").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput("共享关键词")
        rule.waitForIdle()
        rule.onNodeWithText("找到 2 条与「共享关键词」相关的内容").assertExists()
        rule.onNodeWithText("共享关键词日记").assertExists()
        rule.onNodeWithText("共享关键词待办").assertExists()
    }

    @Test
    fun historyTagsAreSelectableInComposerAndEditor() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-diary-add-image").performScrollTo().assertExists()
        rule.onNodeWithTag("composer-diary-title").performTextInput("历史标签甲")
        rule.onNodeWithTag("composer-input").performTextInput("正文甲")
        rule.onNodeWithTag("composer-diary-tags").performTextInput("旅行 阅读")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-diary-title").performTextInput("历史标签乙")
        rule.onNodeWithTag("composer-input").performTextInput("正文乙")
        rule.onNodeWithTag("composer-history-tag-旅行").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#旅行 2"))
        rule.onNodeWithText("#旅行 2").assertExists()

        openDiaryDetailAndEdit("历史标签乙")
        rule.onNodeWithTag("diary-history-tag-阅读").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        closeTopOverlay()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#阅读 2"))
        rule.onNodeWithText("#阅读 2").assertExists()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#旅行 2"))
        rule.onNodeWithText("#旅行 2").assertExists()
    }

    @Test
    fun heatmapDetailExpandsToShowConcreteData() {
        rule.waitForIdle()
        createDiaryViaComposer("热力图明细日记\n今天写下的内容")
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("记录热力图"))
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail-list").assertDoesNotExist()
        rule.onNodeWithTag("heatmap-detail").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail-list").assertExists()
        rule.onAllNodesWithText("热力图明细日记", substring = true).fetchSemanticsNodes().let {
            assertTrue("热力图明细应展示日记标题", it.isNotEmpty())
        }
        rule.onNodeWithTag("heatmap-detail").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail-list").assertDoesNotExist()
    }

    @Test
    fun heatmapMonthLabelsAreComplete() {
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToIndex(2)
        rule.waitForIdle()
        val labels = rule.onAllNodesWithTag("heatmap-month-label", useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue("应显示月份标签", labels.isNotEmpty())
        val texts = labels.map { node ->
            node.config[SemanticsProperties.Text].joinToString("") { it.text }
        }
        assertTrue("应包含 11月：$texts", texts.any { it == "11月" })
        assertTrue("应包含 12月：$texts", texts.any { it == "12月" })
        val visibleLabels = labels.filter { it.boundsInRoot.width > 0f }
        assertTrue("应有可见的月份标签", visibleLabels.isNotEmpty())
        visibleLabels.forEach { node ->
            val text = node.config[SemanticsProperties.Text].joinToString("") { it.text }
            assertTrue(
                "月份标签 $text 宽度应完整容纳文字：${node.boundsInRoot.width}",
                node.boundsInRoot.width >= 36.5f
            )
        }
        val tailLabels = labels.filter { node ->
            val text = node.config[SemanticsProperties.Text].joinToString("") { it.text }
            node.boundsInRoot.width > 0f && (text == "11月" || text == "12月")
        }
        assertTrue("滚动到末尾时 11月 / 12月 应可见", tailLabels.size >= 2)
        tailLabels.forEach { node ->
            val text = node.config[SemanticsProperties.Text].joinToString("") { it.text }
            assertTrue("$text 在滚动到末尾时应完整可见，宽度=${node.boundsInRoot.width}", node.boundsInRoot.width > 44f)
        }
    }

    @Test
    fun todoAndCounterPagesHaveNoEmptyStateBlocks() {
        rule.waitForIdle()
        clickNav("TODO")
        rule.onNodeWithText("待完成 0").assertExists()
        rule.onNodeWithText("没有待办").assertDoesNotExist()
        rule.onNodeWithText("已完成").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("已完成 0").assertExists()
        rule.onNodeWithText("没有已完成的待办").assertDoesNotExist()
        rule.onNodeWithText("创建计数").assertDoesNotExist()

        clickNav("COUNTER")
        rule.onNodeWithText("今日计数 0 次", substring = true).assertExists()
        rule.onNodeWithText("全部计数").assertDoesNotExist()
        rule.onNodeWithText("个计数", substring = true).assertDoesNotExist()
        rule.onNodeWithText("还没有计数器").assertDoesNotExist()
        rule.onNodeWithText("创建计数").assertDoesNotExist()
    }

    @Test
    fun composerCreatesDiaryTodoAndCounterWithDetailedFields() {
        rule.waitForIdle()

        // 日记：点击底部新建按钮打开新建面板，填写标题 + 正文 + 标签
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        assertTrue(
            "底部输入面板可显示写日记",
            rule.onAllNodesWithText("写日记").fetchSemanticsNodes().isNotEmpty()
        )
        rule.onNodeWithTag("composer-diary-title").performTextInput("标题字段日记")
        rule.onNodeWithTag("composer-input").performTextInput("正文来自输入面板")
        rule.onNodeWithTag("composer-diary-tags").performTextInput("旅行 灵感")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("标题字段日记"))
        rule.onNodeWithText("标题字段日记").assertExists()
        rule.onNodeWithText("正文来自输入面板").assertExists()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#旅行 1"))
        rule.onNodeWithText("#旅行 1").assertExists()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("#灵感 1"))
        rule.onNodeWithText("#灵感 1").assertExists()

        // 待办：标题 + 备注 + 优先级 + 截止日期
        clickNav("TODO")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("新建待办").assertExists()
        rule.onNodeWithTag("composer-input").performTextInput("高优先级待办")
        rule.onNodeWithTag("composer-todo-note").performTextInput("记得带资料")
        rule.onNodeWithTag("composer-priority-HIGH").performClick()
        rule.onNodeWithTag("composer-due-today").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("todo-list").performScrollToNode(hasText("高优先级待办"))
        rule.onNodeWithText("高优先级待办").assertExists()
        rule.onNodeWithText("记得带资料").assertExists()
        rule.onNodeWithText("高优先级").assertExists()
        rule.onNodeWithText("今天").assertExists()

        // 计数：名称 + 单位 + 每次增加 + 总目标 + 图标
        clickNav("COUNTER")
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("新建计数").assertExists()
        rule.onNodeWithTag("composer-input").performTextInput("每日喝水")
        rule.onNodeWithTag("composer-counter-unit").performTextClearance()
        rule.onNodeWithTag("composer-counter-unit").performTextInput("杯")
        rule.onNodeWithTag("composer-counter-step").performTextClearance()
        rule.onNodeWithTag("composer-counter-step").performTextInput("2")
        rule.onNodeWithTag("composer-counter-goal").performTextInput("10")
        rule.onNodeWithTag("composer-counter-icon-water").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("counter-list").performScrollToNode(hasText("每日喝水"))
        rule.onNodeWithText("每日喝水").assertExists()
        rule.onNodeWithText("每次 +2 杯 · 今日还没有记录").assertExists()
        rule.onNodeWithText("目标 10 杯").assertExists()
        rule.onNodeWithText("加 2 杯").assertExists()
    }

    @Test
    fun diaryCardOpensDetailWithFullContentCommentsTagsAndEditButton() {
        rule.waitForIdle()
        createDiaryViaComposer("详情测试日记\n详情正文完整展示")
        setDiaryTags("详情测试日记", "旅行")
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("详情测试日记"))
        rule.onNodeWithText("详情测试日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-title", useUnmergedTree = true).assertTextEquals("详情测试日记")
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertTextEquals("详情正文完整展示")
        rule.onNodeWithText("#旅行").assertExists()
        rule.onNodeWithText("还没有评论").assertExists()
        rule.onNodeWithTag("diary-detail-edit").assertExists().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        rule.onNodeWithText("保存").assertExists()
    }

    @Test
    fun heatmapDetailUntitledDiaryShowsContentInsteadOfWuTi() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-input").performTextInput("只有正文的热力图记录")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("记录热力图"))
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("无题").assertDoesNotExist()
        rule.onAllNodesWithText("只有正文的热力图记录", substring = true).fetchSemanticsNodes().let {
            assertTrue("热力图明细应展示日记内容", it.isNotEmpty())
        }
    }

    @Test
    fun randomWalkCardOpensDiaryDetail() {
        rule.waitForIdle()
        createDiaryViaComposer("漫步测试日记\n漫步正文内容")
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("随机漫步"))
        rule.waitForIdle()
        rule.onNodeWithTag("random-walk-card").performScrollTo().assertExists().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertTextEquals("漫步正文内容")
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("随机漫步").assertExists()
    }

    @Test
    fun statsShowsTotalsCardWithWordsMediaAndComments() {
        rule.waitForIdle()
        createDiaryViaComposer("统计总计日记\n正文内容")
        clickNav("STATS")
        rule.onNodeWithTag("stats-overview").assertExists()
        rule.onNodeWithTag("stats-totals").assertDoesNotExist()
        rule.onNodeWithText("今年累计").assertDoesNotExist()
        rule.onNodeWithText("，你在 ", substring = true).assertExists()
        rule.onNodeWithText("月度分布").assertExists()
        rule.onNodeWithText("书影音游构成").assertExists()
        rule.onNodeWithText("总字数").assertExists()
        rule.onNodeWithText("总媒体").assertExists()
        rule.onNodeWithText("总评论").assertExists()
    }

    @Test
    fun overviewCanSwitchBetweenYearAndMonth() {
        val today = Dates.today()
        val currentMonth = YearMonth.from(today)
        val prevMonth = currentMonth.minusMonths(1)
        rule.waitForIdle()
        createDiaryViaComposer("月度总览日记\n咖啡 咖啡 月报")
        clickNav("STATS")
        rule.onNodeWithTag("overview-mode-year").assertExists()
        rule.onNodeWithTag("overview-mode-month").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("THIS MONTH ·", substring = true).assertExists()
        rule.onNodeWithText("${Dates.monthTitle(currentMonth)}，你在 1 天留下了").assertExists()
        rule.onNodeWithText("每日分布").assertExists()
        rule.onNodeWithText("月度关键词").assertDoesNotExist()
        rule.onNodeWithText("月度之最").assertDoesNotExist()
        rule.onNodeWithText("书影音游构成").assertExists()
        rule.onNodeWithText("总字数").assertExists()
        rule.onNodeWithText("总媒体").assertExists()
        rule.onNodeWithText("总评论").assertExists()
        rule.onNodeWithText("活跃", substring = true).assertExists()
        rule.onNodeWithTag("overview-prev").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("MONTH ·", substring = true).assertExists()
        rule.onNodeWithText("${Dates.monthTitle(prevMonth)}，你在 0 天留下了").assertExists()
        rule.onNodeWithTag("overview-next").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("${Dates.monthTitle(currentMonth)}，你在 1 天留下了").assertExists()
        rule.onNodeWithText("当前连续 1 天").assertExists()
        rule.onNodeWithTag("overview-mode-year").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("THIS YEAR · ${today.year}").assertExists()
        rule.onNodeWithText("${today.year}，你在 1 天留下了").assertExists()
    }

    @Test
    fun settingsCanToggleAutoDiaryWithoutAutoCreatingDiary() {
        rule.waitForIdle()
        createDiaryViaComposer("手写今日日记\n手动内容")
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val manualId = vm.data.diaries.single().id
        clickNav("STATS")
        rule.onNodeWithContentDescription("设置").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("启动时自动写日记").assertExists()
        rule.onNodeWithText("已关闭：启动应用时不自动新建日记").assertExists()
        rule.onNodeWithText("启动时自动写日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("已开启启动时自动写日记", substring = true).assertExists()
        rule.onNodeWithText("已开启：每次启动应用会自动打开新建日记面板").assertExists()

        // 开启后不会自动写入任何日记，也不存在「自动日记」标签
        assertTrue(vm.data.autoDiaryOnLaunch)
        assertEquals(1, vm.data.diaries.size)
        assertEquals(manualId, vm.data.diaries.single().id)
        assertTrue(vm.data.diaries.none { "自动日记" in it.tags })
        assertFalse(vm.consumeAutoDiaryLaunchPrompt())

        rule.onNodeWithContentDescription("返回").performClick()
        rule.waitForIdle()
        clickNav("DIARY")
        assertTrue(
            "开启设置本身不应立即弹出新建日记面板",
            rule.onAllNodesWithText("写日记").fetchSemanticsNodes().isEmpty()
        )
        rule.onNodeWithText("手写今日日记").assertExists()

        // 回到设置关闭开关
        clickNav("STATS")
        rule.onNodeWithContentDescription("设置").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("启动时自动写日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("已关闭：启动应用时不自动新建日记").assertExists()
        assertFalse(vm.data.autoDiaryOnLaunch)
        assertEquals(1, vm.data.diaries.size)
        assertEquals(manualId, vm.data.diaries.single().id)
    }

    @Test
    fun settingsRecycleBinSupportsRestoreDeleteForeverAndEmpty() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "trash-d",
                date = Dates.todayIso(),
                title = "",
                content = "只有正文的回收站日记"
            )
        )
        vm.upsertTodo(TodoItem(id = "trash-t", title = "回收站待办"))
        vm.upsertCounter(CounterItem(id = "trash-c", name = "回收站计数"))
        vm.deleteDiary("trash-d")
        vm.deleteTodo("trash-t")
        vm.deleteCounter("trash-c")
        rule.waitForIdle()
        assertEquals(3, vm.data.trash.size)

        clickNav("STATS")
        rule.onNodeWithContentDescription("设置").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("settings-trash-entry"))
        rule.onNodeWithText("共 3 项已删除记录，保留 30 天后自动彻底删除").assertExists()
        rule.onNodeWithTag("settings-trash-entry").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("trash-list", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("共 3 项已删除记录").assertExists()
        rule.onNodeWithText("只有正文的回收站日记").assertExists()
        rule.onNodeWithText("无标题日记").assertDoesNotExist()
        rule.onNodeWithText("回收站待办").assertExists()
        rule.onNodeWithText("回收站计数").assertExists()

        val entries = vm.data.trash.associateBy { it.kind }
        val diaryTrashId = entries.getValue(com.inspirations.app.data.TrashKind.DIARY).id
        val todoTrashId = entries.getValue(com.inspirations.app.data.TrashKind.TODO).id
        val counterTrashId = entries.getValue(com.inspirations.app.data.TrashKind.COUNTER).id

        rule.onNodeWithTag("trash-list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("trash-restore-$diaryTrashId"))
        rule.onNodeWithTag("trash-restore-$diaryTrashId").performClick()
        rule.waitForIdle()
        assertEquals(listOf("trash-d"), vm.data.diaries.map { it.id })
        assertEquals(2, vm.data.trash.size)

        rule.onNodeWithTag("trash-list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("trash-delete-$todoTrashId"))
        rule.onNodeWithTag("trash-delete-$todoTrashId").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("彻底删除这项待办？").assertExists()
        rule.onNodeWithText("确认彻底删除").performClick()
        rule.waitForIdle()
        assertTrue(vm.data.todos.isEmpty())
        assertEquals(1, vm.data.trash.size)
        assertEquals(counterTrashId, vm.data.trash.single().id)

        rule.onNodeWithTag("trash-list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("trash-empty-action"))
        rule.onNodeWithTag("trash-empty-action").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("清空回收站？").assertExists()
        rule.onNodeWithText("确认清空").performClick()
        rule.waitForIdle()
        assertTrue(vm.data.trash.isEmpty())
        rule.onNodeWithText("回收站为空").assertExists()

        rule.onNodeWithContentDescription("返回").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("外观").assertExists()
        rule.onNodeWithTag("settings-list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("settings-trash-entry"))
        rule.onNodeWithText("暂无已删除记录，删除的内容会保留 30 天").assertExists()
    }

    @Test
    fun overviewCanBrowsePreviousYears() {
        val today = Dates.today()
        val lastYear = today.year - 1
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "past-year-diary",
                date = "$lastYear-05-01",
                title = "去年的日记",
                content = "去年的内容"
            )
        )
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithText("THIS YEAR · ${today.year}").assertExists()
        rule.onNodeWithText("${today.year}，你在 0 天留下了").assertExists()
        rule.onNodeWithContentDescription("上一年").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("YEAR · $lastYear").assertExists()
        rule.onNodeWithText("$lastYear，你在 1 天留下了").assertExists()
        assertTrue(rule.onAllNodesWithText("日记").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithContentDescription("下一年").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("THIS YEAR · ${today.year}").assertExists()
        rule.onNodeWithText("${today.year}，你在 0 天留下了").assertExists()
    }

    @Test
    fun monthOverviewShowsChineseMonthWithoutKeywordsOrHighlights() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-diary-title").performTextInput("记录")
        rule.onNodeWithTag("composer-input").performTextInput("咖啡 咖啡 咖啡")
        rule.onNodeWithContentDescription("发送").performClick()
        rule.waitForIdle()
        createDiaryViaComposer("标签日记\n普通正文")
        setDiaryTags("标签日记", "专属标签词")
        clickNav("STATS")
        rule.onNodeWithText("年度关键词").assertDoesNotExist()
        rule.onNodeWithText("年度之最").assertDoesNotExist()
        rule.onNodeWithText("月度总结").assertDoesNotExist()
        rule.onNodeWithTag("overview-mode-month").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("December", substring = true).assertDoesNotExist()
        rule.onNodeWithText("月度关键词").assertDoesNotExist()
        rule.onNodeWithText("月度之最").assertDoesNotExist()
        rule.onNodeWithText("年度关键词").assertDoesNotExist()
        rule.onNodeWithText("年度之最").assertDoesNotExist()
        assertTrue(
            "月度总览不应再展示关键词",
            rule.onAllNodesWithText("咖啡 3").fetchSemanticsNodes().isEmpty()
        )
        rule.onNodeWithText("专属标签词").assertDoesNotExist()
    }

    @Test
    fun statsMetricsHandleLargeWordCountsWithoutOverlap() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.applyImportedData(
            AppData(
                diaries = listOf(
                    DiaryEntry(
                        id = "stats-big-words",
                        date = Dates.todayIso(),
                        title = "",
                        content = "字".repeat(125986)
                    )
                )
            )
        )
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("总字数"))
        rule.waitForIdle()
        rule.onNodeWithText(Dates.fullDate(Dates.today())).assertDoesNotExist()
        val wordsNode = rule.onNodeWithTag("metric-总字数").fetchSemanticsNode()
        val mediaNode = rule.onNodeWithTag("metric-总媒体").fetchSemanticsNode()
        assertEquals("125986", wordsNode.config[SemanticsProperties.Text].joinToString("") { it.text })
        val words = wordsNode.boundsInRoot
        val media = mediaNode.boundsInRoot
        val density = rule.activity.resources.displayMetrics.density
        assertTrue(
            "总字数不应与总媒体重叠：words=$words media=$media",
            words.right <= media.left + 0.5f
        )
        assertTrue(
            "总字数应保持单行：height=${words.height / density}dp",
            words.height / density <= 28f
        )
    }

    @Test
    fun statsMediaTypeCountsStayOnSingleLine() {
        rule.waitForIdle()
        val todayIso = Dates.todayIso()
        val media = (0 until 120).map { index ->
            MediaEntry(
                id = "seed-book-$index",
                type = MediaType.BOOK,
                title = "书籍 $index",
                status = MediaStatus.DONE,
                date = todayIso,
                doubanId = "book-$index"
            )
        } + (0 until 3).map { index ->
            MediaEntry(
                id = "seed-movie-$index",
                type = MediaType.MOVIE,
                title = "电影 $index",
                status = MediaStatus.DONE,
                date = todayIso,
                doubanId = "movie-$index"
            )
        } + MediaEntry(
            id = "seed-wish",
            type = MediaType.BOOK,
            title = "想看但未看",
            status = MediaStatus.WISH,
            date = todayIso,
            doubanId = "wish"
        )
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.applyImportedData(AppData(media = media))
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("书影音游构成"))
        rule.waitForIdle()
        rule.onNodeWithTag("media-type-count-BOOK").assertTextEquals("120")
        rule.onNodeWithTag("media-type-count-MOVIE").assertTextEquals("3")
        val density = rule.activity.resources.displayMetrics.density
        val bookBounds = rule.onNodeWithTag("media-type-count-BOOK").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "三位数媒体计数不应换行：height=${bookBounds.height / density}dp",
            bookBounds.height / density <= 20f
        )
        assertTrue(
            "媒体计数列宽应足够容纳三位数：width=${bookBounds.width / density}dp",
            bookBounds.width / density >= 27f
        )
    }

    @Test
    fun diaryEditorMediaCanBeReorderedByLongPressDrag() {
        rule.waitForIdle()
        val store = DiaryImageStore(rule.activity)
        val png = android.util.Base64.decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC",
            android.util.Base64.DEFAULT
        )
        val first = store.importFromStream("first.png", png.inputStream())!!
        val second = store.importFromStream("second.png", png.inputStream())!!
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "reorder-diary",
                date = Dates.todayIso(),
                title = "拖动排序日记",
                content = "正文",
                images = listOf(first, second)
            )
        )
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("拖动排序日记"))
        rule.onNodeWithText("拖动排序日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-detail-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        rule.onNodeWithTag("diary-editor-images", useUnmergedTree = true).performScrollTo()
        rule.waitForIdle()
        val firstBefore = rule.onNodeWithTag("diary-editor-images-item-$first", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val secondBefore = rule.onNodeWithTag("diary-editor-images-item-$second", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("初始顺序应为第一张在左", firstBefore.left < secondBefore.left)

        rule.onNodeWithTag("diary-editor-images-item-$first", useUnmergedTree = true).performTouchInput {
            down(center)
            advanceEventTime(700L)
            moveBy(Offset(330f, 0f), delayMillis = 120L)
            up()
        }
        rule.waitForIdle()
        val firstAfter = rule.onNodeWithTag("diary-editor-images-item-$first", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val secondAfter = rule.onNodeWithTag("diary-editor-images-item-$second", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "长按拖动后第一张应移到第二张右侧：first=$firstAfter second=$secondAfter",
            firstAfter.left > secondAfter.left
        )

        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        val saved = vm.data.diaries.first { it.id == "reorder-diary" }
        assertEquals("保存后媒体顺序应更新", listOf(second, first), saved.images)
    }

    @Test
    fun diaryCommentButtonAlignsWithTagRow() {
        rule.waitForIdle()
        createDiaryViaComposer("对齐评论按钮\n正文")
        setDiaryTags("对齐评论按钮", "旅行")
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("对齐评论按钮"))
        rule.waitForIdle()
        val tagBounds = rule.onNodeWithText("#旅行").fetchSemanticsNode().boundsInRoot
        val buttonBounds = rule.onNodeWithTag("diary-comment-button").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "评论按钮应与标签同行对齐：tag=${tagBounds.center} button=${buttonBounds.center}",
            abs(tagBounds.center.y - buttonBounds.center.y) < 4f
        )
        assertTrue("评论按钮应位于标签右侧", buttonBounds.left > tagBounds.right)
    }

    @Test
    fun diaryTagsSortByRecentUsageOrder() {
        rule.waitForIdle()
        createDiaryViaComposer("较早标签\n正文")
        setDiaryTags("较早标签", "较早")
        createDiaryViaComposer("较新标签\n正文")
        setDiaryTags("较新标签", "较新")
        rule.waitForIdle()
        val newerLeft = rule.onNodeWithText("#较新 1").fetchSemanticsNode().boundsInRoot.left
        val olderLeft = rule.onNodeWithText("#较早 1").fetchSemanticsNode().boundsInRoot.left
        assertTrue("最近使用的标签应排在前面：newer=$newerLeft older=$olderLeft", newerLeft < olderLeft)

        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-history-tag-较新").performScrollTo()
        rule.waitForIdle()
        val historyNewerLeft = rule.onNodeWithTag("composer-history-tag-较新").fetchSemanticsNode().boundsInRoot.left
        val historyOlderLeft = rule.onNodeWithTag("composer-history-tag-较早").fetchSemanticsNode().boundsInRoot.left
        assertTrue(
            "历史标签也应按最近使用顺序排列：newer=$historyNewerLeft older=$historyOlderLeft",
            historyNewerLeft < historyOlderLeft
        )
    }

    @Test
    fun diaryImagesOpenInViewerFromDetailAndEditor() {
        rule.waitForIdle()
        val store = DiaryImageStore(rule.activity)
        val png = android.util.Base64.decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC",
            android.util.Base64.DEFAULT
        )
        val imageName = store.importFromStream("photo.png", png.inputStream())
        assertTrue("测试图片应导入成功", imageName != null)
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "image-viewer-diary",
                date = Dates.todayIso(),
                title = "图片查看日记",
                content = "正文",
                images = listOf(imageName!!)
            )
        )
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("图片查看日记"))
        rule.onNodeWithText("图片查看日记").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()

        rule.onNodeWithTag("diary-media-viewable").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-media-viewer").assertExists()
        rule.onNodeWithTag("diary-media-viewer-image", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("diary-media-viewer-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-media-viewer").assertDoesNotExist()

        rule.onNodeWithTag("diary-detail-edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑日记").assertExists()
        rule.onNodeWithTag("diary-editor-image-$imageName").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-media-viewer").assertExists()
        rule.onNodeWithTag("diary-media-viewer-close").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("diary-media-viewer").assertDoesNotExist()
    }

    @Test
    fun randomWalkUntitledDiaryHidesDefaultTitle() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "untitled-walk",
                date = Dates.todayIso(),
                title = "",
                content = "只有正文的漫步记录"
            )
        )
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("随机漫步"))
        rule.waitForIdle()
        rule.onNodeWithTag("random-walk-card").performScrollTo().assertExists()
        rule.onNodeWithTag("random-walk-title", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("random-walk-body", useUnmergedTree = true).assertTextEquals("只有正文的漫步记录")
    }

    @Test
    fun randomWalkQuickCommentButtonAddsComment() {
        rule.waitForIdle()
        createDiaryViaComposer("漫步评论日记\n漫步评论正文")
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("随机漫步"))
        rule.waitForIdle()
        rule.onNodeWithTag("random-walk-card").performScrollTo().assertExists()
        rule.onNodeWithTag("random-walk-comment-button").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertDoesNotExist()
        rule.onNodeWithText("还没有评论，写下第一条吧").assertExists()
        rule.onNodeWithTag("diary-sheet-comment-input").performTextInput("漫步快速评论")
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-add-comment").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("漫步快速评论")[0].assertExists()
        rule.onNodeWithContentDescription("关闭").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("评论 1").assertExists()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        assertTrue(vm.data.diaries.single().comments.any { it.text == "漫步快速评论" })
    }

    @Test
    fun diaryEditorAutoSavesOnExitWithoutSaving() {
        rule.waitForIdle()
        createDiaryViaComposer("自动保存日记\n原始正文")
        openDiaryDetailAndEdit("自动保存日记")
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[1].performTextClearance()
        fields[1].performTextInput("退出前修改的正文")
        rule.waitForIdle()
        closeTopOverlay()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertTextEquals("退出前修改的正文")
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        assertTrue(vm.data.diaries.single().content == "退出前修改的正文")
    }

    @Test
    fun composerDiaryAutoSavesWhenDismissedWithoutSend() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("新建").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("composer-diary-title").performTextInput("未发送日记")
        rule.onNodeWithTag("composer-input").performTextInput("退出时默认保存")
        rule.waitForIdle()
        rule.onNodeWithText("写日记").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 1200f, durationMillis = 400)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("diary-list").performScrollToNode(hasText("未发送日记"))
        rule.onNodeWithText("未发送日记").assertExists()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        assertTrue(vm.data.diaries.any { it.title == "未发送日记" && it.content == "退出时默认保存" })
    }

    @Test
    fun touchTapStillClicksWithHapticFeedbackLayer() {
        rule.waitForIdle()
        rule.onNodeWithTag("nav-item-TODO").performTouchInput { click() }
        rule.waitForIdle()
        rule.onNodeWithText("待完成 0").assertExists()
        rule.onNodeWithTag("nav-item-DIARY").performTouchInput { click() }
        rule.waitForIdle()
        rule.onNodeWithText("共 0 篇").assertExists()
    }
    @Test
    fun overviewSupportsTotalStatsAndCurrentStreak() {
        val today = Dates.today()
        val currentMonth = YearMonth.from(today)
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        val dates = listOf(today, today.minusDays(1), today.minusDays(2), LocalDate.of(today.year - 1, 5, 1))
        dates.forEachIndexed { index, date ->
            vm.upsertDiary(
                DiaryEntry(
                    id = "total-diary-$index",
                    date = Dates.iso(date),
                    title = "总统计日记$index",
                    content = "内容"
                )
            )
        }
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("overview-mode-all").assertExists().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("ALL TIME").assertExists()
        rule.onNodeWithText("全部时光，你在 4 天留下了").assertExists()
        rule.onNodeWithText("年度分布").assertExists()
        rule.onNodeWithText("活跃 4 天").assertExists()
        rule.onNodeWithText("最长连续 3 天").assertExists()
        rule.onNodeWithText("当前连续 3 天").assertExists()
        rule.onNodeWithTag("overview-prev").assertDoesNotExist()
        rule.onNodeWithTag("overview-next").assertDoesNotExist()

        rule.onNodeWithTag("overview-mode-month").performClick()
        rule.waitForIdle()
        val inMonth = dates.count { YearMonth.from(it) == currentMonth }
        rule.onNodeWithText("${Dates.monthTitle(currentMonth)}，你在 $inMonth 天留下了").assertExists()
        rule.onNodeWithText("当前连续 3 天").assertExists()
        rule.onNodeWithText("最长连续 3 天").assertExists()
    }
    @Test
    fun heatmapDetailItemOpensDiaryDetail() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "heat-jump",
                date = Dates.todayIso(),
                title = "热力图跳转日记",
                content = "热力图跳转正文"
            )
        )
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("记录热力图"))
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithTag("heatmap-detail-item-diary-heat-jump").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertTextEquals("热力图跳转正文")
        closeTopOverlay()
        rule.waitForIdle()
        rule.onNodeWithText("记录热力图").assertExists()
    }

    @Test
    fun onThisDayHidesUntitledDiaryTitleAndOpensDetail() {
        rule.waitForIdle()
        val today = Dates.today()
        val earlier = if (today.monthValue == 2 && today.dayOfMonth == 29) {
            LocalDate.of(today.year - 4, 2, 29)
        } else {
            today.minusYears(1)
        }
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertDiary(
            DiaryEntry(
                id = "on-untitled",
                date = Dates.iso(earlier),
                title = "",
                content = "那年今天的无标题正文"
            )
        )
        vm.upsertDiary(
            DiaryEntry(
                id = "on-titled",
                date = Dates.iso(earlier),
                title = "那年今天有标题",
                content = "正文"
            )
        )
        rule.waitForIdle()
        clickNav("STATS")
        rule.onNodeWithTag("stats-list").performScrollToNode(hasText("那年今天"))
        rule.waitForIdle()
        rule.onNodeWithTag("on-this-day-title-diary-on-untitled", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("on-this-day-title-diary-on-titled", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("on-this-day-body-diary-on-untitled", useUnmergedTree = true)
            .assertTextEquals("那年今天的无标题正文")
        rule.onNodeWithTag("on-this-day-item-diary-on-untitled").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("日记详情").assertExists()
        rule.onNodeWithTag("diary-detail-content", useUnmergedTree = true).assertTextEquals("那年今天的无标题正文")
    }

    @Test
    fun todoEditorAutoSavesOnExitWithoutSaving() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertTodo(
            TodoItem(
                id = "autosave-todo",
                title = "原始待办",
                note = "原始备注",
                priority = Priority.MEDIUM,
                createdAt = 1L
            )
        )
        rule.waitForIdle()
        clickNav("TODO")
        rule.onNodeWithTag("todo-list").performScrollToNode(hasText("原始待办"))
        rule.waitForIdle()
        rule.onNodeWithTag("todo-card-autosave-todo").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑待办").assertExists()
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextClearance()
        fields[0].performTextInput("退出自动保存待办")
        rule.waitForIdle()
        closeTopOverlay()
        rule.waitForIdle()
        assertEquals("退出自动保存待办", vm.data.todos.single().title)
        rule.onNodeWithTag("todo-list").performScrollToNode(hasText("退出自动保存待办"))
        rule.onNodeWithText("退出自动保存待办").assertExists()
    }

    @Test
    fun counterEditorAutoSavesOnExitWithoutSaving() {
        rule.waitForIdle()
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.upsertCounter(
            CounterItem(
                id = "autosave-counter",
                name = "原始计数",
                unit = "次",
                step = 1,
                createdAt = 1L
            )
        )
        rule.waitForIdle()
        clickNav("COUNTER")
        rule.onNodeWithTag("counter-list").performScrollToNode(hasText("原始计数"))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("编辑计数").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("编辑计数").assertExists()
        val fields = rule.onAllNodes(hasSetTextAction())
        fields[0].performTextClearance()
        fields[0].performTextInput("退出自动保存计数")
        rule.waitForIdle()
        closeTopOverlay()
        rule.waitForIdle()
        assertEquals("退出自动保存计数", vm.data.counters.single().name)
        rule.onNodeWithTag("counter-list").performScrollToNode(hasText("退出自动保存计数"))
        rule.onNodeWithText("退出自动保存计数").assertExists()
    }
}
