package ru.voropaev.pz7.presentation

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.voropaev.pz7.R
import ru.voropaev.pz7.domain.Game
import ru.voropaev.pz7.domain.GameRepository
import ru.voropaev.pz7.domain.isValidEmail

private val colors = lightColorScheme(
    primary = Color(0xFFBC1647), onPrimary = Color.White,
    background = Color(0xFFFFF8FA), surface = Color(0xFFFFFBFC),
    secondaryContainer = Color(0xFFFFDCE6), tertiary = Color(0xFF654C94)
)
private val poppins = FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_semibold, FontWeight.SemiBold))
private val defaultType = Typography()
private val gameType = defaultType.copy(
    displayMedium = defaultType.displayMedium.copy(fontFamily = poppins, fontWeight = FontWeight.SemiBold),
    displaySmall = defaultType.displaySmall.copy(fontFamily = poppins, fontWeight = FontWeight.SemiBold),
    headlineLarge = defaultType.headlineLarge.copy(fontFamily = poppins, fontWeight = FontWeight.SemiBold),
    titleLarge = defaultType.titleLarge.copy(fontFamily = poppins, fontWeight = FontWeight.SemiBold),
    bodyLarge = defaultType.bodyLarge.copy(fontFamily = poppins),
    labelLarge = defaultType.labelLarge.copy(fontFamily = poppins, fontWeight = FontWeight.SemiBold)
)
private val welcome = listOf(
    "Find your team" to "Найдите единомышленников и соберите команду.",
    "Make time to play" to "Выберите день и назначьте время игры.",
    "Ready to play?" to "Создайте аккаунт и опубликуйте первую игру."
)
private val clockFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

