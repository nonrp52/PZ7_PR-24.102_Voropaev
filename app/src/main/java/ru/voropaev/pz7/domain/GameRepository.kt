package ru.voropaev.pz7.domain

/** Данные новой игры. Создано 04-12-2026. Автор: Воропаев, ПР-24.102. */
data class Game(val name: String, val date: String, val time: String)

/** Контракт сервера. Создано 04-12-2026. Автор: Воропаев, ПР-24.102. */
interface GameRepository {
    /** Создаёт аккаунт по email и паролю, если register=true, иначе выполняет вход. Возвращает токен. */
    suspend fun authenticate(email: String, password: String, register: Boolean): String

    /** Сохраняет game от имени пользователя с указанным token. */
    suspend fun publish(token: String, game: Game)
}

fun isValidEmail(email: String): Boolean = Regex("[a-z0-9]+@[a-z0-9]+\\.ru").matches(email)
