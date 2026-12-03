package ru.stasoft.mynotes.data

data class LockRow(val id: Long, val parentId: Long?, val locked: Boolean)

/**
 * Скрытые записи: сама защищена (и не открыта в этом сеансе) или лежит внутри такой папки.
 * [unlocked] — id защищённых записей, которые уже подтверждены отпечатком.
 */
fun hiddenIds(rows: List<LockRow>, unlocked: Set<Long>): Set<Long> {
    if (rows.none { it.locked }) return emptySet()
    val byId = rows.associateBy { it.id }
    val memo = HashMap<Long, Boolean>()
    fun hidden(r: LockRow): Boolean = memo.getOrPut(r.id) {
        (r.locked && r.id !in unlocked) || (r.parentId?.let { byId[it] }?.let { hidden(it) } == true)
    }
    return rows.filter { hidden(it) }.map { it.id }.toSet()
}

/** Защищённые записи на пути от корня до [id] включительно (их нужно подтвердить, чтобы открыть [id]). */
fun lockedChain(rows: List<LockRow>, id: Long): List<Long> {
    val byId = rows.associateBy { it.id }
    val out = ArrayList<Long>()
    var cur: LockRow? = byId[id]
    var guard = 0
    while (cur != null && guard++ < 1000) {
        if (cur.locked) out += cur.id
        cur = cur.parentId?.let { byId[it] }
    }
    return out
}
