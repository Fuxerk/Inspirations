package com.inspirations.app.data

import com.inspirations.app.util.Dates
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

open class DoubanApiException(message: String) : Exception(message)

private class WebEndpointUnsupportedException(message: String) : DoubanApiException(message)

private class HttpStatusException(val status: Int, message: String) : DoubanApiException(message)

internal data class WebInterestSnapshot(
    val passthrough: Map<String, String>,
    val status: String,
    val rating: String,
    val comment: String,
    val tags: List<String>,
    val isPrivate: Boolean,
    val ck: String
)

/**
 * 豆瓣网页接口的轻量封装：
 * - 搜索：m.douban.com/rexxar/api/v2/search/subjects（movie / book / music / ilmen）
 * - 登录校验：m.douban.com/mine/（未登录会跳转到 accounts.douban.com/passport/login）
 * - 标记写入：优先网页端 /j/subject/{id}/interest 表单（wish / do / collect），不可用时回退移动端 rexxar
 * - 收藏读取：m.douban.com/rexxar/api/v2/user/{uid}/interests
 *
 * 这些接口并非豆瓣面向第三方开放的正式 API，可能随豆瓣调整而失效；
 * 应用不会内置任何账号、密码或开发者密钥，登录 Cookie 只加密保存在本机。
 */
class DoubanApi {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun search(type: MediaType, query: String, cookie: String? = null): List<DoubanSearchResult> =
        withContext(Dispatchers.IO) {
            val typeParam = when (type) {
                MediaType.BOOK -> "book"
                MediaType.MOVIE -> "movie"
                MediaType.MUSIC -> "music"
                MediaType.GAME -> "ilmen"
            }
            val url = buildString {
                append(BASE).append("/search/subjects?q=")
                append(URLEncoder.encode(query.trim(), "UTF-8"))
                append("&type=").append(typeParam)
                append("&loc_id=&start=0&count=20&sort=relevance")
            }
            val text = get(url, cookie = cookie, referer = "https://m.douban.com/search/").text
            parseSearchResponse(type, text)
        }

    suspend fun verifyAndFetchSession(rawCookie: String): DoubanSession = withContext(Dispatchers.IO) {        val cookie = normalizeCookie(rawCookie)
        val uid = extractUidFromCookie(cookie)
            ?: throw DoubanApiException("Cookie 中缺少有效的 dbcl2，请确认已登录豆瓣")
        val mine = get("https://m.douban.com/mine/", cookie = cookie, referer = "https://m.douban.com/")
        if (mine.finalUrl.contains("accounts.douban.com") || mine.finalUrl.contains("/passport/login")) {
            throw DoubanApiException("登录状态无效或已过期，请重新登录")
        }
        val profileText = get("$BASE/user/$uid", cookie = cookie, referer = "https://m.douban.com/").text
        val profile = runCatching { json.parseToJsonElement(profileText).jsonObject }.getOrNull()
        val name = profile?.str("name").orEmpty().ifBlank { "豆瓣用户" }
        val avatar = profile?.str("avatar").orEmpty()
        DoubanSession(
            uid = uid,
            name = name,
            avatar = avatar,
            cookies = cookie,
            loggedInAt = System.currentTimeMillis()
        )
    }

