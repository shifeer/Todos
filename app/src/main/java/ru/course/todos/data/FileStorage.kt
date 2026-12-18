package ru.course.todos.data

import java.io.File
import org.json.JSONArray
import ru.course.todos.model.*
import timber.log.Timber

class FileStorage(private val file: File) {
    private val items = linkedMapOf<String, TodoItem>()
    val todos: List<TodoItem> get() = items.values.toList()
    fun add(item: TodoItem) {
        items[item.uid] = item; Timber.d("Saved %s", item.uid)
    }

    fun delete(uid: String) {
        items.remove(uid); Timber.d("Deleted %s", uid)
    }

    fun save() {
        file.writeText(JSONArray().apply { todos.forEach { put(it.json) } }.toString())
    }

    fun load() {
        if (!file.exists()) return;
        val array =
            JSONArray(file.readText()); items.clear(); for (i in 0 until array.length()) array.optJSONObject(
            i
        )?.let { TodoItem.parse(it) }?.let { add(it) }
    }
}
