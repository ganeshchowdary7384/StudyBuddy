package com.example.studybuddy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studybuddy.ui.theme.StudyBuddyTheme
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyBuddyTheme {
                HomeScreen()
            }
        }
    }
}

// --------- Simple models ---------

data class Task(
    val id: Int,
    val title: String,
    val module: String,
    val dueLabel: String,           // e.g. "Today · 23:59"
    val category: TaskCategory,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isCompleted: Boolean = false
)

enum class TaskCategory {
    TODAY, THIS_WEEK, OVERDUE
}

enum class TaskPriority {
    LOW, MEDIUM, HIGH
}

// --------- UI ---------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val currentUser = auth.currentUser

    val userName = currentUser?.displayName
        ?: currentUser?.email?.substringBefore("@")
        ?: "Student"

    // Example tasks (in-memory)
    var tasks by remember {
        mutableStateOf(
            listOf(
                Task(
                    id = 1,
                    title = "Finish mobile dev coursework",
                    module = "CIS4034",
                    dueLabel = "Today · 23:59",
                    category = TaskCategory.TODAY,
                    priority = TaskPriority.HIGH
                ),
                Task(
                    id = 2,
                    title = "Read chapter 3 – Data Structures",
                    module = "CS101",
                    dueLabel = "Thu · 18:00",
                    category = TaskCategory.THIS_WEEK,
                    priority = TaskPriority.MEDIUM
                ),
                Task(
                    id = 3,
                    title = "Submit math assignment",
                    module = "MATH201",
                    dueLabel = "Yesterday · 17:00",
                    category = TaskCategory.OVERDUE,
                    priority = TaskPriority.HIGH
                )
            )
        )
    }

    // Quick-add fields
    var quickTitle by remember { mutableStateOf("") }
    var quickModule by remember { mutableStateOf("") }
    var quickCategory by remember { mutableStateOf(TaskCategory.TODAY) }

    val totalTasks = tasks.size
    val todayCount = tasks.count { it.category == TaskCategory.TODAY }
    val overdueCount = tasks.count { it.category == TaskCategory.OVERDUE }

    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFFC1CC),
            Color(0xFFF8BBD0),
            Color(0xFFF48FB1)
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Hi, $userName 👋",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Here’s your study dashboard",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            auth.signOut()
                            context.startActivity(Intent(context, LoginActivity::class.java))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign out"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SummaryRow(
                        totalTasks = totalTasks,
                        todayCount = todayCount,
                        overdueCount = overdueCount
                    )
                }

                item {
                    QuickAddCard(
                        title = quickTitle,
                        onTitleChange = { quickTitle = it },
                        module = quickModule,
                        onModuleChange = { quickModule = it },
                        category = quickCategory,
                        onCategoryChange = { quickCategory = it },
                        onAddTask = {
                            if (quickTitle.isNotBlank()) {
                                val newId = (tasks.maxOfOrNull { t -> t.id } ?: 0) + 1
                                val newTask = Task(
                                    id = newId,
                                    title = quickTitle.trim(),
                                    module = quickModule.ifBlank { "General" },
                                    dueLabel = when (quickCategory) {
                                        TaskCategory.TODAY -> "Today"
                                        TaskCategory.THIS_WEEK -> "This week"
                                        TaskCategory.OVERDUE -> "Overdue"
                                    },
                                    category = quickCategory
                                )
                                tasks = tasks + newTask
                                quickTitle = ""
                                quickModule = ""
                            }
                        }
                    )
                }

                // Today
                val todayTasks = tasks.filter { it.category == TaskCategory.TODAY }
                if (todayTasks.isNotEmpty()) {
                    item { SectionHeader("Today") }
                    items(todayTasks, key = { it.id }) { task ->
                        TaskCard(task = task)
                    }
                }

                // This week
                val weekTasks = tasks.filter { it.category == TaskCategory.THIS_WEEK }
                if (weekTasks.isNotEmpty()) {
                    item { SectionHeader("This Week") }
                    items(weekTasks, key = { it.id }) { task ->
                        TaskCard(task = task)
                    }
                }

                // Overdue
                val overdueTasksList = tasks.filter { it.category == TaskCategory.OVERDUE }
                if (overdueTasksList.isNotEmpty()) {
                    item { SectionHeader("Overdue", highlight = true) }
                    items(overdueTasksList, key = { it.id }) { task ->
                        TaskCard(task = task, overdue = true)
                    }
                }

                if (tasks.isEmpty()) {
                    item {
                        Text(
                            text = "No tasks yet. Use the quick add box to create your first task!",
                            fontSize = 14.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryRow(
    totalTasks: Int,
    todayCount: Int,
    overdueCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            title = "All tasks",
            value = totalTasks.toString(),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            title = "Today",
            value = todayCount.toString(),
            modifier = Modifier.weight(1f)
        )
        SummaryCard(
            title = "Overdue",
            value = overdueCount.toString(),
            highlight = overdueCount > 0,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = if (highlight) Color(0xFFFFEBEE) else Color.White
    val valueColor = if (highlight) Color(0xFFD32F2F) else Color(0xFF283593)

    Card(
        modifier = modifier.height(90.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.Gray
            )
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
fun QuickAddCard(
    title: String,
    onTitleChange: (String) -> Unit,
    module: String,
    onModuleChange: (String) -> Unit,
    category: TaskCategory,
    onCategoryChange: (TaskCategory) -> Unit,
    onAddTask: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = "Quick add",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Task title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = module,
                onValueChange = onModuleChange,
                label = { Text("Module (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = category == TaskCategory.TODAY,
                    onClick = { onCategoryChange(TaskCategory.TODAY) },
                    label = { Text("Today") }
                )
                FilterChip(
                    selected = category == TaskCategory.THIS_WEEK,
                    onClick = { onCategoryChange(TaskCategory.THIS_WEEK) },
                    label = { Text("This week") }
                )
                FilterChip(
                    selected = category == TaskCategory.OVERDUE,
                    onClick = { onCategoryChange(TaskCategory.OVERDUE) },
                    label = { Text("Overdue") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onAddTask,
                modifier = Modifier
                    .align(Alignment.End)
                    .height(40.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add task")
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, highlight: Boolean = false) {
    Text(
        text = title,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = if (highlight) Color(0xFFD32F2F) else Color.White,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
    )
}

@Composable
fun TaskCard(task: Task, overdue: Boolean = false) {
    val borderColor = when {
        overdue -> Color(0xFFD32F2F)
        task.priority == TaskPriority.HIGH -> Color(0xFFFFA000)
        else -> Color(0xFFE0E0E0)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = task.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF212121)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = task.module,
                fontSize = 13.sp,
                color = Color(0xFF5E35B1)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = task.dueLabel,
                fontSize = 12.sp,
                color = if (overdue) Color(0xFFD32F2F) else Color.Gray
            )
        }
    }
}
