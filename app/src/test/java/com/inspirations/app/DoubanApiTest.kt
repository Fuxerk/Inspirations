package com.inspirations.app

import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.DoubanApiException
import com.inspirations.app.data.MediaStatus
import com.inspirations.app.data.MediaType
import com.inspirations.app.data.WebInterestSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubanApiTest {

    private val api = DoubanApi()

    @Test
    fun parseSearchResponse_mapsMovieItem() {
        val text = """
            {
              "banned": "",
              "subjects": {
                "items": [
                  {
                    "layout": "subject",
                    "target": {
                      "id": "1292001",
                      "title": "海上钢琴师",
                      "card_subtitle": "意大利 / 剧情 音乐 / 朱塞佩·托纳多雷 / 蒂姆·罗斯 普路特·泰勒·文斯",
                      "cover_url": "https://img1.doubanio.com/view/photo/s_ratio_poster/public/p2914698334.jpg",
                      "rating": {"count": 1918649, "max": 10, "star_count": 4.5, "value": 9.3},
                      "year": "1998"
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val results = api.parseSearchResponse(MediaType.MOVIE, text)
        assertEquals(1, results.size)
        val result = results.first()
        assertEquals("1292001", result.id)
        assertEquals(MediaType.MOVIE, result.type)
        assertEquals("海上钢琴师", result.title)
        assertEquals("朱塞佩·托纳多雷", result.creator)
        assertEquals(9.3, result.rating!!, 0.001)
        assertEquals(1918649, result.ratingCount)
        assertEquals("1998", result.year)
        assertTrue(result.coverUrl.startsWith("https://img1.doubanio.com/"))
    }

    @Test
    fun parseSearchResponse_handlesEmptyAndUnknownFields() {
        assertTrue(api.parseSearchResponse(MediaType.BOOK, """{"subjects":{"items":[]}}""").isEmpty())
        assertTrue(api.parseSearchResponse(MediaType.MUSIC, """{}""").isEmpty())
        val one = api.parseSearchResponse(
            MediaType.BOOK,
            """{"subjects":{"items":[{"target":{"id":"11588813","title":"海上钢琴师","card_subtitle":"亚历山德罗·巴里科 / 2012 / 湖南文艺出版社","rating":{"value":8.7,"count":1792}}}]}}"""
        ).single()
        assertEquals("亚历山德罗·巴里科", one.creator)
        assertEquals(8.7, one.rating!!, 0.001)
        assertTrue(one.coverUrl.isEmpty())
    }

    @Test
    fun parseInterestsResponse_mapsPrivateFields() {
        val text = """
            {
              "start": 0,
              "count": 1,
              "total": 1,
              "interests": [
                {
                  "id": 1407115053,
                  "status": "done",
                  "comment": "重看依然会被结尾击中。",
                  "create_time": "2026-12-10 11:54:44",
                  "rating": {"count": 1, "max": 5, "star_count": 5, "value": 5},
                  "tags": ["经典", "音乐"],
                  "subject": {
                    "id": "1292001",
                    "title": "海上钢琴师",
                    "card_subtitle": "意大利 / 剧情 音乐 / 朱塞佩·托纳多雷 / 蒂姆·罗斯",
                    "pic": {"large": "https://img1.doubanio.com/view/photo/l/public/p1.jpg", "normal": "https://img1.doubanio.com/view/photo/m/public/p1.jpg"},
                    "rating": {"value": 9.3, "count": 1918649},
                    "directors": [{"name": "朱塞佩·托纳多雷"}],
                    "author": []
                  }
                }
              ]
            }
        """.trimIndent()
        val items = api.parseInterestsResponse(MediaType.MOVIE, text)
        assertEquals(1, items.size)
        val item = items.single()
        assertEquals("1292001", item.doubanId)
        assertEquals(MediaType.MOVIE, item.type)
        assertEquals("海上钢琴师", item.title)
        assertEquals("朱塞佩·托纳多雷", item.creator)
        assertEquals(MediaStatus.DONE, item.status)
        assertEquals(5, item.myRating)
        assertEquals("重看依然会被结尾击中。", item.comment)
        assertEquals(listOf("经典", "音乐"), item.tags)
        assertEquals("2026-12-10", item.date)
        assertEquals(9.3, item.doubanRating!!, 0.001)
        assertEquals(1918649, item.doubanRatingCount)
        assertTrue(item.coverUrl.contains("/l/public/p1.jpg"))
    }

    @Test
    fun parseInterestsResponse_mapsWishStatusAndBookAuthor() {
        val text = """
            {"interests":[{"status":"mark","rating":{"value":0},"create_time":"2026-11-01 08:00:00","subject":{"id":"1","title":"克拉拉与太阳","author":["石黑一雄"],"card_subtitle":"石黑一雄 / 2021 / 上海译文出版社","rating":{"value":8.2,"count":100}}}]}
        """.trimIndent()
        val item = api.parseInterestsResponse(MediaType.BOOK, text).single()
        assertEquals(MediaStatus.WISH, item.status)
        assertEquals("石黑一雄", item.creator)
        assertEquals(0, item.myRating)
        assertEquals("2026-11-01", item.date)
        assertNull(item.doubanRatingCount?.takeIf { it == 0 })
        assertEquals(100, item.doubanRatingCount)
    }

    @Test
    fun parseInterestsPage_readsTotalForPagination() {
        val text = """
            {
              "start": 50,
              "count": 1,
              "total": 827,
              "interests": [
                {
                  "status": "mark",
                  "create_time": "2026-11-01 08:00:00",
                  "subject": {"id": "99", "title": "想看的一部电影", "card_subtitle": "某导演", "rating": {"value": 8.0, "count": 100}}
                }
              ]
            }
        """.trimIndent()
        val page = api.parseInterestsPage(MediaType.MOVIE, text)
        assertEquals(827, page.total)
        assertEquals(1, page.interests.size)
        assertEquals("99", page.interests.single().doubanId)
        assertEquals(MediaStatus.WISH, page.interests.single().status)
    }

    @Test
    fun parseInterestsPage_toleratesMissingTotalAndInterests() {
        val page = api.parseInterestsPage(MediaType.MOVIE, """{"start":0,"count":0}""")
        assertNull(page.total)
        assertTrue(page.interests.isEmpty())
    }

    @Test
    fun cookieHelpers_extractUidMergeAndNormalize() {
        val merged = DoubanApi.mergeCookies(
            "bid=abc; dbcl2=\"12345678:xyz\"; ck=old",
            "ck=new; ll=\"108288\""
        )
        assertEquals("bid=abc; dbcl2=\"12345678:xyz\"; ck=new; ll=\"108288\"", merged)
        assertEquals("12345678", DoubanApi.extractUidFromCookie(merged))
        assertNull(DoubanApi.extractUidFromCookie("bid=abc; ck=new"))
        assertNull(DoubanApi.extractUidFromCookie("dbcl2=\"abc:def\""))
        assertEquals("dbcl2=\"1:2\"; bid=x", DoubanApi.normalizeCookie("  Cookie: dbcl2=\"1:2\"; bid=x\r\n"))
    }

    @Test
    fun creatorFromCardSubtitle_handlesAllTypes() {
        assertEquals("亚历山德罗·巴里科", DoubanApi.creatorFromCardSubtitle(MediaType.BOOK, "亚历山德罗·巴里科 / 2012 / 湖南文艺出版社"))
        assertEquals("朱塞佩·托纳多雷", DoubanApi.creatorFromCardSubtitle(MediaType.MOVIE, "意大利 / 剧情 音乐 / 朱塞佩·托纳多雷 / 蒂姆·罗斯"))
        assertEquals("Ennio Morricone", DoubanApi.creatorFromCardSubtitle(MediaType.MUSIC, "Ennio Morricone / 1999"))
        assertEquals(
            "ConcernedApe",
            DoubanApi.creatorFromCardSubtitle(MediaType.GAME, "星露谷/模拟/PC/Mac/Linux/ConcernedApe/2016-02-27")
        )
        assertEquals("", DoubanApi.creatorFromCardSubtitle(MediaType.MUSIC, ""))
    }

    @Test
    fun formatRating_usesOneDecimal() {
        assertEquals("9.3", DoubanApi.formatRating(9.3))
        assertEquals("9.0", DoubanApi.formatRating(9.0))
        assertNull(DoubanApi.formatRating(0.0))
        assertNull(DoubanApi.formatRating(null))
    }

    @Test
    fun interestStatusAndTypePath_matchDoubanParams() {
        assertEquals("mark", DoubanApi.statusParam(MediaStatus.WISH))
        assertEquals("doing", DoubanApi.statusParam(MediaStatus.DOING))
        assertEquals("done", DoubanApi.statusParam(MediaStatus.DONE))
        assertEquals("movie", DoubanApi.typePath(MediaType.MOVIE))
        assertEquals("book", DoubanApi.typePath(MediaType.BOOK))
        assertEquals("music", DoubanApi.typePath(MediaType.MUSIC))
        assertEquals("game", DoubanApi.typePath(MediaType.GAME))
    }

    @Test
    fun parseWebInterestForm_extractsSnapshotFieldsAndPassthrough() {
        val payload = """
            {
              "interest_status": "do",
              "tags": ["科幻", "经典"],
              "html": "<form><input type=\"hidden\" name=\"foldcollect\" value=\"F\"><input type=\"hidden\" name=\"ck\" value=\"ck123\"><input type=\"hidden\" name=\"rating\" value=\"4\"><input type=\"radio\" name=\"interest\" value=\"wish\"><input type=\"radio\" name=\"interest\" value=\"do\" checked=\"checked\"><textarea name=\"comment\">很好看 &amp; &quot;经典&quot;</textarea><input type=\"text\" name=\"tags\" value=\"旧标签\"><input type=\"checkbox\" name=\"private\" checked></form>"
            }
        """.trimIndent()
        val snapshot = DoubanApi.parseWebInterestForm(payload)
        assertEquals(mapOf("foldcollect" to "F"), snapshot.passthrough)
        assertEquals("do", snapshot.status)
        assertEquals("4", snapshot.rating)
        assertEquals("很好看 & \"经典\"", snapshot.comment)
        assertEquals(listOf("科幻", "经典"), snapshot.tags)
        assertTrue(snapshot.isPrivate)
        assertEquals("ck123", snapshot.ck)
    }

    @Test
    fun parseWebInterestForm_fallsBackToCheckedRadioTagsInputAndCookieCk() {
        val payload = """
            {"html":"<form><input type='radio' name='interest' value='wish' checked><input name='tags' value='旅行 电影'><input type='hidden' name='foldcollect' value='F'></form>"}
        """.trimIndent()
        val snapshot = DoubanApi.parseWebInterestForm(payload, fallbackCk = "cookieCk")
        assertEquals("wish", snapshot.status)
        assertEquals(listOf("旅行", "电影"), snapshot.tags)
        assertEquals("", snapshot.rating)
        assertEquals("", snapshot.comment)
        assertFalse(snapshot.isPrivate)
        assertEquals("cookieCk", snapshot.ck)
        assertEquals(mapOf("foldcollect" to "F"), snapshot.passthrough)
    }

    @Test
    fun parseWebInterestForm_rejectsEmptyAndMissingHtml() {
        assertThrows(DoubanApiException::class.java) { DoubanApi.parseWebInterestForm("") }
        assertThrows(DoubanApiException::class.java) { DoubanApi.parseWebInterestForm("not json") }
        assertThrows(DoubanApiException::class.java) { DoubanApi.parseWebInterestForm("""{"html":""}""") }
    }

    @Test
    fun buildWebInterestFormFields_clearsRatingForWishAndPreservesExistingFields() {
        val snapshot = WebInterestSnapshot(
            passthrough = linkedMapOf("foldcollect" to "F"),
            status = "do",
            rating = "4",
            comment = "不错",
            tags = listOf("科幻", "经典"),
            isPrivate = true,
            ck = "oldck"
        )

        val wish = DoubanApi.buildWebInterestFormFields(snapshot, MediaStatus.WISH, "newck")
        assertEquals("F", wish["foldcollect"])
        assertEquals("wish", wish["interest"])
        assertEquals("", wish["rating"])
        assertEquals("科幻 经典", wish["tags"])
        assertEquals("不错", wish["comment"])
        assertEquals("on", wish["private"])
        assertEquals("newck", wish["ck"])

        val doing = DoubanApi.buildWebInterestFormFields(snapshot, MediaStatus.DOING, "")
        assertEquals("do", doing["interest"])
        assertEquals("4", doing["rating"])
        assertEquals("oldck", doing["ck"])

        val done = DoubanApi.buildWebInterestFormFields(snapshot, MediaStatus.DONE, "fresh")
        assertEquals("collect", done["interest"])
        assertEquals("4", done["rating"])
        assertEquals("fresh", done["ck"])

        val cleared = DoubanApi.buildWebInterestFormFields(
            snapshot,
            MediaStatus.DONE,
            "fresh",
            ratingOverride = 0,
            commentOverride = "",
            tagsOverride = listOf("新标签")
        )
        assertEquals("", cleared["rating"])
        assertEquals("", cleared["comment"])
        assertEquals("新标签", cleared["tags"])

        val overridden = DoubanApi.buildWebInterestFormFields(
            snapshot,
            MediaStatus.DOING,
            "fresh",
            ratingOverride = 5,
            commentOverride = "更新后的短评",
            tagsOverride = emptyList()
        )
        assertEquals("5", overridden["rating"])
        assertEquals("更新后的短评", overridden["comment"])
        assertEquals("", overridden["tags"])
    }

    @Test
    fun decodeWebMutationResponse_requiresExplicitSuccess() {
        listOf(
            """{"r":0}""",
            """{"ok":true}""",
            """{"success":true}""",
            """{"status":"ok"}""",
            """{"status":"success"}""",
            """{"r":0,"msg":"ok"}"""
        ).forEach { body -> DoubanApi.decodeWebMutationResponse(body) }

        fun failure(body: String): String {
            val error = assertThrows(DoubanApiException::class.java) {
                DoubanApi.decodeWebMutationResponse(body)
            }
            return error.message.orEmpty()
        }

        assertTrue(failure("""{"r":1,"msg":"ck无效"}""").contains("ck无效"))
        assertTrue(failure("""{"error":"bad request"}""").contains("bad request"))
        assertTrue(failure("""{"ok":false,"msg":"操作失败"}""").contains("操作失败"))
        assertTrue(failure("""{"success":false}""").contains("失败"))
        assertTrue(failure("""{"status":"failed"}""").contains("failed"))
        assertTrue(failure("""{"msg":"请先登录"}""").contains("请先登录"))
        assertTrue(failure("""{}""").contains("明确"))
        assertTrue(failure("").contains("空响应"))
        assertTrue(failure("<html>login</html>").contains("异常"))
    }

    @Test
    fun webInterestHelpers_encodeFormAndExtractCkAndCookie() {
        assertEquals("wish", DoubanApi.webStatusParam(MediaStatus.WISH))
        assertEquals("do", DoubanApi.webStatusParam(MediaStatus.DOING))
        assertEquals("collect", DoubanApi.webStatusParam(MediaStatus.DONE))

        val encoded = DoubanApi.encodeForm(
            linkedMapOf("interest" to "wish", "comment" to "很好看 好", "ck" to "a+b")
        )
        assertEquals("interest=wish&comment=%E5%BE%88%E5%A5%BD%E7%9C%8B+%E5%A5%BD&ck=a%2Bb", encoded)

        assertEquals("ck123", DoubanApi.extractCkFromHtml("""<input type="hidden" name="ck" value="ck123">"""))
        assertEquals("rev456", DoubanApi.extractCkFromHtml("""<input value='rev456' name='ck'>"""))
        assertEquals("data789", DoubanApi.extractCkFromHtml("""<div data-ck="data789"></div>"""))
        assertEquals("query1", DoubanApi.extractCkFromHtml("""<a href="/j/subject/1/interest?ck=query1">x</a>"""))
        assertNull(DoubanApi.extractCkFromHtml("<html></html>"))

        assertEquals("token123", DoubanApi.extractCookieValue("bid=abc; dbcl2=\"12345678:xyz\"; ck=token123", "ck"))
        assertNull(DoubanApi.extractCookieValue("bid=abc; ck=", "ck"))
        assertNull(DoubanApi.extractCookieValue("bid=abc", "ck"))

        assertTrue(DoubanApi.isCkRelatedError("ck 无效"))
        assertTrue(DoubanApi.isCkRelatedError("invalid token"))
        assertTrue(DoubanApi.isCkRelatedError("请先登录"))
        assertTrue(DoubanApi.isCkRelatedError("重新登录"))
        assertFalse(DoubanApi.isCkRelatedError("网络连接失败"))
        assertFalse(DoubanApi.isCkRelatedError(""))
    }
    @Test
    fun subjectAppUrl_usesDoubanSchemeAndTypePaths() {
        assertEquals("douban://douban.com/book/123", DoubanApi.subjectAppUrl(MediaType.BOOK, "123"))
        assertEquals("douban://douban.com/movie/456", DoubanApi.subjectAppUrl(MediaType.MOVIE, "456"))
        assertEquals("douban://douban.com/music/789", DoubanApi.subjectAppUrl(MediaType.MUSIC, "789"))
        assertEquals("douban://douban.com/game/321", DoubanApi.subjectAppUrl(MediaType.GAME, "321"))

        assertEquals("https://www.douban.com/book/123/", DoubanApi.subjectUrl(MediaType.BOOK, "123"))
        assertEquals("https://www.douban.com/movie/456/", DoubanApi.subjectUrl(MediaType.MOVIE, "456"))
        assertEquals("https://www.douban.com/music/789/", DoubanApi.subjectUrl(MediaType.MUSIC, "789"))
        assertEquals("https://www.douban.com/game/321/", DoubanApi.subjectUrl(MediaType.GAME, "321"))
    }
}
