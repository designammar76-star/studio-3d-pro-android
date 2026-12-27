package com.studio3dpro.nativepoc

/**
 * One committed transform change from a stable prior edit state to a new edit state.
 * It intentionally stores only serializable editor values, never engine/entity handles.
 */
data class TransformChange(
    val before: TransformEdit,
    val after: TransformEdit
)

data class TransformHistoryTransition(
    val history: TransformHistory,
    val edit: TransformEdit
)

/**
 * Bounded undo/redo history for the currently selected entity.
 * A new edit clears the redo branch; selecting another entity creates a fresh history.
 */
data class TransformHistory(
    private val undoStack: List<TransformChange> = emptyList(),
    private val redoStack: List<TransformChange> = emptyList()
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun record(before: TransformEdit, after: TransformEdit): TransformHistory {
        if (before == after) return this
        val nextUndo = (undoStack + TransformChange(before, after)).takeLast(MAX_HISTORY)
        return copy(undoStack = nextUndo, redoStack = emptyList())
    }

    fun undo(): TransformHistoryTransition? {
        val change = undoStack.lastOrNull() ?: return null
        return TransformHistoryTransition(
            history = copy(
                undoStack = undoStack.dropLast(1),
                redoStack = redoStack + change
            ),
            edit = change.before
        )
    }

    fun redo(): TransformHistoryTransition? {
        val change = redoStack.lastOrNull() ?: return null
        return TransformHistoryTransition(
            history = copy(
                undoStack = (undoStack + change).takeLast(MAX_HISTORY),
                redoStack = redoStack.dropLast(1)
            ),
            edit = change.after
        )
    }

    companion object {
        const val MAX_HISTORY = 100
    }
}
