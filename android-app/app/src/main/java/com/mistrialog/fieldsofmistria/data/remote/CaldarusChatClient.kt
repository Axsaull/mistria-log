package com.mistrialog.fieldsofmistria.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.local.FarmSaveEntity
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.MistriaStaticCatalog
import com.mistrialog.fieldsofmistria.data.repository.TownRankBreakdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed interface ChatStreamEvent {
    data class TextDelta(val delta: String) : ChatStreamEvent
    data class ToolAction(
        val type: String,
        val label: String,
        val params: JsonObject,
    ) : ChatStreamEvent
    data class Done(val interactionId: String?) : ChatStreamEvent
    data class Error(val message: String) : ChatStreamEvent
}

data class PreparedChatImage(
    val base64Jpeg: String,
    val previewBitmap: Bitmap,
)

object CaldarusChatClient {
    private const val CHAT_ENDPOINT = "https://mistria-companion.cloud.run/api/chat"
    private val json = Json { ignoreUnknownKeys = true }

    fun buildSaveContext(
        save: FarmSaveEntity,
        catalog: MistriaStaticCatalog,
        rank: TownRankBreakdown,
        goals: List<CustomGoalEntity>,
    ): JsonObject {
        val villagerNamesById = catalog.villagers.associate { it.id to it.name }
        val giftedToday = save.villagerGiftedToday.mapNotNull { villagerNamesById[it] }
        val heartsByName = save.villagerHearts
            .filterValues { it > 0 }
            .mapKeys { (id, _) -> villagerNamesById[id] ?: id }

        val missingSeasonalMuseum = catalog.museumItems
            .filter { m ->
                m.id !in save.donatedMuseum &&
                    (save.season in m.seasons || "Any" in m.seasons)
            }
            .map { "${it.name} (${it.category}, ${it.location}, ${it.weather})" }

        val missingSeasonalSeals = catalog.sealGroups.flatMap { g ->
            g.bundles.flatMap { b ->
                b.items.filter { item ->
                    item.id !in save.completedSeals &&
                        (save.season in item.seasons || "Any" in item.seasons)
                }.map { "${it.name} [${b.name}]" }
            }
        }

        val incompleteQuests = catalog.quests
            .filter { it.id !in save.completedQuests }
            .map { it.title }

        val activeGoals = goals.filter { !it.done }
            .map { "${it.title} (${it.season}, ${it.category})" }

        val todaysBirthdays = catalog.villagers
            .filter { it.birthdaySeason == save.season && it.birthdayDay == save.day }
            .map { it.name }

        val upcomingBirthdays = catalog.villagers
            .filter {
                it.birthdaySeason == save.season &&
                    it.birthdayDay in (save.day + 1)..(save.day + 7)
            }
            .sortedBy { it.birthdayDay }
            .map { "${it.name} (${it.birthdaySeason} ${it.birthdayDay})" }

        return buildJsonObject {
            put("farmName", save.farmName)
            put("farmerName", save.farmerName)
            put("year", save.year)
            put("season", save.season)
            put("day", save.day)
            put("weekday", MistriaConstants.dayOfWeek(save.day))
            put("daysLeftInSeason", (28 - save.day).coerceAtLeast(0))
            put("townRank", "${rank.rankName} Star (${rank.rankLevel}/100, ${rank.nextRankLabel})")
            put("repairsPercent", rank.repairsPercent)
            put("museumPercent", rank.museumPercent)
            put("minesPercent", rank.minesPercent)
            put("masteryPercent", rank.masteryPercent)
            if (save.marriedTo.isNotBlank()) {
                put("spouse", villagerNamesById[save.marriedTo] ?: save.marriedTo)
            }
            put("donatedMuseumCount", save.donatedMuseum.size)
            put("totalMuseumCount", catalog.museumItems.size)
            put("completedSealsCount", save.completedSeals.size)
            put(
                "mineFloors",
                buildJsonObject {
                    save.mineFloors.forEach { (k, v) -> put(k, v) }
                },
            )
            put(
                "villagerHearts",
                buildJsonObject {
                    heartsByName.forEach { (k, v) -> put(k, v) }
                },
            )
            put("giftedToday", JsonArray(giftedToday.map { JsonPrimitive(it) }))
            put("todaysBirthdays", JsonArray(todaysBirthdays.map { JsonPrimitive(it) }))
            put("upcomingBirthdays", JsonArray(upcomingBirthdays.map { JsonPrimitive(it) }))
            put("activeGoals", JsonArray(activeGoals.map { JsonPrimitive(it) }))
            put("missingSeasonalSeals", JsonArray(missingSeasonalSeals.take(25).map { JsonPrimitive(it) }))
            put("missingSeasonalMuseum", JsonArray(missingSeasonalMuseum.take(35).map { JsonPrimitive(it) }))
            put("incompleteQuests", JsonArray(incompleteQuests.take(15).map { JsonPrimitive(it) }))
        }
    }

