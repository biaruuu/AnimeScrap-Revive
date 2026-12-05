package com.talent.animescrapsources.animesources

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit

internal val apiClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

internal fun fetchJson(request: Request): JsonObject =
    apiClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("HTTP ${response.code} from ${request.url.host}")
        JsonParser.parseString(response.body!!.string()).asJsonObject
    }

// APIs return explicit nulls, so every read goes through these.
internal fun JsonObject.value(name: String): JsonElement? = get(name)?.takeUnless { it.isJsonNull }
internal fun JsonObject.text(name: String): String? = value(name)?.asString?.takeIf { it.isNotBlank() }
internal fun JsonObject.obj(name: String): JsonObject? = value(name)?.asJsonObject
internal fun JsonObject.objects(name: String): List<JsonObject> =
    value(name)?.asJsonArray?.map { it.asJsonObject } ?: emptyList()

internal fun htmlToText(html: String): String =
    Jsoup.parseBodyFragment(html.replace("\n", "").replace(Regex("(?i)<br\\s*/?>"), "\n"))
        .body().wholeText().trim()

internal fun prettify(value: String): String =
    value.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
