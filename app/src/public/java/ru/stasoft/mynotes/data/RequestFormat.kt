package ru.stasoft.mynotes.data

/** Заглушка редакции без дополнительных инструментов разбора текста. */
class Converted(val title: String, val body: String)

const val REQUEST_MODULE_ID = ""
const val REQUEST_MENU_TITLE = ""
const val REQUEST_DONE_TEXT = ""
const val REQUEST_NOT_TEXT = ""
val REQUEST_TEMPLATE_PREFIXES: List<String> = emptyList()

fun looksLikeRequest(text: String): Boolean = false

fun convertRequest(rawIn: String, skeleton: List<String>?): Converted? = null
