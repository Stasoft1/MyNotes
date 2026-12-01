package ru.stasoft.mynotes.data

/** Строка для расчёта «списка дел» (только нужные поля). */
data class TodoRow(val id: Long, val parentId: Long?, val isFolder: Boolean, val todoList: Boolean, val done: Boolean)

/**
 * Как рисовать запись в дереве.
 * [box] — показывать галку (запись лежит на первом уровне папки-списка); [auto] — галка вычисляется (папка-список), нажимать нельзя;
 * [done]/[total] — счётчик у папки-списка.
 */
data class TodoMark(val box: Boolean, val checked: Boolean, val auto: Boolean, val done: Int, val total: Int)

/**
 * Правила: у папки с флагом «заметки как список дел» пунктами считаются все записи её первого уровня (заметки и подпапки).
 * Заметка и обычная подпапка — по собственной галке; подпапка, тоже являющаяся списком, — «сделана», когда сделано всё внутри неё.
 * Пустая папка-список не считается сделанной.
 */
fun computeTodo(rows: List<TodoRow>): Map<Long, TodoMark> {
    val byId = rows.associateBy { it.id }
    val kids = rows.groupBy { it.parentId }
    val memo = HashMap<Long, Boolean>()
    fun isDone(r: TodoRow): Boolean = memo.getOrPut(r.id) {
        if (r.isFolder && r.todoList) {
            val k = kids[r.id].orEmpty()
            k.isNotEmpty() && k.all { isDone(it) }
        } else r.done
    }
    val out = HashMap<Long, TodoMark>()
    for (r in rows) {
        val inList = r.parentId?.let { byId[it]?.todoList } == true
        val list = r.isFolder && r.todoList
        if (!inList && !list) continue
        val k = if (list) kids[r.id].orEmpty() else emptyList()
        out[r.id] = TodoMark(inList, isDone(r), list, k.count { isDone(it) }, k.size)
    }
    return out
}
