package ru.course.todos.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.todos.model.*
import org.json.JSONObject
import com.google.gson.JsonParser
import retrofit2.HttpException

interface TodoRepository {
    fun observeTodos(): Flow<List<TodoItem>>
    suspend fun getTodo(uid: String): TodoItem?
    suspend fun save(item: TodoItem)
    suspend fun delete(uid: String)
    suspend fun refreshFromBackend()
}

class TodoRepositoryImpl(
    private val db: TodoDatabase,
    private val api: TodoApi,
    private val token: () -> String,
    private val deviceId: String
) : TodoRepository {
    private val dao = db.dao();
    private val mutex = Mutex()
    override fun observeTodos() = dao.observe().map { list -> list.map { it.domain() } }
    override suspend fun getTodo(uid: String) = dao.get(uid)?.domain()
    override suspend fun save(item: TodoItem) {
        mutex.withLock {
            db.withTransaction {
                dao.save(item.entity()); dao.enqueue(
                Pending(
                    uid = item.uid,
                    payload = item.json.toString()
                )
            )
            }
        }
    }

    override suspend fun delete(uid: String) {
        mutex.withLock {
            db.withTransaction {
                dao.delete(uid); dao.enqueue(
                Pending(
                    uid = uid,
                    payload = null
                )
            )
            }
        }
    }

    override suspend fun refreshFromBackend() {
        mutex.withLock {
            if (token().isBlank()) return@withLock
            for (op in dao.pending()) {
                var attempt = 0
                while (true) {
                    val remote = api.getAll();
                    val old = remote.objects.find { it.id == op.uid }
                    try {
                        if (op.payload == null) {
                            if (old != null) api.delete(op.uid, remote.revision)
                        } else {
                            val now = System.currentTimeMillis() / 1000;
                            val obj = StorageObject(
                                op.uid,
                                JsonParser.parseString(op.payload),
                                old?.createdAt ?: now,
                                now,
                                deviceId
                            ); if (old == null) api.create(
                                remote.revision,
                                obj
                            ) else api.update(op.uid, remote.revision, obj)
                        }
                        dao.ack(op.seq); break
                    } catch (e: HttpException) {
                        if (e.code() != 400 || ++attempt >= 3) throw e
                    }
                }
            }
            val remote = api.getAll().objects.mapNotNull { obj ->
                runCatching {
                    TodoItem.parse(JSONObject(obj.payload.toString()))?.copy(uid = obj.id)?.entity()
                }.getOrNull()
            }
            db.withTransaction { dao.clear(); dao.saveAll(remote) }
        }
    }
}
