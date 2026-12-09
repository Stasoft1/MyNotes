package ru.stasoft.mynotes.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.stasoft.mynotes.ui.ChecklistState

class MtntImporterTest {
    @Test
    fun detectsChecklistFlagWithoutRequiringExactFlagValue() {
        assertTrue(MtntImporter.isChecklist(2048))
        assertTrue(MtntImporter.isChecklist(2048 or 16))
        assertFalse(MtntImporter.isChecklist(16))
    }

    @Test
    fun convertsAllFourMyTreeNotesChecklistMarkers() {
        val source = "[+]Кирпичи\n{-}Доски\n{+}Мышь\n[-]Кот\n[-]Бетон"
        val converted = MtntImporter.normalizeChecklistBody(source)

        assertEquals(
            "[x] Кирпичи\n\u2063Доски\n[x] \u2063Мышь\nКот\nБетон",
            converted,
        )
        val state = ChecklistState(converted)
        assertEquals(listOf("Кирпичи", "Доски", "Мышь", "Кот", "Бетон"), state.items.map { it.text })
        assertEquals(listOf(true, false, true, false, false), state.items.map { it.checked })
        assertEquals(listOf(false, true, true, false, false), state.items.map { it.red })
    }

    @Test
    fun leavesOrdinaryTextUntouched() {
        val source = "Обычная строка\n[red] не маркер"
        assertEquals(source, MtntImporter.normalizeChecklistBody(source))
    }
}
