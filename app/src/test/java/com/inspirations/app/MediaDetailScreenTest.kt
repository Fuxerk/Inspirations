package com.inspirations.app

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.inspirations.app.data.DoubanLinks
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.inspirations.app.data.AppData
import com.inspirations.app.data.DoubanSearchResult
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DoubanSession
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.ui.screens.MediaComposerSheet
import com.inspirations.app.ui.screens.MediaDetailScreen
import com.inspirations.app.ui.screens.MediaScreen
import com.inspirations.app.ui.theme.InspirationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaDetailScreenTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun detailShowsRecordInfoAndActions() {
        val entry = MediaEntry(
            id = "m1",
            type = MediaType.MOVIE,
            title = "详情测试电影",
            creator = "某导演",
            status = MediaStatus.DONE,
            rating = 4,
            review = "这是一段短评内容",
            tags = listOf("经典", "剧情"),
            date = "2026-12-10",
            doubanId = "1292001",
            doubanRating = 9.3,
            doubanRatingCount = 1918649,
            doubanSubtitle = "意大利 / 剧情 音乐 / 某导演"
        )
        var backClicks = 0
        var openClicks = 0
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaDetailScreen(
                    entry = entry,
                    onBack = { backClicks += 1 },
                    onOpenDouban = { openClicks += 1 }
                )
            }
        }
        rule.onNodeWithText("书影音游详情").assertExists()
        rule.onNodeWithText("详情测试电影").assertExists()
        rule.onNodeWithText("某导演").assertExists()
        rule.onAllNodesWithText("看过")[0].assertExists()
        rule.onNodeWithText("意大利 / 剧情 音乐 / 某导演").assertExists()
        rule.onNodeWithText("4.0").assertExists()
        rule.onNodeWithText("9.3").assertExists()
        rule.onNodeWithText("1918649 人评价").assertExists()
        rule.onNodeWithText("这是一段短评内容").assertExists()
        rule.onNodeWithText("#经典").assertExists()
        rule.onNodeWithTag("media-detail-open-douban").performScrollTo().performClick()
        assertEquals(1, openClicks)
        rule.onNodeWithContentDescription("返回").performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun detailHandlesMissingReviewRatingAndDoubanId() {
        val entry = MediaEntry(
            id = "m2",
            type = MediaType.BOOK,
            title = "极简记录",
            status = MediaStatus.WISH,
            date = "2026-11-01"
        )
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaDetailScreen(
                    entry = entry,
                    onBack = {},
                    onOpenDouban = {}
                )
            }
        }
        rule.onNodeWithText("极简记录").assertExists()
        rule.onAllNodesWithText("想读")[0].assertExists()
        assertEquals(2, rule.onAllNodesWithText("暂无评分").fetchSemanticsNodes().size)
        rule.onNodeWithText("写点短评…").assertExists()
        rule.onNodeWithText("在豆瓣打开").assertDoesNotExist()
        rule.onNodeWithTag("media-detail-save").assertDoesNotExist()
    }

    @Test
    fun detailCanChangeStatusRatingReviewAndSync() {
        val entry = MediaEntry(
            id = "m4",
            type = MediaType.MOVIE,
            title = "可编辑详情电影",
            status = MediaStatus.WISH,
            date = "2026-12-14",
            doubanId = "1292002"
        )
        var savedStatus: MediaStatus? = null
        var savedRating: Int? = null
        var savedReview: String? = null
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaDetailScreen(
                    entry = entry,
                    onBack = {},
                    onOpenDouban = {},
                    onSave = { status, rating, review ->
                        savedStatus = status
                        savedRating = rating
                        savedReview = review
                        Result.success(Unit)
                    }
                )
            }
        }
        rule.onNodeWithTag("media-detail-status-DONE").performScrollTo().performClick()
        rule.onNodeWithContentDescription("评分 4 星").performScrollTo().performClick()
        rule.onNodeWithTag("media-detail-review-input").performScrollTo().performTextInput("看完很感动")
        rule.waitForIdle()
        rule.onNodeWithText("4.0").assertExists()
        rule.onNodeWithTag("media-detail-save").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(MediaStatus.DONE, savedStatus)
        assertEquals(4, savedRating)
        assertEquals("看完很感动", savedReview)
        rule.onNodeWithText("已保存并同步到豆瓣").assertExists()
        rule.onAllNodesWithText("看过")[0].assertExists()
    }

    @Test
    fun detailWishClearsRatingBeforeSync() {
        val entry = MediaEntry(
            id = "m5",
            type = MediaType.BOOK,
            title = "想看清空评分",
            status = MediaStatus.DONE,
            rating = 5,
            review = "不错",
            date = "2026-12-14",
            doubanId = "1292003"
        )
        var savedStatus: MediaStatus? = null
        var savedRating: Int? = null
        var savedReview: String? = null
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaDetailScreen(
                    entry = entry,
                    onBack = {},
                    onOpenDouban = {},
                    onSave = { status, rating, review ->
                        savedStatus = status
                        savedRating = rating
                        savedReview = review
                        Result.success(Unit)
                    }
                )
            }
        }
        rule.onNodeWithTag("media-detail-status-WISH").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("media-detail-my-rating").performScrollTo()
        rule.onAllNodesWithText("暂无评分")[0].assertExists()
        rule.onNodeWithTag("media-detail-save").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(MediaStatus.WISH, savedStatus)
        assertEquals(0, savedRating)
        assertEquals("不错", savedReview)
    }

    @Test
    fun mediaComposerSearchResultOpensDetailAndSavesRatingReview() {
        val item = DoubanSearchResult(
            id = "1292009",
            type = MediaType.MOVIE,
            title = "搜索详情电影",
            subtitle = "中国 / 剧情",
            creator = "某导演",
            coverUrl = "",
            rating = 8.6,
            ratingCount = 12345,
            year = "2026"
        )
        var savedStatus: MediaStatus? = null
        var savedRating: Int? = null
        var savedReview: String? = null
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaComposerSheet(
                    sessionName = "测试账号",
                    onDismiss = {},
                    onRequestLogin = {},
                    onSearch = { _, _ -> Result.success(listOf(item)) },
                    onAdd = { _, status, rating, review, _ ->
                        savedStatus = status
                        savedRating = rating
                        savedReview = review
                        Result.success(Unit)
                    },
                    typeCounts = mapOf(MediaType.MOVIE to 1)
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("media-composer-input").performTextInput("搜索详情")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("搜索豆瓣条目").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("media-result-1292009").assertExists()
        rule.onNodeWithTag("media-result-1292009").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("影视详情").assertExists()
        rule.onNodeWithText("搜索详情电影").assertExists()
        rule.onNodeWithTag("media-composer-status-DONE").performClick()
        rule.onNodeWithContentDescription("评分 4 星").performClick()
        rule.onNodeWithTag("media-composer-review").performTextInput("搜索后写短评")
        rule.waitForIdle()
        rule.onNodeWithTag("media-composer-detail-save").performClick()
        rule.waitForIdle()
        assertEquals(MediaStatus.DONE, savedStatus)
        assertEquals(4, savedRating)
        assertEquals("搜索后写短评", savedReview)
        rule.onNodeWithText("已标记为「看过」并同步到豆瓣").assertExists()
    }

    @Test
    fun mediaScreenCardClickOpensDetailAndUsesRecordWording() {
        val entry = MediaEntry(
            id = "m3",
            type = MediaType.MUSIC,
            title = "卡片点击测试专辑",
            creator = "某音乐人",
            status = MediaStatus.DOING,
            date = "2026-12-12",
            doubanId = "999"
        )
        var openedId: String? = null
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaScreen(
                    data = AppData(media = listOf(entry)),
                    listState = rememberLazyListState(),
                    doubanSession = DoubanSession(uid = "123", name = "测试账号", cookies = "dbcl2=\"123:x\""),
                    loginTick = 0,
                    onNewMedia = {},
                    onOpenMedia = { openedId = it.id },
                    onDoubanLogin = { Result.failure(Exception("no")) },
                    onDoubanLogout = {},
                    onRefreshDouban = { Result.success(1) }
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("豆瓣 · 1 条标记").assertExists()
        rule.onNodeWithText("我的标记").assertExists()
        rule.onNodeWithText("暂无评分").assertExists()
        rule.onNodeWithText("未评分").assertDoesNotExist()
        rule.onNodeWithContentDescription("搜索").assertExists()
        rule.onNodeWithText("登录后查看豆瓣标记").assertDoesNotExist()
        rule.onNodeWithTag("media-card-m3").performClick()
        assertEquals("m3", openedId)
    }
    @Test
    fun mediaScreenShowsDynamicTermAndGenericOrTypedStatusLabels() {
        val entries = listOf(
            MediaEntry(id = "m1", type = MediaType.MOVIE, title = "电影一", status = MediaStatus.DONE, date = "2026-12-10"),
            MediaEntry(id = "m2", type = MediaType.MOVIE, title = "电影二", status = MediaStatus.WISH, date = "2026-12-11"),
            MediaEntry(id = "b1", type = MediaType.BOOK, title = "书籍一", status = MediaStatus.DONE, date = "2026-12-12"),
            MediaEntry(id = "g1", type = MediaType.GAME, title = "游戏一", status = MediaStatus.DOING, date = "2026-12-13")
        )
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaScreen(
                    data = AppData(media = entries),
                    listState = rememberLazyListState(),
                    doubanSession = DoubanSession(uid = "123", name = "测试账号", cookies = "dbcl2=\"123:x\""),
                    loginTick = 0,
                    onNewMedia = {},
                    onOpenMedia = {},
                    onDoubanLogin = { Result.failure(Exception("no")) },
                    onDoubanLogout = {},
                    onRefreshDouban = { Result.success(1) }
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("影书游音").assertExists()
        rule.onNodeWithText("想要 1").assertExists()
        rule.onNodeWithText("正在 1").assertExists()
        rule.onNodeWithText("已经 2").assertExists()
        rule.onNodeWithText("想看 1").assertDoesNotExist()

        rule.onNodeWithText("书籍 1").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("想读 0").assertExists()
        rule.onNodeWithText("在读 0").assertExists()
        rule.onNodeWithText("读过 1").assertExists()
        rule.onNodeWithText("想要 1").assertDoesNotExist()
    }

    @Test
    fun doubanLinks_appIntentTargetsDoubanPackageAndFallsBackToWebUri() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val appIntent = DoubanLinks.appIntent(MediaType.MOVIE, "1292001")
        assertEquals(Intent.ACTION_VIEW, appIntent.action)
        assertEquals("com.douban.frodo", appIntent.`package`)
        assertEquals("douban://douban.com/movie/1292001", appIntent.dataString)
        assertTrue(appIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        val webIntent = DoubanLinks.webIntent(MediaType.BOOK, "123")
        assertEquals("https://www.douban.com/book/123/", webIntent.dataString)
        assertEquals(null, webIntent.`package`)

        assertEquals(false, DoubanLinks.open(context, MediaType.MOVIE, " "))
    }
    @Test
    fun mediaComposerOrdersTypesByCountAndSelectsFirst() {
        var searchedType: MediaType? = null
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaComposerSheet(
                    sessionName = "测试账号",
                    onDismiss = {},
                    onRequestLogin = {},
                    onSearch = { type, _ ->
                        searchedType = type
                        Result.success(emptyList())
                    },
                    onAdd = { _, _, _, _, _ -> Result.success(Unit) },
                    typeCounts = mapOf(
                        MediaType.BOOK to 3,
                        MediaType.MOVIE to 5,
                        MediaType.MUSIC to 1,
                        MediaType.GAME to 2
                    )
                )
            }
        }
        rule.waitForIdle()
        val order = MediaType.entries
            .sortedBy { rule.onNodeWithTag("media-composer-type-${it.name}").fetchSemanticsNode().positionInRoot.x }
        assertEquals(listOf(MediaType.MOVIE, MediaType.BOOK, MediaType.GAME, MediaType.MUSIC), order)

        rule.onNodeWithTag("media-composer-input").performTextInput("默认类型")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("搜索豆瓣条目").performClick()
        rule.waitForIdle()
        assertEquals(MediaType.MOVIE, searchedType)
    }

    @Test
    fun commentSheetFocusesCommentInputWhenOpened() {
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                com.inspirations.app.ui.screens.DiaryCommentsSheet(
                    entry = DiaryEntry(
                        id = "d-focus",
                        date = "2026-12-15",
                        title = "评论聚焦日记",
                        content = "正文"
                    ),
                    onDismiss = {},
                    onAddComment = {},
                    onDeleteComment = {}
                )
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(400)
        rule.waitForIdle()
        rule.onNodeWithTag("diary-sheet-comment-input").assertIsFocused()
    }
    @Test
    fun mediaComposerFocusesSearchInputWhenOpened() {
        rule.setContent {
            InspirationTheme(darkTheme = false) {
                MediaComposerSheet(
                    sessionName = "测试账号",
                    onDismiss = {},
                    onRequestLogin = {},
                    onSearch = { _, _ -> Result.success(emptyList()) },
                    onAdd = { _, _, _, _, _ -> Result.success(Unit) }
                )
            }
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(400)
        rule.waitForIdle()
        rule.onNodeWithTag("media-composer-input").assertIsFocused()
    }
}
