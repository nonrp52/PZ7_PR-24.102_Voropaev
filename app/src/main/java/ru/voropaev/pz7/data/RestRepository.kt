package ru.voropaev.pz7.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import ru.voropaev.pz7.domain.Game
import ru.voropaev.pz7.domain.GameRepository

/** Выполняет REST-запросы. Создано 04-12-2026. Автор: Воропаев, ПР-24.102. */
class RestRepository(private val baseUrl: String) : GameRepository {
    private val client = OkHttpClient()

    override suspend fun authenticate(email: String, password: String, register: Boolean): String {
        val payload = JSONObject().put("email", email).put("password", password)
        return post(if (register) "register" else "login", payload).getString("token")
    }

    override suspend fun publish(token: String, game: Game) {
        post("games", JSONObject().put("name", game.name).put("date", game.date).put("time", game.time), token)
    }

    private suspend fun post(path: String, payload: JSONObject, token: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/$path")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
            token?.let { request.header("Authorization", "Bearer $it") }
            client.newCall(request.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).getString("error") }.getOrNull()
                    error(message ?: "Ошибка сервера (${response.code})")
                }
                JSONObject(body)
            }
        }
}
