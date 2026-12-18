package ru.course.todos.model

import java.util.UUID

enum class Importance(val label: String) { LOW("Неважная"), NORMAL("Обычная"), HIGH("Важная") }
data class TodoItem(
    val uid: String = UUID.randomUUID().toString(),
    val text: String,
    val importance: Importance = Importance.NORMAL,
    val color: Int = -1,
    val deadline: Long? = null,
    val isDone: Boolean = false
) {
    companion object
}
