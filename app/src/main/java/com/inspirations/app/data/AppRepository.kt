package com.inspirations.app.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dataFile = File(appContext.filesDir, "inspirations_data.json")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        coerceInputValues = true
    }

    private val storageJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
        coerceInputValues = true
    }

    fun load(): AppData = synchronized(ioLock) {
        if (!dataFile.exists()) {
            val fresh = AppData()
            runCatching { save(fresh) }
            return@synchronized fresh
        }
        runCatching {
            decode(dataFile.readText(Charsets.UTF_8))
        }.getOrElse {
            val fresh = AppData()
            runCatching { save(fresh) }
            fresh
        }
    }

    fun encode(data: AppData): String = json.encodeToString(AppData.serializer(), data)

    fun decode(text: String): AppData {
        val root = json.parseToJsonElement(text).jsonObject
        val format = root["format"]?.jsonPrimitive?.contentOrNull
        require(format == AppData.FORMAT) { "不是有效的 Inspirations 备份文件" }
        return json.decodeFromJsonElement(AppData.serializer(), root)
    }

    fun save(data: AppData) {
        synchronized(ioLock) {
            val text = storageJson.encodeToString(AppData.serializer(), data)
            val temp = File(dataFile.parentFile, "${dataFile.name}.tmp")
            temp.writeText(text, Charsets.UTF_8)
            if (dataFile.exists()) dataFile.delete()
            if (!temp.renameTo(dataFile)) {
                dataFile.writeText(text, Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    private companion object {
        val ioLock = Any()
    }
}
