package ru.course.todos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ru.course.todos.data.TodoRepository
import ru.course.todos.model.TodoItem

data class TodoState(
    val items: List<TodoItem> = emptyList(),
    val loading: Boolean = true,
    val syncing: Boolean = false,
    val hideDone: Boolean = false
)

sealed interface TodoAction {
    data class Loaded(val items: List<TodoItem>) : TodoAction
    data class Save(val item: TodoItem) : TodoAction
    data class Delete(val uid: String) : TodoAction
    data class Busy(val value: Boolean) : TodoAction
    data class Error(val message: String) : TodoAction
    data object Filter : TodoAction
    data object Refresh : TodoAction
}

fun reduce(state: TodoState, action: TodoAction): TodoState = when (action) {
    is TodoAction.Loaded -> state.copy(items = action.items, loading = false)
    is TodoAction.Busy -> state.copy(syncing = action.value)
    is TodoAction.Error -> state.copy(loading = false, syncing = false)
    TodoAction.Filter -> state.copy(hideDone = !state.hideDone)
    is TodoAction.Save, is TodoAction.Delete, TodoAction.Refresh -> state
}

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    private val mutable = MutableStateFlow(TodoState())
    val state = mutable.asStateFlow()
    private val messages =
        kotlinx.coroutines.channels.Channel<String>(kotlinx.coroutines.channels.Channel.BUFFERED)
    val events = messages.receiveAsFlow()
    private var syncJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeTodos()
                .catch { dispatch(TodoAction.Error(it.message ?: "Ошибка базы")) }
                .collect { dispatch(TodoAction.Loaded(it)) }
        }; dispatch(TodoAction.Refresh)
    }

    fun dispatch(action: TodoAction) {
        mutable.update { reduce(it, action) }
        when (action) {
            is TodoAction.Save -> viewModelScope.launch {
                safely {
                    repository.save(action.item); dispatch(
                    TodoAction.Refresh
                )
                }
            }

            is TodoAction.Delete -> viewModelScope.launch {
                safely {
                    repository.delete(action.uid); dispatch(
                    TodoAction.Refresh
                )
                }
            }

            TodoAction.Refresh -> {
                syncJob?.cancel(); syncJob = viewModelScope.launch {
                    dispatch(TodoAction.Busy(true)); try {
                    safely { repository.refreshFromBackend() }
                } finally {
                    dispatch(TodoAction.Busy(false))
                }
                }
            }

            is TodoAction.Error -> {
                messages.trySend(action.message)
            }

            is TodoAction.Loaded, is TodoAction.Busy, TodoAction.Filter -> Unit
        }
    }

    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dispatch(TodoAction.Error("Ошибка: ${e.message ?: "нет соединения"}"))
        }
    }
}
