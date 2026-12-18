package ru.course.todos.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import ru.course.todos.model.*

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey val uid: String,
    val text: String,
    val importance: Int,
    val color: Int,
    val deadline: Long?,
    val isDone: Boolean
)

fun TodoEntity.domain() = TodoItem(
    uid,
    text,
    Importance.entries.getOrElse(importance) { Importance.NORMAL },
    color,
    deadline,
    isDone
)

fun TodoItem.entity() = TodoEntity(uid, text, importance.ordinal, color, deadline, isDone)

@Entity(tableName = "pending")
data class Pending(
    @PrimaryKey(autoGenerate = true) val seq: Long = 0,
    val uid: String,
    val payload: String?
)

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY isDone, rowid DESC")
    fun observe(): Flow<List<TodoEntity>>
    @Query("SELECT * FROM todos WHERE uid = :uid")
    suspend fun get(uid: String): TodoEntity?
    @Upsert
    suspend fun save(item: TodoEntity)
    @Upsert
    suspend fun saveAll(items: List<TodoEntity>)
    @Query("DELETE FROM todos WHERE uid = :uid")
    suspend fun delete(uid: String)
    @Query("DELETE FROM todos")
    suspend fun clear()
    @Insert
    suspend fun enqueue(item: Pending)
    @Query("SELECT * FROM pending ORDER BY seq")
    suspend fun pending(): List<Pending>
    @Query("DELETE FROM pending WHERE seq = :seq")
    suspend fun ack(seq: Long)
}

@Database(entities = [TodoEntity::class, Pending::class], version = 2, exportSchema = true)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun dao(): TodoDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE todos_new (uid TEXT NOT NULL PRIMARY KEY, text TEXT NOT NULL, importance INTEGER NOT NULL, color INTEGER NOT NULL, deadline INTEGER, isDone INTEGER NOT NULL)")
        db.execSQL("INSERT INTO todos_new SELECT uid,text,CASE importance WHEN 'LOW' THEN 0 WHEN 'HIGH' THEN 2 ELSE 1 END,color,deadline,isDone FROM todos")
        db.execSQL("DROP TABLE todos"); db.execSQL("ALTER TABLE todos_new RENAME TO todos")
        db.execSQL("CREATE TABLE IF NOT EXISTS pending (seq INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, uid TEXT NOT NULL, payload TEXT)")
    }
}
