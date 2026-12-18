@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package ru.course.todos.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import androidx.navigation.NavType
import androidx.navigation.navArgument
import ru.course.todos.model.*
import java.text.DateFormat
import java.util.*

@Composable
fun TodoNavigation(vm: TodoViewModel, token: () -> String, setToken: (String) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle();
    val nav = rememberNavController();
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.events.collect { snack.showSnackbar(it) } }
    NavHost(navController = nav, startDestination = "list") {
        composable("list") {
            TodoListScreen(
                state,
                snack,
                vm::dispatch,
                { nav.navigate("edit/$it") { launchSingleTop = true } },
                token,
                setToken
            )
        }
        composable(
            "edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id").orEmpty();
            val item = state.items.find { it.uid == id }
            if (id == "new" || item != null) EditScreen(
                item,
                { vm.dispatch(TodoAction.Save(it)); nav.popBackStack() },
                { nav.popBackStack() },
                { vm.dispatch(TodoAction.Delete(it)); nav.popBackStack() })
            else Scaffold { padding ->
                Column(
                    Modifier
                     .padding(padding)
                     .padding(16.dp)
                ) {
                    Text(if (state.loading) "Загрузка…" else "Задача не найдена"); TextButton(
                    onClick = { nav.popBackStack() }) {
                    Text(
                        "Назад"
                    )
                }
                }
            }
        }
    }
}

@Composable
fun TodoListScreen(
    state: TodoState,
    snack: SnackbarHostState,
    dispatch: (TodoAction) -> Unit,
    edit: (String) -> Unit,
    token: () -> String,
    setToken: (String) -> Unit
) {
    var settings by rememberSaveable { mutableStateOf(false) };
    var input by rememberSaveable { mutableStateOf("") };
    var deletion by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text("Мои дела") },
                actions = {
                    TextButton(onClick = { dispatch(TodoAction.Refresh) }) { Text("Синхр.") }; TextButton(
                    onClick = { input = token(); settings = true }) { Text("Настройки") }
                })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { edit("new") }) {
                Text(
                    "+",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }) { padding ->
        Column(Modifier
         .padding(padding)
         .fillMaxSize()
         .padding(horizontal = 16.dp)) {
            Text(
                "Выполнено: ${state.items.count { it.isDone }} из ${state.items.size}",
                style = MaterialTheme.typography.titleMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(state.hideDone,
                    { dispatch(TodoAction.Filter) }); Text("Скрыть выполненные")
            }
            if (state.syncing || state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            val visible = state.items.filter { !state.hideDone || !it.isDone }
            if (visible.isEmpty() && !state.loading) Text(
                "Нет задач. Нажмите +, чтобы добавить.",
                Modifier.padding(top = 24.dp)
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                items(visible, key = { it.uid }) { item ->
                    val swipe = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) deletion = item.uid; false
                    })
                    SwipeToDismissBox(
                        state = swipe,
                        enableDismissFromStartToEnd = false,
                        backgroundContent = {
                            Box(
                                Modifier
                                 .fillMaxSize()
                                 .background(
                                  MaterialTheme.colorScheme.error,
                                  RoundedCornerShape(12.dp)
                                 )
                                 .padding(16.dp), contentAlignment = Alignment.CenterEnd
                            ) { Text("Delete", color = Color.White) }
                        }) {
                        TodoRow(item,
                            { edit(item.uid) },
                            { dispatch(TodoAction.Save(item.copy(isDone = it))) })
                    }
                }
            }
        }
    }
    if (settings) AlertDialog(
        onDismissRequest = { settings = false },
        title = { Text("Сервер курса") },
        text = {
            Column {
                Text("Введите Bearer-токен. Без него приложение работает локально."); OutlinedTextField(
                input,
                { input = it },
                label = { Text("Токен") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                setToken(input); settings = false; dispatch(TodoAction.Refresh)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = { settings = false }) { Text("Отмена") } })
    deletion?.let { id ->
        AlertDialog(
            onDismissRequest = { deletion = null },
            title = { Text("Удалить задачу?") },
            confirmButton = {
                TextButton(onClick = {
                    dispatch(TodoAction.Delete(id)); deletion = null
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deletion = null }) { Text("Отмена") } })
    }
}

@Composable
fun TodoRow(item: TodoItem, open: () -> Unit, toggle: (Boolean) -> Unit) {
    Card(
        Modifier
         .fillMaxWidth()
         .clickable(onClick = open),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isDone) Color(0xFFE4E5E8) else Color(item.color)
        )
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(item.isDone, toggle)
            Column(Modifier.weight(1f)) {
                Text(
                    item.text,
                    color = Color(0xFF20232B),
                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                ); Text(
                item.importance.label,
                color = if (item.importance == Importance.HIGH) Color(0xFFB3261E) else Color.DarkGray,
                style = MaterialTheme.typography.bodySmall
            ); item.deadline?.let {
                Text(
                    formatDate(it),
                    color = Color.DarkGray,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            }
        }
    }
}