    fun streamChat(
        message: String,
        imageBase64: String?,
        previousInteractionId: String?,
        saveContext: JsonObject,
        apiKey: String = "",
    ): Flow<ChatStreamEvent> = flow {
        val body = buildJsonObject {
            put("message", message)
            if (!imageBase64.isNullOrBlank()) {
                put("imageBase64", imageBase64)
                put("imageMimeType", "image/jpeg")
            }
            if (!previousInteractionId.isNullOrBlank()) {
                put("previousInteractionId", previousInteractionId)
            }
            put("saveContext", saveContext)
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(CHAT_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 90_000
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "text/event-stream")
                if (apiKey.isNotBlank()) {
                    setRequestProperty("X-Gemini-Api-Key", apiKey.trim())
                }
            }

            conn.outputStream.use { os ->
                os.write(body.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            if (stream == null) {
                emit(ChatStreamEvent.Error("Server returned HTTP $status with no response."))
                return@flow
            }

            var currentEvent = "message"
            val dataBuffer = StringBuilder()
            var receivedDone = false

            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("event:") -> {
                            currentEvent = line.removePrefix("event:").trim()
                        }
                        line.startsWith("data:") -> {
                            if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                            dataBuffer.append(line.removePrefix("data:").trim())
                        }
                        line.isEmpty() -> {
                            if (dataBuffer.isNotEmpty()) {
                                val raw = dataBuffer.toString()
                                dataBuffer.clear()
                                val parsed = runCatching {
                                    json.parseToJsonElement(raw).jsonObject
                                }.getOrNull()

                                if (parsed != null) {
                                    when (currentEvent) {
                                        "text" -> {
                                            val delta = parsed["delta"]?.jsonPrimitive?.content.orEmpty()
                                            if (delta.isNotEmpty()) {
                                                emit(ChatStreamEvent.TextDelta(delta))
                                            }
                                        }
                                        "action" -> {
                                            val type = parsed["type"]?.jsonPrimitive?.content.orEmpty()
                                            val label = parsed["label"]?.jsonPrimitive?.content.orEmpty()
                                            val params = parsed["params"]?.jsonObject ?: buildJsonObject {}
                                            if (type.isNotEmpty()) {
                                                emit(ChatStreamEvent.ToolAction(type, label, params))
                                            }
                                        }
                                        "done" -> {
                                            receivedDone = true
                                            val id = parsed["interactionId"]
                                                ?.takeIf { it is JsonPrimitive && it.isString }
                                                ?.jsonPrimitive?.content
                                            emit(ChatStreamEvent.Done(id))
                                        }
                                        "error" -> {
                                            receivedDone = true
                                            val msg = parsed["message"]?.jsonPrimitive?.content
                                                ?: "Gemini request failed."
                                            emit(ChatStreamEvent.Error(msg))
                                        }
                                    }
                                }
                                currentEvent = "message"
                            }
                        }
                    }
                }
            }

            if (!receivedDone) {
                emit(ChatStreamEvent.Done(previousInteractionId))
            }
        } catch (t: Throwable) {
            val friendly = when {
                t.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                    t.message?.contains("Failed to connect", ignoreCase = true) == true ->
                    "You appear to be offline. Your checklists & calendar work 100% offline, and Ask Caldarus will reconnect when online."
                else -> t.message ?: "Could not reach Ask Caldarus right now."
            }
            emit(ChatStreamEvent.Error(friendly))
        } finally {
            conn?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun prepareImage(context: Context, uri: Uri): PreparedChatImage? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                val maxDim = 1280
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null

                val scale = minOf(
                    1f,
                    maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat(),
                )
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    decoded
                }

                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

                // Small crisp preview for chat thumbnail
                val prevScale = minOf(1f, 320f / maxOf(scaled.width, scaled.height).toFloat())
                val preview = if (prevScale < 1f) {
                    Bitmap.createScaledBitmap(
                        scaled,
                        (scaled.width * prevScale).toInt().coerceAtLeast(1),
                        (scaled.height * prevScale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    scaled
                }
                PreparedChatImage(base64Jpeg = b64, previewBitmap = preview)
            }.getOrNull()
        }
}
