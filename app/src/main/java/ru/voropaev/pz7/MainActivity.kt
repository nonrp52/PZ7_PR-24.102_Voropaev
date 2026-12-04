package ru.voropaev.pz7

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ru.voropaev.pz7.data.RestRepository
import ru.voropaev.pz7.presentation.GameTime

/** Подключает экран и репозиторий. Создано 04-12-2026. Автор: Воропаев, ПР-24.102. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("game_time", MODE_PRIVATE)
        val repository = RestRepository("http://10.0.2.2:8765/api")
        setContent { GameTime(repository, preferences) }
    }
}
