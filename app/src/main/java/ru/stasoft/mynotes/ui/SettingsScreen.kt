package ru.stasoft.mynotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val MODS = ru.stasoft.mynotes.modules.Modules

private val MODULE_PAGES = listOf("budget", "health", "util", "auto", "day", "giga", "route")

/** Технические пункты: внешний вид, безопасность, данные, версия. */
@Composable
fun SettingsDialog(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onImport: () -> Unit,
    onCheck: () -> Unit,
    onBackup: () -> Unit,
    onBioOn: () -> Unit,
) {
    val ctx = LocalContext.current
    val version = remember(ctx) {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (_: Exception) { "" }
    }
    var page by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // Назад: из вложенной страницы — на страницу раздела, из раздела — к списку, из списка — закрыть.
    fun goBack() {
        page = when (page) {
            null -> { onDismiss(); null }
            "icon", "wallpaper" -> "look"
            "budget", "health", "util", "auto", "day", "giga", "route" -> "mods"
            else -> null
        }
    }
    var showQuick by remember { mutableStateOf(false) }
    if (showQuick) QuickPresetsDialog(vm) { showQuick = false }
    Dialog(onDismissRequest = { goBack() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val pageTitles = mapOf(
                    "look" to "Внешний вид", "advanced" to "Расширенные настройки", "icon" to "Значок приложения", "security" to "Безопасность", "data" to "Данные и копии", "lists" to "Подсказки значений",
                    "modules" to "Модули", "mods" to "Настройки модулей", "wallpaper" to "Обои", "budget" to "Бюджет", "health" to "Показатели", "util" to "Коммунальные услуги", "auto" to "Авто", "day" to "Папка дня", "giga" to "Голосовой ввод", "route" to "Маршрут", "help" to "Справка", "about" to "О программе",
                )
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.IconButton(onClick = { goBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                    Text(pageTitles[page] ?: "Настройки", style = MaterialTheme.typography.titleLarge)
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 64.dp)) {
                    if (page in listOf("budget", "health", "util", "auto", "day", "giga", "route")) HelpLink(page!!, Modifier.padding(horizontal = 16.dp))
                    when (page) {
                        null -> {
                            SettingsAction(Icons.Filled.Palette, "Внешний вид", "Тема, кнопки, значок, обои") { page = "look" }
                            SettingsAction(Icons.Filled.Settings, "Расширенные настройки", "Дополнительные параметры работы") { page = "advanced" }
                            SettingsAction(Icons.Filled.Fingerprint, "Безопасность", "Пароль и вход по отпечатку") { page = "security" }
                            SettingsAction(Icons.Filled.Backup, "Данные и копии", "Резервные копии, импорт, проверка показаний") { page = "data" }
                            SettingsAction(Icons.Filled.Add, "Быстрые заметки", "Долгое нажатие на «+»: заготовки «папка + шаблон»") { showQuick = true }
                            SettingsAction(Icons.Filled.Lightbulb, "Подсказки значений", "Списки для полей: «Магазин:», «Авто:»…") { page = "lists" }
                            SettingsAction(Icons.Filled.Extension, "Модули", "Включение необязательных функций") { page = "modules" }
                            if (MODULE_PAGES.any { MODS.on(it) }) SettingsAction(Icons.Filled.Tune, "Настройки модулей", "Бюджет, авто, папка дня и другие") { page = "mods" }
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            SettingsAction(Icons.Filled.Info, "Справка", "Переменные, шаблоны и каждый модуль с примерами") { page = "help" }
                            SettingsAction(Icons.Filled.Info, "О программе", "МоиЗаметки" + if (version.isNotEmpty()) " · версия $version" else "") { page = "about" }
                        }
                        "mods" -> {
                            if (MODS.on("budget")) SettingsAction(Icons.Filled.Savings, "Бюджет", "Категории и лимиты расходов") { page = "budget" }
                            if (MODS.on("health")) SettingsAction(Icons.Filled.Info, "Показатели", "Список показателей здоровья") { page = "health" }
                            if (MODS.on("util")) SettingsAction(Icons.Filled.Info, "Коммунальные услуги", "Счётчики, тарифы, напоминание") { page = "util" }
                            if (MODS.on("auto")) SettingsAction(Icons.Filled.DirectionsCar, "Авто", "Машины, регламент ТО, привязка заметок") { page = "auto" }
                            if (MODS.on("day")) SettingsAction(Icons.Filled.CalendarMonth, "Папка дня", "График и шаблоны для нового дня") { page = "day" }
                            if (MODS.on("giga")) SettingsAction(Icons.Filled.Mic, "Голосовой ввод", "Ключ GigaChat для ИИ-разбора") { page = "giga" }
                            if (MODS.on("route")) SettingsAction(Icons.Filled.Directions, "Маршрут", "Город для адресов без города") { page = "route" }
                            if (MODULE_PAGES.none { MODS.on(it) }) Text("Включите нужные модули в разделе «Модули»: у тех, что имеют настройки, они появятся здесь.", Modifier.padding(16.dp))
                        }
                        "look" -> {
                    SettingsAction(Icons.Filled.Apps, "Значок приложения", "Шесть вариантов значка") { page = "icon" }
                    SettingsAction(Icons.Filled.Wallpaper, "Обои", if (vm.wallpaper in 1..WALLPAPERS.size) WALLPAPERS[vm.wallpaper - 1].title + " · " + vm.wallpaperAlpha + "%" else "Без обоев") { page = "wallpaper" }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    SettingsTitle("Тема")
                    listOf(0 to "Как в системе", 1 to "Светлая", 2 to "Тёмная").forEach { (mode, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.setTheme(mode) }.padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppRadio(selected = vm.themeMode == mode, onClick = { vm.setTheme(mode) })
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    SettingsTitle("Размер строк")
                    listOf(0 to "Плотно (маленькие отступы)", 1 to "Средне", 2 to "Как раньше").forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.chooseRowDensity(value) }.padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppRadio(selected = vm.rowDensity == value, onClick = { vm.chooseRowDensity(value) })
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    SettingsTitle("Список задач")
                    Text(
                        "Интервал между строками в заметке. Своя настройка, не зависит от «Размера строк».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                    listOf(0 to "Плотно (5 dp)", 1 to "Средне (10 dp)", 2 to "Просторно (20 dp)", 3 to "Пользовательский").forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.chooseCheckSpacing(value) }.padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppRadio(selected = vm.checkSpacingPreset == value, onClick = { vm.chooseCheckSpacing(value) })
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    if (vm.checkSpacingPreset == 3) {
                        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp)) {
                            Text("Интервал: ${vm.checkSpacingCustom} dp (от 1 до 20)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = vm.checkSpacingCustom.toFloat(),
                                onValueChange = { vm.chooseCheckSpacingCustom(it.toInt()) },
                                valueRange = 1f..20f,
                            )
                        }
                    }
                    SettingsTitle("Иконки папок и заметок")
                    Text(
                        "Иконки взяты из готового набора: папки, папка открытая, заметка с текстом, с фото и со списком.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.chooseIconSync(!vm.iconSyncedWithButtons) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Как у кнопок", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Иконки повторяют стиль кнопок",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AppSwitch(checked = vm.iconSyncedWithButtons, onCheckedChange = vm::chooseIconSync)
                    }
                    if (!vm.iconSyncedWithButtons) {
                        BUTTON_SKINS.forEachIndexed { style, label ->
                            Column(Modifier.fillMaxWidth().clickable { vm.chooseIconStyle(style) }.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AppRadio(selected = vm.iconStyle == style, onClick = { vm.chooseIconStyle(style) })
                                    Text(label, modifier = Modifier.padding(start = 8.dp))
                                }
                                IconSkinPreview(style, Modifier.padding(start = 4.dp, top = 2.dp, bottom = 4.dp))
                            }
                        }
                    }

                    SettingsTitle("Кнопки")
                    BUTTON_SKINS.forEachIndexed { style, label ->
                        Column(Modifier.fillMaxWidth().clickable { vm.chooseButtonStyle(style) }.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppRadio(selected = vm.buttonStyle == style, onClick = { vm.chooseButtonStyle(style) })
                                Text(label, modifier = Modifier.padding(start = 8.dp))
                            }
                            SkinPreview(style, Modifier.padding(start = 4.dp, top = 2.dp, bottom = 4.dp))
                        }
                    }
                        }
                        "advanced" -> {
                    SettingsTitle("Анимация")
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.updateAnimations(!vm.animationsEnabled) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Анимация", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Плавное появление списков и отклик на нажатие",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AppSwitch(checked = vm.animationsEnabled, onCheckedChange = vm::updateAnimations)
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    SettingsTitle("Создание папок")
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CompositionLocalProvider(LocalButtonStyle provides vm.buttonStyle) {
                                    StripButton(Icons.Filled.CreateNewFolder, "Создать папку", onClick = {})
                                }
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    Text("Кнопкой создавать вложенную папку", style = MaterialTheme.typography.titleMedium)
                                    Text("Долгое нажатие выполняет обратное действие", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                AppSwitch(checked = vm.folderButtonCreatesNested, onCheckedChange = vm::updateFolderButtonCreationMode)
                            }
                        }
                    }
                    SettingsTitle("Тактильный отклик")
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.updateLongPressVibration(!vm.longPressVibrationEnabled) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                            Text("Вибрация при долгом нажатии", style = MaterialTheme.typography.titleMedium)
                            Text("Короткий отклик на кнопках «+» и создания папки", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppSwitch(checked = vm.longPressVibrationEnabled, onCheckedChange = vm::updateLongPressVibration)
                    }
                        }
                        "security" -> {
                    SettingsTitle("Безопасность")
                    var pwDialog by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clickable { pwDialog = true }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Защита паролем", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (vm.noPassword) "Выключена: приложение открывается сразу" else "Включена: пароль при входе и автоблокировка",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AppSwitch(checked = !vm.noPassword, onCheckedChange = { pwDialog = true })
                    }
                    if (pwDialog) PasswordToggleDialog(vm) { pwDialog = false }
                    if (vm.noPassword) {
                        Text("Вход по отпечатку доступен, когда включён пароль.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    } else if (vm.biometricAvailable()) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { if (vm.biometricEnabled) vm.disableBiometric() else onBioOn() }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                                Text("Вход по отпечатку", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Открывать базу отпечатком вместо пароля",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AppSwitch(
                                checked = vm.biometricEnabled,
                                onCheckedChange = { if (it) onBioOn() else vm.disableBiometric() },
                            )
                        }
                    } else {
                        Text(
                            "Отпечаток на этом устройстве недоступен.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                        }
                        "data" -> {
                    SettingsTitle("Данные")
                    SettingsAction(Icons.Filled.Backup, "Резервные копии…", "Расписание, папка (Google Диск), восстановление", onBackup)
                    SettingsAction(Icons.Filled.FileUpload, "Импорт из .mtnt", "Загрузить базу MyTreeNotes в корень", onImport)
                    SettingsAction(Icons.Filled.FactCheck, "Проверка показаний…", "Найти ошибки в пробеге и других показаниях", onCheck)
                        }
                        "icon" -> IconSettingsSection()
                        "lists" -> FieldListsSection(vm)
                        "modules" -> ModulesSection(vm)
                        "budget" -> BudgetSettingsSection(vm)
                        "health" -> HealthSettingsSection(vm)
                        "util" -> UtilSettingsSection(vm)
                        "auto" -> AutoSettingsSection(vm)
                        "wallpaper" -> WallpaperSettingsSection(vm)
                        "help" -> HelpIndexSection(vm)
                        "day" -> AutoDaySettingsSection(vm)
                        "giga" -> VoiceSettingsSection(vm)
                        "route" -> RouteSettingsSection()
                        "about" -> {
                            Text(
                                "МоиЗаметки" + if (version.isNotEmpty()) " · версия $version" else "",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                            Text(
                                "Записная книжка с шифрованием, шаблонами, переменными и напоминаниями. Все данные хранятся только на вашем телефоне.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            val aboutCtx = LocalContext.current
                            val diag = remember(aboutCtx) {
                                val um = aboutCtx.getSystemService(android.os.UserManager::class.java)
                                val first = try { aboutCtx.packageManager.getPackageInfo(aboutCtx.packageName, 0).firstInstallTime } catch (_: Exception) { 0L }
                                "Профиль: " + (if (um?.isManagedProfile == true) "рабочий" else "основной или другой") + " (пользователь " + (android.os.Process.myUid() / 100000) + ")\n" +
                                    "Папка данных: " + aboutCtx.dataDir.path + "\n" +
                                    "Установлено: " + java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(first))
                            }
                            Text(
                                "Где хранятся данные этой копии приложения:\n$diag",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            SettingsAction(Icons.Filled.Info, "Связь с автором", "Telegram: @Stasoft") {
                                runCatching {
                                    aboutCtx.startActivity(
                                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/Stasoft"))
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTitle(text: String) {
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun SettingsAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}
