package ru.stasoft.mynotes.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Плотность строк списка: 0 — самые маленькие отступы, 1 — чуть больше, 2 — как раньше.
 * Значение задаётся в настройках («Внешний вид» → «Размер строк»).
 */
val LocalRowDensity = compositionLocalOf { 2 }

/**
 * Интервал между строками списка задач в заметке, в dp (1..20).
 * Своя настройка: «Внешний вид» → «Список задач». Не зависит от «Размера строк».
 */
val LocalCheckSpacing = compositionLocalOf { 10 }

/** Отступ слева и справа у строки списка. */
@Composable
internal fun rowHPad(): Dp = when (LocalRowDensity.current) {
    0 -> 8.dp
    1 -> 12.dp
    else -> 16.dp
}

/** Отступ сверху и снизу у строки списка. */
@Composable
internal fun rowVPad(): Dp = when (LocalRowDensity.current) {
    0 -> 2.dp
    1 -> 6.dp
    else -> 12.dp
}
