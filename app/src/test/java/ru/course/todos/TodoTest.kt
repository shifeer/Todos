package ru.course.todos

import org.junit.Test
import org.junit.Assert.*
import ru.course.todos.model.*
import ru.course.todos.ui.*

class TodoTest {
    @Test
    fun jsonRoundTrip() {
        val item =
            TodoItem(text = "Test", importance = Importance.HIGH, deadline = 1234L); assertEquals(
            item,
            TodoItem.parse(item.json)
        )
    }

    @Test
    fun defaultsOmitted() {
        val item = TodoItem(text = "Test"); assertFalse(item.json.has("color")); assertFalse(
            item.json.has(
                "importance"
            )
        )
    }

    @Test
    fun reducer() {
        val item = TodoItem(text = "Test");
        val state = reduce(TodoState(), TodoAction.Loaded(listOf(item))); assertEquals(
            listOf(item),
            state.items
        ); assertFalse(state.loading); assertTrue(reduce(state, TodoAction.Filter).hideDone)
    }
}