private fun formatDate(value: Long) =
    DateFormat.getDateInstance(DateFormat.MEDIUM, Locale("ru")).format(Date(value))

@Composable
fun EditScreen(
    item: TodoItem?,
    save: (TodoItem) -> Unit,
    back: () -> Unit,
    delete: (String) -> Unit
) {
    val uid = rememberSaveable { item?.uid ?: UUID.randomUUID().toString() }
    var text by rememberSaveable { mutableStateOf(item?.text.orEmpty()) };
    var done by rememberSaveable { mutableStateOf(item?.isDone ?: false) };
    var importance by rememberSaveable {
        mutableStateOf(
            item?.importance?.name ?: Importance.NORMAL.name
        )
    };
    var color by rememberSaveable { mutableIntStateOf(item?.color ?: -1) };
    var deadline by rememberSaveable { mutableStateOf(item?.deadline) };
    var picker by rememberSaveable { mutableStateOf(false) };
    var custom by rememberSaveable { mutableIntStateOf(item?.color ?: -1) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (item == null) "Новое дело" else "Редактирование") },
            navigationIcon = { TextButton(onClick = back) { Text("Назад") } })
    }) { padding ->
        Box(
            Modifier
             .fillMaxSize()
             .padding(padding)
             .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier
                 .widthIn(max = 600.dp)
                 .fillMaxWidth()
                 .verticalScroll(rememberScrollState())
                 .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    text,
                    { text = it },
                    label = { Text("Описание задачи") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = if (done) Color.LightGray else Color(color),
                        focusedContainerColor = if (done) Color.LightGray else Color(color)
                    )
                )
                DeadlineField(deadline, { deadline = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(done,
                        { done = it }); Text("Дело выполнено")
                }
                Text("Важность", style = MaterialTheme.typography.titleMedium)
                Importance.entries.forEach { value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            importance == value.name,
                            { importance = value.name }); Text(value.label)
                    }
                }
                Text("Цвет задачи", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        -1,
                        0xFFFFD6D6.toInt(),
                        0xFFCDEBD8.toInt(),
                        0xFFD5E2FF.toInt(),
                        0xFFFFEDBA.toInt()
                    ).forEach { c -> ColorTile(c, color == c, { color = c }) }; Box(
                    Modifier
                     .size(40.dp)
                     .background(Color(custom))
                     .border(1.dp, Color.Black)
                     .combinedClickable(
                      onClick = { picker = true },
                      onLongClick = { picker = true }), contentAlignment = Alignment.Center
                ) { Text("🎨") }
                }
                Button(
                    onClick = {
                        save(
                            TodoItem(
                                uid,
                                text.trim(),
                                Importance.valueOf(importance),
                                color,
                                deadline,
                                done
                            )
                        )
                    },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сохранить") }
                if (item != null) TextButton(
                    onClick = { delete(uid) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Удалить задачу", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (picker) ColorPicker(custom, { custom = it; color = it; picker = false }, { picker = false })
}

@Composable
fun ColorTile(color: Int, selected: Boolean, click: () -> Unit) {
    Box(
        Modifier
         .size(40.dp)
         .background(Color(color))
         .border(1.dp, Color.Black)
         .clickable(onClick = click), contentAlignment = Alignment.Center
    ) { if (selected) Text("✓", color = Color.Black) }
}

@Composable
fun DeadlineField(deadline: Long?, change: (Long?) -> Unit) {
    val context = LocalContext.current; Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = {
                val cal = Calendar.getInstance(); deadline?.let {
                cal.timeInMillis = it
            }; DatePickerDialog(
                context,
                { _, y, m, d ->
                    val chosen = Calendar.getInstance(); chosen.clear(); chosen.set(
                    y,
                    m,
                    d
                ); change(chosen.timeInMillis)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
            }) {
            Text(
                deadline?.let(::formatDate) ?: "Выбрать дедлайн"
            )
        }; if (deadline != null) TextButton(
        onClick = { change(null) }) { Text("Сбросить") }
    }
}