@Composable
fun GameTime(repository: GameRepository, prefs: SharedPreferences) {
    var page by remember { mutableStateOf("splash") }
    var token by remember { mutableStateOf(prefs.getString("token", "").orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun navigate(next: String) {
        error = null
        page = next
        prefs.edit().putString("page", next).apply()
    }

    fun request(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: java.io.IOException) {
                error = "Сервер недоступен. Проверьте подключение."
            } catch (failure: Exception) {
                error = failure.message ?: "Не удалось выполнить запрос."
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(700)
        page = prefs.getString("page", "welcome0") ?: "welcome0"
    }
    LaunchedEffect(error) {
        if (error != null) {
            delay(5000)
            error = null
        }
    }
    BackHandler(enabled = busy || page in listOf("schedule", "success", "terms", "privacy")) {
        if (!busy) navigate(if (page in listOf("terms", "privacy")) {
            prefs.getString("legalReturn", "register") ?: "register"
        } else "landing")
    }

    MaterialTheme(colorScheme = colors, typography = gameType) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = page == "landing",
            drawerContent = {
                ModalDrawerSheet {
                    TextButton(onClick = { scope.launch { drawer.close() } }) { Text("✕ Закрыть") }
                    NavigationDrawerItem(label = { Text("Schedule Game") }, selected = false, onClick = {
                        navigate("schedule")
                        scope.launch { drawer.close() }
                    })
                    NavigationDrawerItem(label = { Text("Выйти") }, selected = false, onClick = {
                        token = ""
                        prefs.edit().remove("token").apply()
                        navigate("login")
                        scope.launch { drawer.close() }
                    })
                }
            }
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(24.dp)) {
                    Text("GaameTime", style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary)
                    if (page == "register" || page == "login") {
                        Text(
                            if (page == "register") "Create Account" else "Sign In",
                            modifier = Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                    error?.let { message ->
                        Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(message, Modifier.weight(1f))
                                TextButton(onClick = { error = null }) { Text("✕") }
                            }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Spacer(Modifier.height(12.dp))
                        when (page) {
                            "splash" -> Text("Game on.", style = MaterialTheme.typography.displayMedium)
                            "welcome0", "welcome1", "welcome2" -> {
                                val step = page.last().digitToInt()
                                Text(welcome[step].first, style = MaterialTheme.typography.displayMedium)
                                Text(welcome[step].second)
                                Button(onClick = { navigate(if (step == 2) "register" else "welcome${step + 1}") }) {
                                    Text(if (step == 2) "Get started" else "Next")
                                }
                                TextButton(onClick = { navigate("register") }) { Text("Skip") }
                            }
                            "register", "login" -> {
                                val registering = page == "register"
                                key(page) {
                                    AuthForm(registering, busy, onSubmit = { email, password ->
                                        request {
                                            token = repository.authenticate(email, password, registering)
                                            prefs.edit().putString("token", token).apply()
                                            navigate("landing")
                                        }
                                    }, onSwitch = { navigate(if (registering) "login" else "register") },
                                        onLegal = { screen ->
                                            prefs.edit().putString("legalReturn", page).apply()
                                            navigate(screen)
                                        })
                                }
                            }
                            "landing" -> {
                                TextButton(onClick = { scope.launch { drawer.open() } }) { Text("☰ Меню") }
                                Text("Ready for your next game?", style = MaterialTheme.typography.displaySmall)
                                Card(Modifier.fillMaxWidth()) {
                                    Text("Выберите дату и пригласите команду на игру.", Modifier.padding(24.dp))
                                }
                            }
                            "schedule" -> ScheduleForm(prefs, busy, onBack = { navigate("landing") }, onPublish = { game ->
                                request {
                                    repository.publish(token, game)
                                    prefs.edit().remove("name").remove("date").remove("time").apply()
                                    navigate("success")
                                }
                            })
                            "success" -> {
                                Text("Success", style = MaterialTheme.typography.displayMedium)
                                Text("Игра опубликована.")
                                Button(onClick = { navigate("landing") }) { Text("Вернуться на главную") }
                            }
                            "terms", "privacy" -> {
                                Text(if (page == "terms") "Пользовательское соглашение" else "Политика конфиденциальности",
                                    style = MaterialTheme.typography.headlineMedium)
                                if (page == "terms") {
                                    Text("GaameTime предназначен для учебного планирования игр. Используйте тестовые данные при регистрации и публикации.")
                                } else {
                                    PrivacyPdf(context)
                                }
                                TextButton(onClick = { navigate(prefs.getString("legalReturn", "register") ?: "register") }) {
                                    Text("Назад")
                                }
                            }
                        }
                    }
                    if (page == "landing") {
                        Button(onClick = { navigate("schedule") }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("+ Schedule Game")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthForm(register: Boolean, busy: Boolean, onSubmit: (String, String) -> Unit,
    onSwitch: () -> Unit, onLegal: (String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
        isError = checked && !isValidEmail(email), modifier = Modifier.fillMaxWidth())
    if (checked && !isValidEmail(email)) Text("Введите адрес вида name@domain.ru", color = MaterialTheme.colorScheme.error)
    OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = { TextButton(onClick = { visible = !visible }) { Text(if (visible) "Скрыть" else "Показать") } },
        modifier = Modifier.fillMaxWidth())
    if (checked && password.length < 6) Text("Пароль должен содержать минимум 6 символов", color = MaterialTheme.colorScheme.error)
    Button(enabled = !busy, onClick = {
        checked = true
        if (isValidEmail(email) && password.length >= 6) onSubmit(email, password)
    }) { Text(if (busy) "Подождите…" else if (register) "Create Account" else "Sign In") }
    TextButton(enabled = !busy, onClick = onSwitch) { Text(if (register) "Уже есть аккаунт" else "Создать аккаунт") }
    TextButton(enabled = !busy, onClick = { onLegal("privacy") }) { Text("Политика конфиденциальности") }
    TextButton(enabled = !busy, onClick = { onLegal("terms") }) { Text("Пользовательское соглашение") }
}

@Composable
private fun ScheduleForm(prefs: SharedPreferences, busy: Boolean, onBack: () -> Unit, onPublish: (Game) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(prefs.getString("name", "").orEmpty()) }
    var date by remember { mutableStateOf(LocalDate.parse(prefs.getString("date", LocalDate.now().toString()))) }
    var time by remember { mutableStateOf(LocalTime.parse(prefs.getString("time", "18:00"))) }
    Text("Schedule Game", style = MaterialTheme.typography.headlineLarge)
    OutlinedTextField(name, {
        name = it
        prefs.edit().putString("name", it).apply()
    }, label = { Text("Game name") }, enabled = !busy, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedButton(enabled = !busy, onClick = {
        DatePickerDialog(context, { _, y, m, d ->
            date = LocalDate.of(y, m + 1, d)
            prefs.edit().putString("date", date.toString()).apply()
        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }) { Text("Дата · $date") }
    OutlinedButton(enabled = !busy, onClick = {
        TimePickerDialog(context, { _, h, m ->
            time = LocalTime.of(h, m)
            prefs.edit().putString("time", time.toString()).apply()
        }, time.hour, time.minute, true).show()
    }) { Text("Время · ${time.format(clockFormat)}") }
    Button(enabled = !busy && name.isNotBlank(), onClick = {
        onPublish(Game(name.trim(), date.toString(), time.format(clockFormat)))
    }) { Text(if (busy) "Публикация…" else "Publish") }
    TextButton(enabled = !busy, onClick = onBack) { Text("Назад") }
}
