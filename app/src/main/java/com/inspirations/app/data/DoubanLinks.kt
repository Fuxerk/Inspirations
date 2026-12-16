package com.inspirations.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri

object DoubanLinks {
    const val APP_PACKAGE = "com.douban.frodo"

    fun appIntent(type: MediaType, doubanId: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(DoubanApi.subjectAppUrl(type, doubanId))).apply {
            setPackage(APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun webIntent(type: MediaType, doubanId: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(DoubanApi.subjectUrl(type, doubanId))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun open(context: Context, type: MediaType, doubanId: String): Boolean {
        if (doubanId.isBlank()) return false
        val openedApp = runCatching { context.startActivity(appIntent(type, doubanId)) }.isSuccess
        if (openedApp) return true
        return runCatching { context.startActivity(webIntent(type, doubanId)) }.isSuccess
    }
}
