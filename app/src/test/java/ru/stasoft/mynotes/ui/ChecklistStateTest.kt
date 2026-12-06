package ru.stasoft.mynotes.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistStateTest {
    @Test
    fun literalRedPrefixRemainsVisibleAsText() {
        val state = ChecklistState("[red] обычный текст")
        val item = state.items.single()

        assertEquals("[red] обычный текст", item.text)
        assertFalse(item.red)
        assertEquals("[red] обычный текст", state.serialized)
    }

    @Test
    fun redStateSurvivesSerializationWithoutChangingText() {
        val state = ChecklistState("важный пункт")
        state.items.single().red = true

        val restored = ChecklistState(state.serialized)

        assertEquals("важный пункт", restored.items.single().text)
        assertTrue(restored.items.single().red)
    }

    @Test
    fun addAfterCreatesItemAndAssignsFocus() {
        val state = ChecklistState("первый")
        val added = state.addAfter(0)

        assertEquals(2, state.items.size)
        assertEquals(added.id, state.focusId)
        assertEquals(1, state.items.indexOf(added))
    }
}
