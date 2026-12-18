package ru.course.todos

import android.app.Application
import androidx.room.Room
import ru.course.todos.data.*
import timber.log.Timber
import java.util.UUID

class TodoApp : Application() {
    lateinit var graph: AppGraph; private set
    override fun onCreate() {
        super.onCreate(); Timber.plant(Timber.DebugTree()); graph = AppGraph(this)
    }
}

class AppGraph(app: Application) {
    private val prefs = app.getSharedPreferences("settings", 0)
    fun token() = prefs.getString("token", "").orEmpty()
    fun setToken(value: String) {
        prefs.edit().putString("token", value.trim()).apply()
    }

    private val device = prefs.getString("device", null) ?: UUID.randomUUID().toString()
        .also { prefs.edit().putString("device", it).apply() }
    private val db =
        Room.databaseBuilder(app, TodoDatabase::class.java, "todos.db").addMigrations(MIGRATION_1_2)
            .build()
    val repository: TodoRepository = TodoRepositoryImpl(db, createApi(::token), ::token, device)
}
