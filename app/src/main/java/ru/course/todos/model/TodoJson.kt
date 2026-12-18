package ru.course.todos.model

import org.json.JSONObject

val TodoItem.json: JSONObject
    get() = JSONObject().apply {
        put("uid", uid); put("text", text); put("isDone", isDone)
        if (importance != Importance.NORMAL) put("importance", importance.name)
        if (color != -1) put("color", color)
        deadline?.let { put("deadline", it) }
    }

fun TodoItem.Companion.parse(json: JSONObject): TodoItem? = runCatching {
    val text = json.getString("text"); require(text.isNotBlank())
    TodoItem(
        uid = json.getString("uid"),
        text = text,
        importance = Importance.valueOf(json.optString("importance", "NORMAL")),
        color = json.optInt("color", -1),
        deadline = if (json.isNull("deadline")) null else json.getLong("deadline"),
        isDone = json.optBoolean("isDone")
    )
}.getOrNull()
