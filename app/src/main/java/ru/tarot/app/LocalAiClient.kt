package ru.tarot.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object LocalAiClient {
    suspend fun interpret(
        endpoint: String,
        model: String,
        question: String,
        cards: List<DrawnCard>,
    ): String = withContext(Dispatchers.IO) {
        val baseUrl = endpoint.trim().trimEnd('/')
        require(baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
            "Адрес сервера должен начинаться с http:// или https://"
        }
        require(model.isNotBlank()) { "Укажи название локальной модели" }

        val spread = cards.joinToString("\n") {
            "${it.position}: ${it.card.name} (${if (it.isReversed) "перевернутая" else "прямая"}) — ${it.meaning}"
        }
        val prompt = """
            Дай бережную и конкретную символическую трактовку расклада таро.
            Ответь по-русски: свяжи три позиции в цельный ответ на вопрос, укажи полезный
            следующий шаг и закончи коротким напоминанием, что карты — повод для размышления,
            а не точное предсказание или замена профессиональной помощи.

            Вопрос: $question
            Карты:
            $spread
        """.trimIndent()

        val body = JSONObject()
            .put("model", model.trim())
            .put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", prompt),
                ),
            )
            .put("temperature", 0.7)
            .put("stream", false)

        val connection = URL("$baseUrl/chat/completions").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 120_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val status = connection.responseCode
            val responseStream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(responseText).optString("error") }.getOrNull()
                throw IOException("Локальная модель ответила с ошибкой HTTP $status${detail?.takeIf(String::isNotBlank)?.let { ": $it" } ?: ""}")
            }

            JSONObject(responseText)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
                .ifBlank { throw IOException("Модель вернула пустой ответ") }
        } finally {
            connection.disconnect()
        }
    }
}
