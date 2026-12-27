package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransformHistoryTest {
    @Test
    fun recordingAnEditEnablesUndoAndClearsRedoBranch() {
        val first = TransformEdit(x = 1f)
        val second = TransformEdit(x = 2f)
        val initial = TransformHistory()
        val recorded = initial.record(TransformEdit(), first)
            .record(first, second)

        assertTrue(recorded.canUndo)
        assertFalse(recorded.canRedo)
        assertEquals(2, recorded.undoCount)
        assertEquals(0, recorded.redoCount)
    }

    @Test
    fun undoReturnsPreviousEditAndMakesChangeRedoable() {
        val before = TransformEdit(x = 1f)
        val after = TransformEdit(x = 2f)
        val history = TransformHistory().record(before, after)

        val transition = history.undo()!!
        assertEquals(before, transition.edit)
        assertFalse(transition.history.canUndo)
        assertTrue(transition.history.canRedo)
    }

    @Test
    fun redoRestoresTheRecordedEdit() {
        val before = TransformEdit(x = 1f)
        val after = TransformEdit(x = 2f, rotationZDegrees = 30f)
        val history = TransformHistory().record(before, after)
        val undone = history.undo()!!
        val redone = undone.history.redo()!!

        assertEquals(after, redone.edit)
        assertTrue(redone.history.canUndo)
        assertFalse(redone.history.canRedo)
    }

    @Test
    fun newEditAfterUndoClearsRedoHistory() {
        val first = TransformEdit(x = 1f)
        val second = TransformEdit(x = 2f)
        val third = TransformEdit(y = 3f)
        val history = TransformHistory()
            .record(TransformEdit(), first)
            .record(first, second)
            .undo()!!
            .history
            .record(first, third)

        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(2, history.undoCount)
    }

    @Test
    fun noOpEditsDoNotCreateHistoryEntries() {
        val history = TransformHistory().record(TransformEdit(), TransformEdit())
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun undoAndRedoOnEmptyStacksReturnNull() {
        val history = TransformHistory()
        assertNull(history.undo())
        assertNull(history.redo())
    }

    @Test
    fun historyIsBoundedToMaximumEntries() {
        var history = TransformHistory()
        var previous = TransformEdit()
        for (i in 1..TransformHistory.MAX_HISTORY + 25) {
            val next = TransformEdit(x = i.toFloat())
            history = history.record(previous, next)
            previous = next
        }
        assertEquals(TransformHistory.MAX_HISTORY, history.undoCount)
    }

    @Test
    fun selectionChangesCanDiscardHistoryByStartingFresh() {
        val previous = TransformHistory().record(TransformEdit(), TransformEdit(x = 5f))
        assertTrue(previous.canUndo)
        val forNewSelection = TransformHistory()
        assertFalse(forNewSelection.canUndo)
        assertFalse(forNewSelection.canRedo)
    }
}
