package com.inspirations.app.ui.screens

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.inspirations.app.data.DoubanApi
import com.inspirations.app.data.DoubanSession
import com.inspirations.app.ui.components.AppIconTile
import com.inspirations.app.ui.components.EditorTopBar
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.InspoTextField
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.Motion
import com.inspirations.app.ui.theme.pressScale
import kotlinx.coroutines.launch

/**
 * 豆瓣登录：通过 WebView 完成豆瓣官方网页登录，只读取登录成功后的会话 Cookie；
 * 另外提供粘贴 Cookie 的备用入口。账号密码不会被应用读取或保存。
 */
@Composable
fun DoubanLoginDialog(
    onDismiss: () -> Unit,
    onSubmitCookie: suspend (String) -> Result<DoubanSession>,
    onLoggedIn: (DoubanSession) -> Unit
) {
    val palette = LocalInspoPalette.current
    val scope = rememberCoroutineScope()
    var manualMode by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var autoAttempted by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cookieInput by remember { mutableStateOf("") }
    var webViewHolder by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewHolder?.let { view ->
                runCatching {
                    view.stopLoading()
                    view.loadUrl("about:blank")
                    view.destroy()
                }
            }
            webViewHolder = null
        }
    }

    fun submitCookie(raw: String) {
        if (busy) return
        val normalized = DoubanApi.normalizeCookie(raw)
        if (normalized.isBlank()) {
            error = "请先粘贴豆瓣 Cookie"
            return
        }
        busy = true
        error = null
        scope.launch {
            val result = onSubmitCookie(normalized)
            busy = false
            result.fold(
                onSuccess = { onLoggedIn(it) },
                onFailure = { error = it.message ?: "登录失败，请稍后重试" }
            )
        }
    }

    val captureState = rememberUpdatedState(newValue = {
        if (!busy && !autoAttempted) {
            val cookies = DoubanApi.mergeCookies(
                CookieManager.getInstance().getCookie("https://www.douban.com"),
                CookieManager.getInstance().getCookie("https://m.douban.com")
            )
            if (DoubanApi.extractUidFromCookie(cookies) != null) {
                autoAttempted = true
                submitCookie(cookies)
            }
        }
    })

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        InspoBackground(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().tapHapticFeedback()) {
                EditorTopBar(
                    title = "登录豆瓣",
                    onBack = { if (!busy) onDismiss() }
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp)
                ) {
                    if (!manualMode) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconTile(
                                icon = Icons.Rounded.Language,
                                accent = palette.accent,
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (busy) "正在校验登录状态…" else "在下方登录豆瓣账号",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "登录成功后自动返回，仅保存会话用于导入标记",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val webShape = RoundedCornerShape(20.dp)
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(webShape)
                                .background(palette.card)
                                .border(1.dp, palette.border, webShape),
                            factory = { context ->
                                WebView(context).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView,
                                            request: WebResourceRequest
                                        ): Boolean {
                                            val scheme = request.url.scheme.orEmpty()
                                            val host = request.url.host.orEmpty()
                                            val isWeb = scheme == "https" || scheme == "http"
                                            val isDouban = host == "douban.com" || host.endsWith(".douban.com") ||
                                                host.endsWith(".doubanio.com")
                                            return !(isWeb && isDouban)
                                        }

                                        override fun onPageFinished(view: WebView, url: String) {
                                            super.onPageFinished(view, url)
                                            view.postDelayed({ captureState.value() }, 700)
                                        }
                                    }
                                    webViewHolder = this
                                    loadUrl("https://accounts.douban.com/passport/login")
                                }
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "网页登录遇到问题？",
                                color = palette.textTertiary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    manualMode = true
                                    error = null
                                },
                                modifier = Modifier.pressScale(interaction, pressedScale = 0.95f),
                                shape = CircleShape,
                                color = Color.Transparent,
                                contentColor = palette.accent,
                                tonalElevation = 0.dp,
                                interactionSource = interaction
                            ) {
                                Text(
                                    text = "使用 Cookie 登录",
                                    color = palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "使用 Cookie 登录",
                            color = palette.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "在浏览器登录豆瓣后，复制 douban.com 的整段 Cookie 粘贴到下方。Cookie 会加密保存在本机。",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        InspoTextField(
                            value = cookieInput,
                            onValueChange = {
                                cookieInput = it
                                error = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "dbcl2=...; bid=...; ck=...",
                            singleLine = false,
                            minHeight = 180.dp,
                            accent = palette.accent,
                            maxLength = 6000
                        )
                        Spacer(Modifier.height(14.dp))
                        val primaryInteraction = remember { MutableInteractionSource() }
                        val canSubmit = cookieInput.isNotBlank() && !busy
                        Surface(
                            onClick = { submitCookie(cookieInput) },
                            enabled = canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(primaryInteraction, pressedScale = 0.97f, enabled = canSubmit),
                            shape = CircleShape,
                            color = if (canSubmit) palette.accent else palette.cardElevated,
                            contentColor = if (canSubmit) palette.onAccent else palette.textTertiary,
                            border = BorderStroke(1.dp, if (canSubmit) Color.Transparent else palette.border),
                            tonalElevation = 0.dp,
                            interactionSource = primaryInteraction
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.onAccent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "验证并登录",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            onClick = {
                                manualMode = false
                                error = null
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            shape = CircleShape,
                            color = Color.Transparent,
                            contentColor = palette.textSecondary,
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "返回网页登录",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    error?.let { message ->
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.danger.copy(alpha = if (palette.dark) 0.12f else 0.08f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Error,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = message,
                                color = palette.danger,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