    suspend fun fetchAllInterests(session: DoubanSession): List<DoubanInterest> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DoubanInterest>()
        val seen = mutableSetOf<String>()
        val statuses = listOf("done", "doing", "mark")
        var first = true
        for (type in MediaType.entries) {
            for (status in statuses) {
                val typeParam = when (type) {
                    MediaType.BOOK -> "book"
                    MediaType.MOVIE -> "movie"
                    MediaType.MUSIC -> "music"
                    MediaType.GAME -> "game"
                }
                var start = 0
                var pages = 0
                while (pages < INTERESTS_MAX_PAGES) {
                    if (!first) delay(180)
                    first = false
                    val url = "$BASE/user/${session.uid}/interests?type=$typeParam&status=$status" +
                        "&start=$start&count=$INTERESTS_PAGE_SIZE&sort=time"
                    val text = get(url, cookie = session.cookies, referer = "https://m.douban.com/").text
                    val page = parseInterestsPage(type, text)
                    val items = page.interests
                    var addedAny = false
                    items.forEach { item ->
                        if (seen.add("${item.type.name}:${item.doubanId}")) {
                            results += item
                            addedAny = true
                        }
                    }
                    pages += 1
                    start += items.size
                    if (items.isEmpty() || !addedAny) break
                    val total = page.total
                    if (total != null && start >= total) break
                }
            }
        }
        results
    }

    /**
     * 在豆瓣标记想看 / 在看 / 看过。
     * 优先走网页端条目编辑表单：GET /j/subject/{id}/interest 读取当前表单，
     * 再 POST `interest=wish|do|collect`、ck 以及原有评分 / 短评 / 标签 / 隐藏字段，
     * 成功响应需包含明确的 r=0（或 ok/success=true）。失败时回退移动端 rexxar 接口。
     */
    suspend fun setInterest(
        session: DoubanSession,
        type: MediaType,
        doubanId: String,
        status: MediaStatus,
        rating: Int? = null,
        comment: String? = null,
        tags: List<String>? = null
    ): Unit = withContext(Dispatchers.IO) {
        val id = doubanId.trim()
        if (id.isBlank()) throw DoubanApiException("条目缺少豆瓣 ID")
        if (!id.all { it.isDigit() }) throw DoubanApiException("条目 ID 格式无效")

        val webFailure = try {
            setInterestViaWeb(session.cookies, type, webHost(type), id, status, rating, comment, tags)
            null
        } catch (e: DoubanApiException) {
            e
        } catch (e: Exception) {
            DoubanApiException(e.message ?: "豆瓣标记失败，请稍后重试")
        }
        if (webFailure == null) return@withContext

        val message = webFailure.message.orEmpty()
        val canTryMobile = webFailure is WebEndpointUnsupportedException ||
            (message.isNotBlank() &&
                !message.contains("网络连接失败") &&
                !message.contains("请求过于频繁") &&
                !message.contains("登录"))
        if (!canTryMobile) throw webFailure

        try {
            setInterestViaRexxar(session, type, id, status, rating, comment, tags)
        } catch (e: Exception) {
            val mobileFailure = if (e is DoubanApiException) e else DoubanApiException(e.message ?: "豆瓣标记失败，请稍后重试")
            if (webFailure is WebEndpointUnsupportedException) throw mobileFailure
            throw webFailure
        }
    }

    private fun setInterestViaWeb(
        cookie: String,
        type: MediaType,
        host: String,
        id: String,
        status: MediaStatus,
        rating: Int?,
        comment: String?,
        tags: List<String>?
    ) {
        val referer = webSubjectPageUrl(type, host, id)
        val formUrl = "$host/j/subject/$id/interest"
        val payload = try {
            executeHttp(
                url = formUrl,
                method = "GET",
                body = null,
                cookie = cookie,
                referer = referer,
                origin = null,
                userAgent = PC_USER_AGENT,
                accept = "application/json, text/javascript, */*; q=0.01",
                xRequestedWith = true
            )
        } catch (e: HttpStatusException) {
            when (e.status) {
                404, 405, 410, 501 -> throw WebEndpointUnsupportedException("豆瓣网页条目标记接口不可用")
                401, 403 -> throw DoubanApiException("豆瓣登录状态已失效，请重新登录后再试")
                else -> throw e
            }
        }
        if (isLoginResponse(payload.finalUrl, payload.text)) {
            throw DoubanApiException("豆瓣登录状态已失效，请重新登录后再试")
        }
        val snapshot = parseWebInterestForm(payload.text)
        var ck = snapshot.ck.ifBlank { extractCookieValue(cookie, "ck").orEmpty() }
        if (ck.isBlank()) ck = fetchCkFromSubjectPage(type, host, id, cookie)

        var refreshedCk = false
        while (true) {
            val fields = buildWebInterestFormFields(snapshot, status, ck, rating, comment, tags)
            try {
                val response = executeHttp(
                    url = formUrl,
                    method = "POST",
                    body = encodeForm(fields),
                    cookie = cookie,
                    referer = referer,
                    origin = host,
                    userAgent = PC_USER_AGENT,
                    accept = "application/json, text/javascript, */*; q=0.01",
                    xRequestedWith = true
                )
                if (isLoginResponse(response.finalUrl, response.text)) {
                    throw DoubanApiException("豆瓣登录状态已失效，请重新登录后再试")
                }
                decodeWebMutationResponse(response.text)
                return
            } catch (e: DoubanApiException) {
                val message = e.message.orEmpty()
                if (isCkRelatedError(message)) {
                    if (!refreshedCk) {
                        refreshedCk = true
                        val fresh = runCatching { fetchCkFromSubjectPage(type, host, id, cookie) }.getOrNull()
                        if (!fresh.isNullOrBlank() && fresh != ck) {
                            ck = fresh
                            continue
                        }
                    }
                    throw DoubanApiException("豆瓣登录状态可能已失效，请重新登录后再试：$message")
                }
                throw e
            }
        }
    }

    private fun fetchCkFromSubjectPage(type: MediaType, host: String, id: String, cookie: String): String {
        val pageUrl = webSubjectPageUrl(type, host, id)
        val page = try {
            executeHttp(
                url = pageUrl,
                method = "GET",
                body = null,
                cookie = cookie,
                referer = "$host/",
                origin = null,
                userAgent = PC_USER_AGENT,
                accept = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                xRequestedWith = false
            )
        } catch (e: HttpStatusException) {
            if (e.status == 401 || e.status == 403) {
                throw DoubanApiException("豆瓣登录状态已失效，请重新登录后再试")
            }
            throw e
        }
        if (isLoginResponse(page.finalUrl, page.text)) {
            throw DoubanApiException("豆瓣登录状态已失效，请重新登录后再试")
        }
        val ck = extractCkFromHtml(page.text)
            ?: throw DoubanApiException("无法获取豆瓣校验码，请重新登录后重试")
        return ck
    }

    private fun setInterestViaRexxar(
        session: DoubanSession,
        type: MediaType,
        id: String,
        status: MediaStatus,
        rating: Int?,
        comment: String?,
        tags: List<String>?
    ) {
        val typeParam = typePath(type)
        val ck = extractCookieValue(session.cookies, "ck")
            ?: runCatching { fetchCkFromSubjectPage(type, webHost(type), id, session.cookies) }.getOrNull()
        val form = buildString {
            append("status=").append(URLEncoder.encode(statusParam(status), "UTF-8"))
            if (rating != null) {
                val value = if (status == MediaStatus.WISH || rating <= 0) "" else rating.coerceIn(1, 5).toString()
                append("&rating=").append(URLEncoder.encode(value, "UTF-8"))
            }
            if (comment != null) {
                append("&comment=").append(URLEncoder.encode(comment.trim(), "UTF-8"))
            }
            if (tags != null) {
                append("&tags=").append(URLEncoder.encode(tags.joinToString(" "), "UTF-8"))
            }
            if (!ck.isNullOrBlank()) {
                append("&ck=").append(URLEncoder.encode(ck, "UTF-8"))
            }
        }
        postForm(
            url = "$BASE/$typeParam/$id/interest",
            form = form,
            cookie = session.cookies,
            referer = "https://m.douban.com/$typeParam/subject/$id/"
        )
    }

    private fun isLoginResponse(finalUrl: String, body: String): Boolean {
        if (finalUrl.contains("accounts.douban.com") || finalUrl.contains("/passport/login")) return true
        val trimmed = body.trimStart()
        if (trimmed.startsWith("{")) return false
        return body.contains("accounts.douban.com") || body.contains("passport/login")
    }

    private fun webHost(type: MediaType): String = when (type) {
        MediaType.MOVIE -> "https://movie.douban.com"
        MediaType.BOOK -> "https://book.douban.com"
        MediaType.MUSIC -> "https://music.douban.com"
        MediaType.GAME -> "https://www.douban.com"
    }

    private fun webSubjectPageUrl(type: MediaType, host: String, id: String): String =
        if (type == MediaType.GAME) "$host/game/$id/" else "$host/subject/$id/"

    fun parseSearchResponse(type: MediaType, text: String): List<DoubanSearchResult> {
        val root = json.parseToJsonElement(text).jsonObject
        val items = (root["subjects"] as? JsonObject)?.get("items") as? JsonArray ?: return emptyList()
        return items.mapNotNull { element ->
            val target = ((element as? JsonObject)?.get("target") as? JsonObject) ?: return@mapNotNull null
            val id = target.str("id")
            val title = target.str("title")
            if (id.isBlank() || title.isBlank()) return@mapNotNull null
            val subtitle = target.str("card_subtitle")
            val rating = target["rating"] as? JsonObject
            DoubanSearchResult(
                id = id,
                type = type,
                title = title,
                subtitle = subtitle,
                creator = creatorFromCardSubtitle(type, subtitle),
                coverUrl = target.str("cover_url").ifBlank { extractPic(target["pic"]) },
                rating = rating?.double("value"),
                ratingCount = rating?.int("count"),
                year = target.str("year")
            )
        }
    }

    fun parseInterestsPage(type: MediaType, text: String): DoubanInterestsPage {
        val root = json.parseToJsonElement(text).jsonObject
        return DoubanInterestsPage(
            total = root.int("total"),
            interests = parseInterests(type, root)
        )
    }

    fun parseInterestsResponse(type: MediaType, text: String): List<DoubanInterest> =
        parseInterestsPage(type, text).interests

    private fun parseInterests(type: MediaType, root: JsonObject): List<DoubanInterest> {
        val interests = root["interests"] as? JsonArray ?: return emptyList()
        return interests.mapNotNull { element ->
            val record = element as? JsonObject ?: return@mapNotNull null
            val subject = record["subject"] as? JsonObject ?: return@mapNotNull null
            val id = subject.str("id")
            val title = subject.str("title")
            if (id.isBlank() || title.isBlank()) return@mapNotNull null
            val card = subject.str("card_subtitle")
            val status = when (record.str("status")) {
                "done" -> MediaStatus.DONE
                "doing" -> MediaStatus.DOING
                else -> MediaStatus.WISH
            }
            val myRating = ((record["rating"] as? JsonObject)?.double("value") ?: 0.0).roundToInt().coerceIn(0, 5)
            val subjectRating = subject["rating"] as? JsonObject
            val creator = when (type) {
                MediaType.BOOK -> (subject["author"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    ?.joinToString(" / ")
                    .orEmpty()
                    .ifBlank { creatorFromCardSubtitle(type, card) }

                MediaType.MOVIE -> (subject["directors"] as? JsonArray)
                    ?.mapNotNull { ((it as? JsonObject)?.get("name") as? JsonPrimitive)?.contentOrNull }
                    ?.joinToString(" / ")
                    .orEmpty()
                    .ifBlank { creatorFromCardSubtitle(type, card) }

                else -> creatorFromCardSubtitle(type, card)
            }
            val createTime = record.str("create_time").take(10)
            val date = if (DATE_REGEX.matches(createTime)) createTime else Dates.todayIso()
            val tags = (record["tags"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            DoubanInterest(
                doubanId = id,
                type = type,
                title = title,
                creator = creator,
                subtitle = card,
                coverUrl = extractPic(subject["pic"]).ifBlank { subject.str("cover_url") },
                doubanRating = subjectRating?.double("value"),
                doubanRatingCount = subjectRating?.int("count"),
                status = status,
                myRating = myRating,
                comment = record.str("comment").trim(),
                tags = tags,
                date = date
            )
        }
    }

    private fun get(url: String, cookie: String?, referer: String): HttpResult {
        return executeHttp(
            url = url,
            method = "GET",
            body = null,
            cookie = cookie,
            referer = referer,
            origin = null,
            userAgent = USER_AGENT,
            accept = "application/json, text/plain, */*",
            xRequestedWith = false
        )
    }

    private fun postForm(url: String, form: String, cookie: String?, referer: String): HttpResult {
        val result = executeHttp(
            url = url,
            method = "POST",
            body = form,
            cookie = cookie,
            referer = referer,
            origin = "https://m.douban.com",
            userAgent = USER_AGENT,
            accept = "application/json, text/plain, */*",
            xRequestedWith = true
        )
        val businessError = runCatching {
            val body = result.text
            val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            if (root == null) {
                ""
            } else {
                val bizCode = root.int("code")
                val r = root.int("r")
                val okFalse = root["ok"]?.let { (it as? JsonPrimitive)?.contentOrNull == "false" } == true
                val successFalse = root["success"]?.let { (it as? JsonPrimitive)?.contentOrNull == "false" } == true
                val msg = root.str("msg")
                    .ifBlank { root.str("localized_message") }
                    .ifBlank { root.str("error") }
                when {
                    bizCode != null && bizCode != 0 -> msg.ifBlank { "code=$bizCode" }
                    r != null && r != 0 -> msg.ifBlank { "r=$r" }
                    okFalse || successFalse -> msg.ifBlank { "豆瓣接口返回失败状态" }
                    else -> ""
                }
            }
        }.getOrDefault("")
        if (businessError.isNotBlank()) throw DoubanApiException("豆瓣接口错误：$businessError")
        return result
    }

    private fun executeHttp(
        url: String,
        method: String,
        body: String?,
        cookie: String?,
        referer: String,
        origin: String?,
        userAgent: String,
        accept: String,
        xRequestedWith: Boolean
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            requestMethod = method
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Referer", referer)
            setRequestProperty("Accept", accept)
            if (origin != null) setRequestProperty("Origin", origin)
            if (xRequestedWith) setRequestProperty("X-Requested-With", "XMLHttpRequest")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
        }
        return try {
            if (body != null) {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw HttpStatusException(code, httpErrorMessage(code, text))
            }
            HttpResult(text, connection.url.toString())
        } catch (e: DoubanApiException) {
            throw e
        } catch (_: Exception) {
            throw DoubanApiException("网络连接失败，请检查网络后重试")
        } finally {
            connection.disconnect()
        }
    }

    private fun httpErrorMessage(code: Int, body: String): String {
        val serverMessage = runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            root.str("localized_message").ifBlank { root.str("msg") }
        }.getOrNull().orEmpty()
        return when (code) {
            401, 403 -> "豆瓣拒绝了请求，可能需要验证或登录状态已失效"
            418 -> "豆瓣暂时限制了请求，请稍后再试"
            429 -> "请求过于频繁，请稍后再试"
            else -> if (serverMessage.isNotBlank()) "豆瓣接口错误：$serverMessage" else "豆瓣接口返回错误（$code）"
        }
    }

    private data class HttpResult(val text: String, val finalUrl: String)

    companion object {
        private const val BASE = "https://m.douban.com/rexxar/api/v2"
        private const val INTERESTS_PAGE_SIZE = 50
        private const val INTERESTS_MAX_PAGES = 200
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 16; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val PC_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")
        private val helperJson = Json { ignoreUnknownKeys = true; isLenient = true }
        private val INPUT_TAG_REGEX = Regex("(?is)<input\\b[^>]*>")
        private val INPUT_ATTR_REGEX = Regex("([\\w-]+)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+)))?")
        private val COMMENT_TEXTAREA_REGEX = Regex("(?is)<textarea\\b[^>]*\\bname\\s*=\\s*[\"']?comment\\b[^>]*>(.*?)</textarea>")
        private val CK_ERROR_REGEX = Regex(
            "(?i)\\bck\\b|invalid\\s*token|token\\s*(invalid|expired)|ck\\s*(expired|invalid)|" +
                "ck.{0,20}(无效|过期)|(无效|过期).{0,20}ck|请先登录|更新.{0,20}登录状态|重新登录"
        )

        internal fun parseWebInterestForm(payloadText: String, fallbackCk: String = ""): WebInterestSnapshot {
            val trimmed = payloadText.trim()
            if (trimmed.isEmpty()) throw WebEndpointUnsupportedException("豆瓣接口返回空响应")
            val root = runCatching { helperJson.parseToJsonElement(trimmed).jsonObject }.getOrNull()
                ?: throw WebEndpointUnsupportedException("豆瓣未返回条目编辑表单")
            val html = root.str("html")
            if (html.isBlank()) throw WebEndpointUnsupportedException("豆瓣未返回条目编辑表单，请确认登录状态")

            val fields = INPUT_TAG_REGEX.findAll(html).map { parseHtmlAttributes(it.value) }.toList()
            fun named(name: String) = fields.filter { it["name"].equals(name, ignoreCase = true) }

            val checkedInterest = named("interest").firstOrNull { it.containsKey("checked") }
            val rawStatus = root.str("interest_status").trim()
                .ifBlank { checkedInterest?.get("value").orEmpty().trim() }
            val rating = named("rating").firstOrNull()?.get("value").orEmpty().trim()
            val commentMatch = COMMENT_TEXTAREA_REGEX.find(html)
            val comment = decodeHtml(commentMatch?.groupValues?.get(1).orEmpty()).replace("\r\n", "\n")

            val tagsFromPayload = (root["tags"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                ?.filter { it.isNotEmpty() }
            val tags = tagsFromPayload ?: named("tags").firstOrNull()?.get("value").orEmpty()
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val isPrivate = named("private").firstOrNull()?.containsKey("checked") == true
            val passthrough = LinkedHashMap<String, String>()
            fields.forEach { attrs ->
                val name = attrs["name"].orEmpty()
                if (name.isNotEmpty()
                    && attrs["type"].equals("hidden", ignoreCase = true)
                    && !name.equals("rating", ignoreCase = true)
                    && !name.equals("ck", ignoreCase = true)
                ) {
                    passthrough[name] = attrs["value"].orEmpty()
                }
            }
            val ck = named("ck").firstOrNull()?.get("value").orEmpty().trim()
                .ifBlank { root.str("ck").trim() }
                .ifBlank { fallbackCk.trim() }
            return WebInterestSnapshot(
                passthrough = passthrough,
                status = rawStatus,
                rating = rating,
                comment = comment,
                tags = tags,
                isPrivate = isPrivate,
                ck = ck
            )
        }

        internal fun buildWebInterestFormFields(
            snapshot: WebInterestSnapshot,
            status: MediaStatus,
            ck: String,
            ratingOverride: Int? = null,
            commentOverride: String? = null,
            tagsOverride: List<String>? = null
        ): Map<String, String> {
            val fields = LinkedHashMap<String, String>()
            fields.putAll(snapshot.passthrough)
            fields["interest"] = webStatusParam(status)
            fields["rating"] = when {
                status == MediaStatus.WISH -> ""
                ratingOverride != null -> if (ratingOverride <= 0) "" else ratingOverride.coerceIn(1, 5).toString()
                else -> snapshot.rating
            }
            fields["tags"] = (tagsOverride ?: snapshot.tags).joinToString(" ")
            fields["comment"] = commentOverride ?: snapshot.comment
            if (snapshot.isPrivate) fields["private"] = "on"
            fields["ck"] = ck.ifBlank { snapshot.ck }
            return fields
        }

        internal fun decodeWebMutationResponse(body: String) {
            val trimmed = body.trim()
            if (trimmed.isEmpty()) throw DoubanApiException("豆瓣接口返回空响应")
            val root = runCatching { helperJson.parseToJsonElement(trimmed).jsonObject }.getOrNull()
                ?: throw DoubanApiException("豆瓣接口返回异常响应")
            val errorText = root.str("error").trim()
            val msg = root.str("msg").trim()
                .ifBlank { errorText }
                .ifBlank { root.str("localized_message").trim() }
            val r = root.int("r")
            val ok = root.str("ok").trim().lowercase()
            val success = root.str("success").trim().lowercase()
            val status = root.str("status").trim().lowercase()

            if (r != null && r != 0) throw DoubanApiException(msg.ifBlank { "豆瓣接口返回失败（r=$r）" })
            if (errorText.isNotBlank()) throw DoubanApiException(msg)
            if (ok == "false" || success == "false") throw DoubanApiException(msg.ifBlank { "豆瓣接口返回失败状态" })
            if (status == "fail" || status == "failed" || status == "error") {
                throw DoubanApiException(msg.ifBlank { "豆瓣接口返回失败状态（$status）" })
            }
            if (msg.isNotBlank() && r == null && root["ok"] == null && root["success"] == null && status.isBlank()) {
                throw DoubanApiException(msg)
            }
            val explicitSuccess = r == 0 || ok == "true" || success == "true" || status == "ok" || status == "success"
            if (!explicitSuccess) throw DoubanApiException(msg.ifBlank { "豆瓣接口缺少明确的成功状态" })
        }

        internal fun extractCkFromHtml(html: String): String? {
            val patterns = listOf(
                Regex("(?is)name\\s*=\\s*[\"']ck[\"'][^>]*value\\s*=\\s*[\"']([^\"']+)[\"']"),
                Regex("(?is)value\\s*=\\s*[\"']([^\"']+)[\"'][^>]*name\\s*=\\s*[\"']ck[\"']"),
                Regex("(?i)data-ck\\s*=\\s*[\"']([^\"']+)[\"']"),
                Regex("(?i)[?&]ck=([A-Za-z0-9]+)")
            )
            return patterns.firstNotNullOfOrNull { regex ->
                regex.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
            }
        }

        internal fun encodeForm(fields: Map<String, String>): String =
            fields.entries.joinToString("&") { (key, value) ->
                "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
            }

        internal fun extractCookieValue(cookieHeader: String, name: String): String? {
            val pattern = Regex("(?:^|;\\s*)${Regex.escape(name)}=([^;]+)")
            return pattern.find(cookieHeader)?.groupValues?.getOrNull(1)
                ?.trim()
                ?.trim('"')
                ?.takeIf { it.isNotEmpty() }
        }

        internal fun isCkRelatedError(message: String): Boolean =
            message.isNotBlank() && CK_ERROR_REGEX.containsMatchIn(message)

        internal fun webStatusParam(status: MediaStatus): String = when (status) {
            MediaStatus.WISH -> "wish"
            MediaStatus.DOING -> "do"
            MediaStatus.DONE -> "collect"
        }

        internal fun decodeHtml(input: String): String {
            if ('&' !in input) return input
            var text = input
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&nbsp;", " ")
            text = Regex("&#(x?)([0-9a-fA-F]+);").replace(text) { match ->
                val code = runCatching {
                    if (match.groupValues[1].isNotEmpty()) match.groupValues[2].toInt(16) else match.groupValues[2].toInt()
                }.getOrNull()
                if (code != null && Character.isValidCodePoint(code)) String(Character.toChars(code)) else match.value
            }
            return text.replace("&amp;", "&")
        }

        private fun parseHtmlAttributes(tag: String): Map<String, String> {
            val body = tag.replaceFirst(Regex("(?is)^<\\w+"), "").replace(Regex("(?is)/?>\\s*$"), "")
            val result = LinkedHashMap<String, String>()
            INPUT_ATTR_REGEX.findAll(body).forEach { match ->
                val name = match.groupValues[1].lowercase()
                val raw = match.groupValues[2]
                    .ifEmpty { match.groupValues[3] }
                    .ifEmpty { match.groupValues[4] }
                result[name] = decodeHtml(raw)
            }
            return result
        }

        fun formatRating(value: Double?): String? =
            value?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) }

        fun typePath(type: MediaType): String = when (type) {
            MediaType.BOOK -> "book"
            MediaType.MOVIE -> "movie"
            MediaType.MUSIC -> "music"
            MediaType.GAME -> "game"
        }

        fun statusParam(status: MediaStatus): String = when (status) {
            MediaStatus.WISH -> "mark"
            MediaStatus.DOING -> "doing"
            MediaStatus.DONE -> "done"
        }

        fun subjectUrl(type: MediaType, doubanId: String): String {
            return "https://www.douban.com/${typePath(type)}/$doubanId/"
        }

        fun subjectAppUrl(type: MediaType, doubanId: String): String =
            "douban://douban.com/${typePath(type)}/$doubanId"

        fun normalizeCookie(raw: String): String = raw
            .replace("\r", "")
            .replace("\n", "")
            .trim()
            .removePrefix("Cookie:")
            .removePrefix("cookie:")
            .trim()

        fun extractUidFromCookie(cookie: String): String? {
            val dbcl2 = cookie.split(";")
                .map { it.trim() }
                .firstOrNull { it.startsWith("dbcl2=") }
                ?.substringAfter("=")
                ?.trim()
                ?.trim('"')
                ?: return null
            val uid = dbcl2.substringBefore(":").trim()
            return uid.takeIf { it.length >= 4 && it.all(Char::isDigit) }
        }

        /** 合并 WebView 在 www.douban.com 与 m.douban.com 下拿到的 Cookie，后者覆盖前者同名项。 */
        fun mergeCookies(vararg cookieHeaders: String?): String {
            val map = LinkedHashMap<String, String>()
            cookieHeaders.forEach { header ->
                header.orEmpty().split(";").forEach { part ->
                    val trimmed = part.trim()
                    val index = trimmed.indexOf('=')
                    if (index > 0) {
                        val name = trimmed.substring(0, index).trim()
                        val value = trimmed.substring(index + 1).trim()
                        if (name.isNotEmpty()) map[name] = value
                    }
                }
            }
            return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun creatorFromCardSubtitle(type: MediaType, cardSubtitle: String): String {
            val parts = cardSubtitle.split("/").map { it.trim() }.filter { it.isNotEmpty() }
            return when (type) {
                MediaType.BOOK -> parts.firstOrNull().orEmpty()
                MediaType.MOVIE -> parts.getOrNull(2).orEmpty().ifBlank { parts.firstOrNull().orEmpty() }
                MediaType.MUSIC -> parts.firstOrNull().orEmpty()
                MediaType.GAME -> {
                    val developer = if (parts.size >= 2 && DATE_REGEX.matches(parts.last())) {
                        parts[parts.size - 2]
                    } else {
                        ""
                    }
                    developer.takeIf { it.length in 1..40 }
                        ?: parts.getOrNull(parts.size - 2).orEmpty().takeIf { it.length in 1..40 }.orEmpty()
                }
            }
        }

    }
}

private fun JsonObject.str(key: String): String {
    val element = this[key] ?: return ""
    return when (element) {
        is JsonPrimitive -> element.contentOrNull.orEmpty()
        else -> ""
    }
}

private fun JsonObject.double(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.int(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private fun extractPic(element: JsonElement?): String = when (element) {
    is JsonObject -> element.str("large").ifBlank { element.str("normal") }.ifBlank { element.str("small") }
    is JsonPrimitive -> element.contentOrNull.orEmpty()
    else -> ""
}
