package com.example.project_android_dev_2026

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.project_android_dev_2026.ui.theme.Project_android_dev_2026Theme

// ─────────────────────────────────────────────────────────────────────────────
// Design Tokens
// ─────────────────────────────────────────────────────────────────────────────
private object DayFlowTheme {
    val BgDeep         = Color(0xFF0A0C12)
    val BgCard         = Color(0xFF141720)
    val BgCardAlt      = Color(0xFF1C2030)
    val OnSurface      = Color(0xFFE8EAF6)
    val OnSurfaceMuted = Color(0xFF8890A8)
    val Stroke         = Color(0xFF2E334A)
    val White          = Color(0xFFFFFFFF)
    val Accent         = Color(0xFF5C6BC0)
}

// ─────────────────────────────────────────────────────────────────────────────
// Importance Level
// ─────────────────────────────────────────────────────────────────────────────
enum class ImportanceLevel(
    val label     : String,
    val emoji     : String,
    val color     : Color,
    val onColor   : Color,
    val colorArgb : Int,
    val glow      : Color
) {
    VERY_VERY_IMPORTANT(
        label = "Critical",    emoji = "🔴",
        color = Color(0xFFE53935), onColor = Color.White,
        colorArgb = 0xFFE53935.toInt(), glow = Color(0x55E53935)
    ),
    VERY_IMPORTANT(
        label = "Urgent",      emoji = "🟠",
        color = Color(0xFFF4511E), onColor = Color.White,
        colorArgb = 0xFFF4511E.toInt(), glow = Color(0x55F4511E)
    ),
    IMPORTANT(
        label = "Important",   emoji = "🟡",
        color = Color(0xFFFFB300), onColor = Color(0xFF1A1200),
        colorArgb = 0xFFFFB300.toInt(), glow = Color(0x55FFB300)
    ),
    CAN_BE_DONE_LATER(
        label = "Can Wait",    emoji = "🟢",
        color = Color(0xFF2E7D32), onColor = Color.White,
        colorArgb = 0xFF2E7D32.toInt(), glow = Color(0x552E7D32)
    ),
    ANY_TIME(
        label = "Any Time",    emoji = "🔵",
        color = Color(0xFF1565C0), onColor = Color.White,
        colorArgb = 0xFF1565C0.toInt(), glow = Color(0x551565C0)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Navigation enum
// ─────────────────────────────────────────────────────────────────────────────
enum class Screen { TASKS, CALENDAR }

// ─────────────────────────────────────────────────────────────────────────────
// BroadcastReceiver
// ─────────────────────────────────────────────────────────────────────────────
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle  = intent.getStringExtra("task_title") ?: "Task Reminder"
        val colorArgb  = intent.getIntExtra("color_argb", 0xFF1565C0.toInt())
        val levelEmoji = intent.getStringExtra("level_emoji") ?: "🔔"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(colorArgb).setColorized(true)
            .setContentTitle("$levelEmoji $taskTitle")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).build()
        nm.notify(intent.getIntExtra("notif_id", 0), notification)
    }
}

const val CHANNEL_ID = "task_reminder_channel"

// ─────────────────────────────────────────────────────────────────────────────
// MainActivity
// ─────────────────────────────────────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        enableEdgeToEdge()
        setContent { Project_android_dev_2026Theme { PermissionGate { App() } } }
    }
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Task Reminders", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Notifies you when a task is due" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Permission Gate
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun PermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var permissionsDone by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, "Notifications disabled", Toast.LENGTH_LONG).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) { showAlarmDialog = true; return@rememberLauncherForActivityResult }
        }
        permissionsDone = true
    }
    LaunchedEffect(Unit) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val am = context.getSystemService(AlarmManager::class.java)
                if (!am.canScheduleExactAlarms()) showAlarmDialog = true else permissionsDone = true
            }
            else -> permissionsDone = true
        }
    }
    if (showAlarmDialog) {
        DarkAlertDialog("Allow Exact Alarms", "Enable 'Alarms & Reminders' for precise task notifications.",
            "Open Settings", "Skip",
            onConfirm = {
                showAlarmDialog = false; permissionsDone = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            },
            onDismiss = { showAlarmDialog = false; permissionsDone = true }
        )
    }
    if (permissionsDone) content()
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────
private val dateFmt  = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
private val timeFmt  = SimpleDateFormat("hh:mm a",     Locale.getDefault())
private val monthFmt = SimpleDateFormat("MMMM yyyy",   Locale.getDefault())

private fun toMidnight(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun formatHM(hour: Int, minute: Int): String =
    timeFmt.format(Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    }.time)

private fun buildTriggerCalendar(dateMillis: Long, hour: Int, minute: Int): Calendar =
    Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0);         set(Calendar.MILLISECOND, 0)
    }

private fun isTimeInFuture(dateMillis: Long, hour: Int, minute: Int): Boolean =
    buildTriggerCalendar(dateMillis, hour, minute).timeInMillis > System.currentTimeMillis()

private fun tasksForDay(dayMidnight: Long, tasks: List<Task>): List<Task> =
    tasks.filter { toMidnight(it.startDate) <= dayMidnight && dayMidnight <= toMidnight(it.endDate) }

private fun dominantLevel(dayTasks: List<Task>): ImportanceLevel? =
    dayTasks.minByOrNull { it.importanceLevel.ordinal }?.importanceLevel

// ─────────────────────────────────────────────────────────────────────────────
// Data Model
// ─────────────────────────────────────────────────────────────────────────────
data class Task(
    val title           : String,
    val note            : String,
    val startDate       : Long,
    val endDate         : Long,
    val hour            : Int,
    val minute          : Int,
    val fromHour        : Int,
    val fromMinute      : Int,
    val reminderCount   : Int,
    val importanceLevel : ImportanceLevel = ImportanceLevel.IMPORTANT
)

private fun notifId(task: Task, slot: Int): Int = (task.title.hashCode() and 0x00FFFFFF) * 100 + slot

// ─────────────────────────────────────────────────────────────────────────────
// Alarm Scheduling
// ─────────────────────────────────────────────────────────────────────────────
fun scheduleAlarm(context: Context, task: Task) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putExtra("task_title",  task.title); putExtra("notif_id",    notifId(task, 0))
        putExtra("color_argb",  task.importanceLevel.colorArgb)
        putExtra("level_emoji", task.importanceLevel.emoji)
    }
    val pi = PendingIntent.getBroadcast(context, notifId(task, 0), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val triggerAt = buildTriggerCalendar(task.startDate, task.hour, task.minute).timeInMillis
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        else am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        Toast.makeText(context, "⏰ Alarm set for ${formatHM(task.hour, task.minute)}", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) { Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show() }
}

fun scheduleReminderNotifications(context: Context, task: Task) {
    if (task.reminderCount <= 0) return
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val fromMins  = task.fromHour * 60 + task.fromMinute
    val alarmMins = task.hour * 60 + task.minute
    val totalMins = alarmMins - fromMins
    if (totalMins <= 0) { Toast.makeText(context, "From time must be before alarm time", Toast.LENGTH_SHORT).show(); return }
    val spacing = totalMins / (task.reminderCount + 1)
    val futureTriggers = (1..task.reminderCount).mapNotNull { i ->
        val min = fromMins + i * spacing
        val t = buildTriggerCalendar(task.startDate, min / 60, min % 60).timeInMillis
        if (t > System.currentTimeMillis()) t else null
    }
    val realTotal = futureTriggers.size
    futureTriggers.forEachIndexed { index, triggerAt ->
        val slot = index + 1; val id = notifId(task, slot)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("task_title", task.title); putExtra("notif_id", id)
            putExtra("reminder_num", slot);     putExtra("total_reminders", realTotal)
            putExtra("color_argb", task.importanceLevel.colorArgb)
            putExtra("level_emoji", task.importanceLevel.emoji)
        }
        val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            else am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (e: SecurityException) { Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show(); return }
    }
    val skipped = task.reminderCount - realTotal
    Toast.makeText(context, when { realTotal == 0 -> "All reminder times are in the past"; skipped > 0 -> "🔔 $realTotal reminders set ($skipped skipped)"; else -> "🔔 $realTotal reminders scheduled" }, Toast.LENGTH_LONG).show()
}

// ─────────────────────────────────────────────────────────────────────────────
// App root  —  tasks state lives here, shared by both screens
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun App() {
    var showSplash by remember { mutableStateOf(true) }
    var tasks      by remember { mutableStateOf(listOf<Task>()) }
    LaunchedEffect(Unit) { delay(2200); showSplash = false }
    AnimatedContent(
        targetState = showSplash,
        transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(400)) },
        label = "splash"
    ) { isSplash ->
        if (isSplash) SplashScreen()
        else          MainShell(tasks = tasks, onTasksChanged = { tasks = it })
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Shell — hosts bottom nav + content
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MainShell(tasks: List<Task>, onTasksChanged: (List<Task>) -> Unit) {
    var currentScreen by remember { mutableStateOf(Screen.TASKS) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(DayFlowTheme.BgDeep)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when (currentScreen) {
                    Screen.TASKS    -> TaskListScreen(tasks = tasks, onTasksChanged = onTasksChanged)
                    Screen.CALENDAR -> CalendarScreen(tasks = tasks)
                }
            }
            BottomNavBar(current = currentScreen, onSelect = { currentScreen = it }, onAdd = { showAddDialog = true })
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onSave    = { task -> onTasksChanged(tasks + task); showAddDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Bottom Navigation Bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun BottomNavBar(current: Screen, onSelect: (Screen) -> Unit, onAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DayFlowTheme.BgCard)
            .border(width = 1.dp, color = DayFlowTheme.Stroke, shape = RoundedCornerShape(0.dp))
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(Icons.Rounded.List, "Tasks", current == Screen.TASKS) { onSelect(Screen.TASKS) }

            // Center FAB
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF5C6BC0), Color(0xFF3949AB))))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Task", tint = Color.White, modifier = Modifier.size(26.dp))
            }

            NavItem(Icons.Rounded.DateRange, "Calendar", current == Screen.CALENDAR) { onSelect(Screen.CALENDAR) }
        }
    }
}

@Composable
private fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) DayFlowTheme.Accent else DayFlowTheme.OnSurfaceMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
            .padding(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = color, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        if (selected) {
            Spacer(Modifier.height(3.dp))
            Box(Modifier.size(4.dp).clip(CircleShape).background(DayFlowTheme.Accent))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Splash Screen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun SplashScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(animation = tween(1400, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "glow"
    )
    Box(modifier = Modifier.fillMaxSize().background(DayFlowTheme.BgDeep), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(260.dp).background(Brush.radialGradient(listOf(Color(0x331565C0), Color.Transparent)), CircleShape).blur(60.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DayFlow", color = DayFlowTheme.White, fontSize = 48.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
            Spacer(Modifier.height(8.dp))
            Text("Stay on top of everything", color = DayFlowTheme.OnSurfaceMuted, fontSize = 15.sp, letterSpacing = 0.5.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Filter Tab Row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FilterTabRow(selected: ImportanceLevel?, onSelect: (ImportanceLevel?) -> Unit) {
    val tabs: List<ImportanceLevel?> = listOf(null) + ImportanceLevel.entries
    LazyRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tabs) { level ->
            val isSelected = level == selected
            val accent     = level?.color ?: DayFlowTheme.Accent
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) accent else DayFlowTheme.BgCard)
                    .border(1.dp, if (isSelected) Color.Transparent else DayFlowTheme.Stroke, RoundedCornerShape(50))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(level) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (level == null) {
                        Text("All", color = if (isSelected) DayFlowTheme.White else DayFlowTheme.OnSurfaceMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
                    } else {
                        Text(level.emoji, fontSize = 14.sp)
                        if (isSelected) Text(level.label, color = level.onColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Task List Screen
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TaskListScreen(tasks: List<Task>, onTasksChanged: (List<Task>) -> Unit) {
    var selectedTask by remember { mutableStateOf<Task?>(null) }
    var activeFilter by remember { mutableStateOf<ImportanceLevel?>(null) }
    val filteredTasks = remember(tasks, activeFilter) {
        if (activeFilter == null) tasks else tasks.filter { it.importanceLevel == activeFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().background(DayFlowTheme.BgCard).statusBarsPadding().padding(horizontal = 20.dp, vertical = 20.dp)) {
            Column {
                Text("My Tasks", color = DayFlowTheme.White, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
                Text("${tasks.size} task${if (tasks.size != 1) "s" else ""} total", color = DayFlowTheme.OnSurfaceMuted, fontSize = 13.sp)
            }
        }
        FilterTabRow(selected = activeFilter, onSelect = { activeFilter = it })
        if (filteredTasks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📋", fontSize = 48.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(if (activeFilter == null) "No tasks yet" else "No ${activeFilter!!.label} tasks",
                        color = DayFlowTheme.OnSurfaceMuted, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    if (activeFilter == null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Tap + to add your first task", color = DayFlowTheme.OnSurfaceMuted, fontSize = 13.sp)
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp, top = 4.dp)) {
                items(filteredTasks) { task ->
                    TaskCard(task = task, onDelete = { onTasksChanged(tasks - task) }, onClick = { selectedTask = task })
                }
            }
        }
    }

    selectedTask?.let { task ->
        val level = task.importanceLevel
        AlertDialog(
            onDismissRequest = { selectedTask = null },
            containerColor = DayFlowTheme.BgCard, shape = RoundedCornerShape(20.dp),
            confirmButton = { TextButton(onClick = { selectedTask = null }) { Text("Close", color = DayFlowTheme.Accent, fontWeight = FontWeight.Bold) } },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(level.color))
                    Text(task.title, color = DayFlowTheme.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(level.color.copy(alpha = 0.18f))
                        .border(1.dp, level.color.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("${level.emoji}  ${level.label}", color = level.color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = DayFlowTheme.Stroke)
                    if (task.note.isNotEmpty()) DetailRow("📝", task.note)
                    DetailRow("📅", "${dateFmt.format(task.startDate)} → ${dateFmt.format(task.endDate)}")
                    DetailRow("🔔", "From ${formatHM(task.fromHour, task.fromMinute)}")
                    DetailRow("⏰", "Alarm at ${formatHM(task.hour, task.minute)}")
                    DetailRow("📳", "${task.reminderCount} notifications")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(icon: String, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(icon, fontSize = 14.sp)
        Text(text, color = DayFlowTheme.OnSurface, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Calendar Screen
// ─────────────────────────────────────────────────────────────────────────────
private val DAY_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@Composable
fun CalendarScreen(tasks: List<Task>) {
    var viewCal by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
        })
    }
    var selectedDayMillis by remember { mutableStateOf<Long?>(null) }
    val todayMidnight = remember { toMidnight(System.currentTimeMillis()) }

    LazyColumn(modifier = Modifier.fillMaxSize().background(DayFlowTheme.BgDeep)) {

        // ── Header ─────────────────────────────────────────────────────────
        item {
            Box(modifier = Modifier.fillMaxWidth().background(DayFlowTheme.BgCard).statusBarsPadding().padding(horizontal = 20.dp, vertical = 20.dp)) {
                Column {
                    Text("Calendar", color = DayFlowTheme.White, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
                    Text("Task overview by date", color = DayFlowTheme.OnSurfaceMuted, fontSize = 13.sp)
                }
            }
        }

        // ── Month Navigator ────────────────────────────────────────────────
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewCal = (viewCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) } }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Prev month", tint = DayFlowTheme.OnSurface, modifier = Modifier.size(22.dp))
                }
                Text(monthFmt.format(viewCal.time).replaceFirstChar { it.uppercase() },
                    color = DayFlowTheme.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { viewCal = (viewCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) } }) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = "Next month", tint = DayFlowTheme.OnSurface, modifier = Modifier.size(22.dp))
                }
            }
        }

        // ── Day-of-week headers ────────────────────────────────────────────
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DAY_HEADERS.forEach { day ->
                    Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        color = DayFlowTheme.OnSurfaceMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // ── Calendar Grid ──────────────────────────────────────────────────
        val daysInMonth    = viewCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = (viewCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK) - 1
        val totalCells     = firstDayOfWeek + daysInMonth
        val rows           = (totalCells + 6) / 7

        items(rows) { row ->
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNum    = cellIndex - firstDayOfWeek + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val dayCal      = (viewCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
                        val dayMidnight = toMidnight(dayCal.timeInMillis)
                        val dayTasks    = tasksForDay(dayMidnight, tasks)
                        val dominant    = dominantLevel(dayTasks)
                        CalendarDayCell(
                            dayNum     = dayNum,
                            taskCount  = dayTasks.size,
                            dominant   = dominant,
                            isToday    = dayMidnight == todayMidnight,
                            isSelected = dayMidnight == selectedDayMillis,
                            modifier   = Modifier.weight(1f),
                            onClick    = { selectedDayMillis = if (selectedDayMillis == dayMidnight) null else dayMidnight }
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // ── Priority Legend ────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = DayFlowTheme.Stroke)
            Spacer(Modifier.height(12.dp))
            Text("PRIORITY LEGEND", color = DayFlowTheme.OnSurfaceMuted, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImportanceLevel.entries.forEach { level ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(level.color))
                        Text(level.label, color = DayFlowTheme.OnSurfaceMuted, fontSize = 9.sp, maxLines = 2, lineHeight = 11.sp)
                    }
                }
            }
        }

        // ── Selected day task list ─────────────────────────────────────────
        selectedDayMillis?.let { dayMs ->
            val dayTasks = tasksForDay(dayMs, tasks)
            item {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = DayFlowTheme.Stroke)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dateFmt.format(dayMs), color = DayFlowTheme.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (dayTasks.isNotEmpty()) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(DayFlowTheme.Accent.copy(alpha = 0.2f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("${dayTasks.size} task${if (dayTasks.size != 1) "s" else ""}",
                                color = DayFlowTheme.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (dayTasks.isEmpty()) {
                    Text("No tasks on this day", color = DayFlowTheme.OnSurfaceMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            if (dayTasks.isNotEmpty()) {
                items(dayTasks) { task ->
                    CalendarTaskRow(task = task, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Calendar Day Cell
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CalendarDayCell(dayNum: Int, taskCount: Int, dominant: ImportanceLevel?, isToday: Boolean, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val hasTask     = dominant != null
    val cellColor   = when { isSelected -> dominant?.color ?: DayFlowTheme.Accent; hasTask -> dominant!!.color.copy(alpha = 0.22f); else -> DayFlowTheme.BgCardAlt }
    val borderColor = when { isSelected -> dominant?.color ?: DayFlowTheme.Accent; isToday -> DayFlowTheme.Accent; hasTask -> dominant!!.color.copy(alpha = 0.5f); else -> DayFlowTheme.Stroke.copy(alpha = 0.4f) }
    val borderWidth = if (isToday || isSelected) 2.dp else 1.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(10.dp))
            .background(cellColor).border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$dayNum",
                color = when {
                    isSelected && dominant != null -> dominant.onColor
                    isSelected -> DayFlowTheme.White
                    isToday    -> DayFlowTheme.Accent
                    hasTask    -> dominant!!.color
                    else       -> DayFlowTheme.OnSurface
                },
                fontSize   = 13.sp,
                fontWeight = if (isToday || isSelected) FontWeight.Black else FontWeight.Normal
            )
            if (taskCount > 0) {
                Spacer(Modifier.height(2.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (isSelected) Color.White.copy(alpha = 0.25f) else dominant!!.color.copy(alpha = 0.7f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)) {
                    Text("$taskCount", color = if (isSelected) DayFlowTheme.White else dominant!!.onColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Calendar Task Row
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CalendarTaskRow(task: Task, modifier: Modifier = Modifier) {
    val level = task.importanceLevel
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(DayFlowTheme.BgCard)
            .border(1.dp, Brush.horizontalGradient(listOf(level.color.copy(0.7f), DayFlowTheme.Stroke)), RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(4.dp).height(56.dp).background(Brush.verticalGradient(listOf(level.color, level.color.copy(0.3f)))))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(task.title, color = DayFlowTheme.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("⏰ ${formatHM(task.hour, task.minute)}  •  📳 ${task.reminderCount} alerts", color = DayFlowTheme.OnSurfaceMuted, fontSize = 11.sp)
        }
        Box(modifier = Modifier.padding(end = 12.dp).clip(RoundedCornerShape(6.dp))
            .background(level.color.copy(alpha = 0.15f)).padding(horizontal = 6.dp, vertical = 3.dp)) {
            Text("${level.emoji} ${level.label}", color = level.color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Importance Selector
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ImportanceSelector(selected: ImportanceLevel, onSelect: (ImportanceLevel) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Priority", color = DayFlowTheme.OnSurfaceMuted, fontSize = 12.sp, letterSpacing = 1.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ImportanceLevel.entries.forEach { level ->
                val isSelected = level == selected
                Box(contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) level.color else DayFlowTheme.BgCardAlt)
                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) level.color else DayFlowTheme.Stroke, RoundedCornerShape(12.dp))
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(level) }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(level.emoji, fontSize = 20.sp)
                        if (isSelected) {
                            Spacer(Modifier.height(2.dp))
                            Text(level.label, color = level.onColor, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(selected.color.copy(alpha = 0.14f)).border(1.dp, selected.color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text("${selected.emoji}  ${selected.label}", color = selected.color, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared UI Components
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DarkAlertDialog(title: String, text: String, confirm: String, dismiss: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = DayFlowTheme.BgCard, shape = RoundedCornerShape(20.dp),
        title = { Text(title, color = DayFlowTheme.White, fontWeight = FontWeight.Bold) },
        text  = { Text(text,  color = DayFlowTheme.OnSurfaceMuted, fontSize = 14.sp) },
        confirmButton  = { Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = DayFlowTheme.Accent)) { Text(confirm) } },
        dismissButton  = { TextButton(onClick = onDismiss) { Text(dismiss, color = DayFlowTheme.OnSurfaceMuted) } }
    )
}

@Composable
fun DarkTextField(value: String, onValueChange: (String) -> Unit, label: String) {
    TextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor   = DayFlowTheme.BgCardAlt, unfocusedContainerColor = DayFlowTheme.BgCardAlt,
            focusedTextColor        = DayFlowTheme.White,      unfocusedTextColor      = DayFlowTheme.OnSurface,
            focusedLabelColor       = Color(0xFF7986CB),       unfocusedLabelColor     = DayFlowTheme.OnSurfaceMuted,
            focusedIndicatorColor   = Color.Transparent,       unfocusedIndicatorColor  = Color.Transparent,
            cursorColor             = Color(0xFF7986CB)
        )
    )
}

@Composable
fun DarkActionButton(label: String, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(DayFlowTheme.BgCardAlt)
        .border(1.dp, DayFlowTheme.Stroke, RoundedCornerShape(12.dp))
        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
        .padding(horizontal = 16.dp, vertical = 13.dp)) {
        Text(label, color = DayFlowTheme.OnSurface, fontSize = 14.sp)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = DayFlowTheme.OnSurfaceMuted, fontSize = 11.sp,
        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 4.dp))
}

// ─────────────────────────────────────────────────────────────────────────────
// Add Task Dialog
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    val context = LocalContext.current
    var title           by remember { mutableStateOf("") }
    var note            by remember { mutableStateOf("") }
    var reminderCount   by remember { mutableStateOf("3") }
    var importanceLevel by remember { mutableStateOf(ImportanceLevel.IMPORTANT) }
    val todayMidnight   = remember { toMidnight(System.currentTimeMillis()) }
    var startDate by remember { mutableStateOf(todayMidnight) }
    var endDate   by remember { mutableStateOf(todayMidnight + 86_400_000L) }
    var fromHour   by remember { mutableIntStateOf(8) }
    var fromMinute by remember { mutableIntStateOf(0) }
    var hour       by remember { mutableIntStateOf(17) }
    var minute     by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DayFlowTheme.BgCard, shape = RoundedCornerShape(24.dp),
        title = { Text("New Task", color = DayFlowTheme.White, fontWeight = FontWeight.Black, fontSize = 20.sp) },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) { Toast.makeText(context, "Title cannot be empty", Toast.LENGTH_SHORT).show(); return@Button }
                    val remCount = reminderCount.trim().toIntOrNull()
                    if (remCount == null || remCount < 1) { Toast.makeText(context, "Reminder count must be at least 1", Toast.LENGTH_SHORT).show(); return@Button }
                    if (endDate < startDate) { Toast.makeText(context, "End date must be after start date", Toast.LENGTH_SHORT).show(); return@Button }
                    if (!isTimeInFuture(startDate, fromHour, fromMinute)) { Toast.makeText(context, "From time has already passed", Toast.LENGTH_LONG).show(); return@Button }
                    if (!isTimeInFuture(startDate, hour, minute)) { Toast.makeText(context, "Alarm time has already passed", Toast.LENGTH_LONG).show(); return@Button }
                    if ((hour * 60 + minute) <= (fromHour * 60 + fromMinute)) { Toast.makeText(context, "Alarm time must be after From time", Toast.LENGTH_SHORT).show(); return@Button }
                    val windowMins = (hour * 60 + minute) - (fromHour * 60 + fromMinute)
                    if (remCount > windowMins - 1) { Toast.makeText(context, "Max ${windowMins - 1} reminders for a ${windowMins}-min window", Toast.LENGTH_LONG).show(); return@Button }
                    val task = Task(title.trim(), note.trim(), startDate, endDate, hour, minute, fromHour, fromMinute, remCount, importanceLevel)
                    onSave(task); scheduleAlarm(context, task); scheduleReminderNotifications(context, task)
                },
                shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = importanceLevel.color)
            ) { Text("Save Task", color = importanceLevel.onColor, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = DayFlowTheme.OnSurfaceMuted) } },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { DarkTextField(title, { title = it }, "Task title") }
                item { DarkTextField(note,  { note  = it }, "Notes (optional)") }
                item { ImportanceSelector(selected = importanceLevel, onSelect = { importanceLevel = it }, modifier = Modifier.fillMaxWidth()) }
                item { SectionLabel("Schedule") }
                item {
                    DarkActionButton("📅  Start: ${dateFmt.format(startDate)}") {
                        val cal = Calendar.getInstance()
                        android.app.DatePickerDialog(context, { _, y, m, d ->
                            startDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                            if (endDate < startDate) endDate = startDate + 86_400_000L
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                            .apply { datePicker.minDate = todayMidnight }.show()
                    }
                }
                item {
                    DarkActionButton("📅  End: ${dateFmt.format(endDate)}") {
                        val cal = Calendar.getInstance().apply { timeInMillis = startDate }
                        android.app.DatePickerDialog(context, { _, y, m, d ->
                            endDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                            .apply { datePicker.minDate = startDate }.show()
                    }
                }
                item { SectionLabel("Reminders") }
                item {
                    DarkActionButton("🔔  From: ${formatHM(fromHour, fromMinute)}") {
                        android.app.TimePickerDialog(context, { _, h, m ->
                            if (!isTimeInFuture(startDate, h, m)) Toast.makeText(context, "That time has already passed", Toast.LENGTH_LONG).show()
                            else { fromHour = h; fromMinute = m }
                        }, fromHour, fromMinute, false).show()
                    }
                }
                item {
                    DarkActionButton("⏰  Alarm at: ${formatHM(hour, minute)}") {
                        android.app.TimePickerDialog(context, { _, h, m ->
                            if (!isTimeInFuture(startDate, h, m)) Toast.makeText(context, "That time has already passed", Toast.LENGTH_LONG).show()
                            else { hour = h; minute = m }
                        }, hour, minute, false).show()
                    }
                }
                item { DarkTextField(reminderCount, { reminderCount = it }, "Number of notifications") }
            }
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Task Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TaskCard(task: Task, onDelete: () -> Unit, onClick: () -> Unit) {
    val level = task.importanceLevel
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DayFlowTheme.BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.horizontalGradient(listOf(level.color.copy(alpha = 0.7f), DayFlowTheme.Stroke)))
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.width(4.dp).height(IntrinsicSize.Max).background(Brush.verticalGradient(listOf(level.color, level.color.copy(alpha = 0.3f)))))
            Column(modifier = Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(task.title, color = DayFlowTheme.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(level.color.copy(alpha = 0.15f))
                        .border(1.dp, level.color.copy(alpha = 0.4f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("${level.emoji} ${level.label}", color = level.color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (task.note.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(task.note, color = DayFlowTheme.OnSurfaceMuted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = DayFlowTheme.Stroke.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("📅 ${dateFmt.format(task.startDate)}", color = DayFlowTheme.OnSurfaceMuted, fontSize = 12.sp)
                        Text("🔔 ${formatHM(task.fromHour, task.fromMinute)}  ⏰ ${formatHM(task.hour, task.minute)}", color = DayFlowTheme.OnSurfaceMuted, fontSize = 12.sp)
                        Text("📳 ${task.reminderCount} notifications", color = DayFlowTheme.OnSurfaceMuted, fontSize = 12.sp)
                    }
                    Row {
                        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = "View", tint = DayFlowTheme.Accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/*
package com.example.project_android_dev_2026

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.project_android_dev_2026.ui.theme.Project_android_dev_2026Theme

// ── Importance Level ────────────────────────────────────────────────────────────
enum class ImportanceLevel(
    val label     : String,
    val emoji     : String,
    val color     : Color,
    val onColor   : Color,
    val colorArgb : Int       // plain Android @ColorInt — safe to use in BroadcastReceiver
) {
    VERY_VERY_IMPORTANT(
        label     = "Very Very Important",
        emoji     = "🔴",
        color     = Color(0xFFD32F2F),
        onColor   = Color.White,
        colorArgb = 0xFFD32F2F.toInt()
    ),
    VERY_IMPORTANT(
        label     = "Very Important",
        emoji     = "🟠",
        color     = Color(0xFFE64A19),
        onColor   = Color.White,
        colorArgb = 0xFFE64A19.toInt()
    ),
    IMPORTANT(
        label     = "Important",
        emoji     = "🟡",
        color     = Color(0xFFF9A825),
        onColor   = Color(0xFF212121),
        colorArgb = 0xFFF9A825.toInt()
    ),
    CAN_BE_DONE_LATER(
        label     = "Important – Can Do Later",
        emoji     = "🟢",
        color     = Color(0xFF388E3C),
        onColor   = Color.White,
        colorArgb = 0xFF388E3C.toInt()
    ),
    ANY_TIME(
        label     = "Any Time Is OK",
        emoji     = "🔵",
        color     = Color(0xFF1565C0),
        onColor   = Color.White,
        colorArgb = 0xFF1565C0.toInt()
    )
}

// ── BroadcastReceiver ──────────────────────────────────────────────────────────
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle  = intent.getStringExtra("task_title") ?: "Task Reminder"
        val colorArgb  = intent.getIntExtra("color_argb",    0xFF1565C0.toInt())
        val levelEmoji = intent.getStringExtra("level_emoji") ?: "🔔"

        // Title: emoji + task name  e.g. "🔴 sdfgf"
        val notifTitle = "$levelEmoji $taskTitle"

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(colorArgb)
            .setColorized(true)
            .setContentTitle(notifTitle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        nm.notify(intent.getIntExtra("notif_id", 0), notification)
    }
}

const val CHANNEL_ID = "task_reminder_channel"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        enableEdgeToEdge()
        setContent {
            Project_android_dev_2026Theme {
                PermissionGate { App() }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Notifies you when a task is due" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

// ── Permission Gate ────────────────────────────────────────────────────────────
@Composable
fun PermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var permissionsDone by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted)
            Toast.makeText(context, "Notifications disabled — reminders won't appear", Toast.LENGTH_LONG).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) { showAlarmDialog = true; return@rememberLauncherForActivityResult }
        }
        permissionsDone = true
    }

    LaunchedEffect(Unit) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED ->
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val am = context.getSystemService(AlarmManager::class.java)
                if (!am.canScheduleExactAlarms()) showAlarmDialog = true else permissionsDone = true
            }
            else -> permissionsDone = true
        }
    }

    if (showAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false; permissionsDone = true },
            title = { Text("Allow Exact Alarms") },
            text  = { Text("To fire reminders at the exact time you set, please enable 'Alarms & Reminders' for this app in Settings.") },
            confirmButton = {
                Button(onClick = {
                    showAlarmDialog = false; permissionsDone = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }) { Text("Open Settings") }
            },
            dismissButton = {
                Button(onClick = { showAlarmDialog = false; permissionsDone = true }) { Text("Skip") }
            }
        )
    }

    if (permissionsDone) content()
}

// ── Helpers ────────────────────────────────────────────────────────────────────
private val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
private val timeFmt = SimpleDateFormat("hh:mm a",     Locale.getDefault())

private fun toMidnight(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun formatHM(hour: Int, minute: Int): String =
    timeFmt.format(Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    }.time)

private fun buildTriggerCalendar(dateMillis: Long, hour: Int, minute: Int): Calendar =
    Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE,      minute)
        set(Calendar.SECOND,      0)
        set(Calendar.MILLISECOND, 0)
    }

private fun isToday(dateMillis: Long): Boolean =
    toMidnight(dateMillis) == toMidnight(System.currentTimeMillis())

private fun isTimeInFuture(dateMillis: Long, hour: Int, minute: Int): Boolean =
    buildTriggerCalendar(dateMillis, hour, minute).timeInMillis > System.currentTimeMillis()

// ── Data model ─────────────────────────────────────────────────────────────────
data class Task(
    val title           : String,
    val note            : String,
    val startDate       : Long,
    val endDate         : Long,
    val hour            : Int,
    val minute          : Int,
    val fromHour        : Int,
    val fromMinute      : Int,
    val reminderCount   : Int,
    val importanceLevel : ImportanceLevel = ImportanceLevel.IMPORTANT   // ← NEW
)

private fun notifId(task: Task, slot: Int): Int =
    (task.title.hashCode() and 0x00FFFFFF) * 100 + slot

// ── Alarm scheduling ───────────────────────────────────────────────────────────
fun scheduleAlarm(context: Context, task: Task) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putExtra("task_title",      task.title)
        putExtra("notif_id",        notifId(task, 0))
        putExtra("reminder_num",    0)
        putExtra("total_reminders", task.reminderCount)
        // Pass importance colour + label so the notification is themed correctly
        putExtra("color_argb",      task.importanceLevel.colorArgb)
        putExtra("level_emoji",     task.importanceLevel.emoji)
        putExtra("level_label",     task.importanceLevel.label)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context, notifId(task, 0), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = buildTriggerCalendar(task.startDate, task.hour, task.minute).timeInMillis
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        else
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        Toast.makeText(context, "Alarm set for ${formatHM(task.hour, task.minute)}", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show()
    }
}

fun scheduleReminderNotifications(context: Context, task: Task) {
    if (task.reminderCount <= 0) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val fromMins  = task.fromHour * 60 + task.fromMinute
    val alarmMins = task.hour     * 60 + task.minute
    val totalMins = alarmMins - fromMins
    if (totalMins <= 0) {
        Toast.makeText(context, "From time must be before alarm time", Toast.LENGTH_SHORT).show()
        return
    }
    val spacing = totalMins / (task.reminderCount + 1)

    // ── PASS 1: collect only future trigger times ──────────────────────────────
    // This gives us the real total before we start scheduling, so the
    // "Reminder X of Y" counter is always accurate and starts from 1.
    val futureTriggers = (1..task.reminderCount).mapNotNull { i ->
        val minuteOfDay = fromMins + i * spacing
        val triggerAt = buildTriggerCalendar(task.startDate, minuteOfDay / 60, minuteOfDay % 60).timeInMillis
        if (triggerAt > System.currentTimeMillis()) triggerAt else null
    }

    val realTotal = futureTriggers.size

    // ── PASS 2: schedule with sequential 1-based slot numbers ─────────────────
    futureTriggers.forEachIndexed { index, triggerAt ->
        val sequentialSlot = index + 1          // always 1, 2, 3 … never 84, 85
        val id = notifId(task, sequentialSlot)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("task_title",      task.title)
            putExtra("notif_id",        id)
            putExtra("reminder_num",    sequentialSlot)   // FIX: sequential, not loop index
            putExtra("total_reminders", realTotal)        // FIX: only future reminders
            putExtra("color_argb",      task.importanceLevel.colorArgb)
            putExtra("level_emoji",     task.importanceLevel.emoji)
            putExtra("level_label",     task.importanceLevel.label)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            else
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (e: SecurityException) {
            Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show()
            return
        }
    }

    val skipped = task.reminderCount - realTotal
    val msg = when {
        realTotal == 0  -> "All reminder times are in the past — no reminders set"
        skipped    > 0  -> "$realTotal of ${task.reminderCount} reminders set ($skipped were in the past)"
        else            -> "$realTotal reminders scheduled for \"${task.title}\""
    }
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
}

// ── Splash + App entry ─────────────────────────────────────────────────────────
@Composable
fun App() {
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(2000); showSplash = false }
    if (showSplash) SplashScreen() else HomeScreen()
}

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("DayFlow", style = MaterialTheme.typography.headlineLarge)
    }
}

// ── Filter tab row ─────────────────────────────────────────────────────────────
// null = "All";  non-null = a specific ImportanceLevel
@Composable
fun FilterTabRow(
    selected : ImportanceLevel?,
    onSelect : (ImportanceLevel?) -> Unit
) {
    val tabs: List<ImportanceLevel?> = listOf(null) + ImportanceLevel.entries

    androidx.compose.foundation.lazy.LazyRow(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs) { level ->
            val isSelected = level == selected
            val bgColor    = level?.color ?: MaterialTheme.colorScheme.primary
            val textColor  = level?.onColor ?: MaterialTheme.colorScheme.onPrimary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) bgColor
                        else            bgColor.copy(alpha = 0.15f)
                    )
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = bgColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelect(level) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment      = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (level == null) {
                        Text(
                            text  = "All",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else            MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(text = level.emoji, style = MaterialTheme.typography.labelLarge)
                        if (isSelected) {
                            Text(
                                text  = level.label.split("–", "–").first().trim(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                    }

                }
            }
        }
    }
}

// ── Home screen ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    var tasks        by remember { mutableStateOf(listOf<Task>()) }
    var showDialog   by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<Task?>(null) }

    // null = All tab selected (default on first open)
    var activeFilter by remember { mutableStateOf<ImportanceLevel?>(null) }

    val filteredTasks = remember(tasks, activeFilter) {
        if (activeFilter == null) tasks
        else tasks.filter { it.importanceLevel == activeFilter }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Tasks") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            // ── Colour filter tabs ──────────────────────────────────────────
            FilterTabRow(
                selected = activeFilter,
                onSelect = { activeFilter = it }
            )

            // ── Task list ───────────────────────────────────────────────────
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (filteredTasks.isEmpty()) {
                    val msg = if (activeFilter == null)
                        "No tasks yet. Click + to add one."
                    else
                        "No ${activeFilter!!.label} tasks."
                    Text(msg, modifier = Modifier.padding(top = 16.dp))
                }
                LazyColumn {
                    items(filteredTasks) { task ->
                        TaskCard(
                            task     = task,
                            onDelete = { tasks = tasks - task },
                            onClick  = { selectedTask = task }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddTaskDialog(
            onDismiss = { showDialog = false },
            onSave    = { tasks = tasks + it; showDialog = false }
        )
    }

    selectedTask?.let { task ->
        val level = task.importanceLevel
        AlertDialog(
            onDismissRequest = { selectedTask = null },
            confirmButton    = { Button(onClick = { selectedTask = null }) { Text("Close") } },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(level.color)
                    )
                    Text(task.title)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Importance badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(level.color)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text  = "${level.emoji} ${level.label}",
                            color = level.onColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (task.note.isNotEmpty()) Text("Note: ${task.note}")
                    Text("Date: ${dateFmt.format(task.startDate)} → ${dateFmt.format(task.endDate)}")
                    Text("Reminders from: ${formatHM(task.fromHour, task.fromMinute)}")
                    Text("Alarm at: ${formatHM(task.hour, task.minute)}")
                    Text("${task.reminderCount} notifications for completion of \"${task.title}\"")
                }
            }
        )
    }
}

// ── Importance Selector (5-colour grid) ───────────────────────────────────────
@Composable
fun ImportanceSelector(
    selected  : ImportanceLevel,
    onSelect  : (ImportanceLevel) -> Unit,
    modifier  : Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text  = "Importance Level",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 5 chips in a row — wrap if narrow
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ImportanceLevel.entries.forEach { level ->
                val isSelected = level == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)                               // square chip
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) level.color
                            else level.color.copy(alpha = 0.18f)       // dim when not selected
                        )
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) level.color.copy(alpha = 0.9f)
                            else level.color.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(level) }
                        .padding(4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text  = level.emoji,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isSelected) {
                            Text(
                                text  = level.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = level.onColor,
                                maxLines = 2,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Show full label of selected level in a styled pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(selected.color)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text  = "${selected.emoji}  ${selected.label}",
                color = selected.onColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ── Add Task dialog ────────────────────────────────────────────────────────────
@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    val context = LocalContext.current

    var title           by remember { mutableStateOf("") }
    var note            by remember { mutableStateOf("") }
    var reminderCount   by remember { mutableStateOf("3") }
    var importanceLevel by remember { mutableStateOf(ImportanceLevel.IMPORTANT) }   // ← NEW

    val todayMidnight = remember { toMidnight(System.currentTimeMillis()) }
    var startDate by remember { mutableStateOf(todayMidnight) }
    var endDate   by remember { mutableStateOf(todayMidnight + 86_400_000L) }

    var fromHour   by remember { mutableIntStateOf(8) }
    var fromMinute by remember { mutableIntStateOf(0) }
    var hour       by remember { mutableIntStateOf(17) }
    var minute     by remember { mutableIntStateOf(0) }

    val startLabel = remember(startDate) { dateFmt.format(startDate) }
    val endLabel   = remember(endDate)   { dateFmt.format(endDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Title cannot be empty", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val remCount = reminderCount.trim().toIntOrNull()
                    if (remCount == null || remCount < 1) {
                        Toast.makeText(context, "Reminder count must be at least 1", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (endDate < startDate) {
                        Toast.makeText(context, "End date must be after start date", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!isTimeInFuture(startDate, fromHour, fromMinute)) {
                        Toast.makeText(context, "From time has already passed — please pick a future time", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (!isTimeInFuture(startDate, hour, minute)) {
                        Toast.makeText(context, "Alarm time has already passed — please pick a future time", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if ((hour * 60 + minute) <= (fromHour * 60 + fromMinute)) {
                        Toast.makeText(context, "Alarm time must be after From time", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    // ── Root-cause fix: spacing must be >= 1 minute ────────────────────
                    // spacing = totalMins / (remCount + 1)
                    // If remCount >= totalMins the integer division gives 0, meaning all
                    // 300 reminders fire at exactly the same moment — which is the real
                    // reason numbering seemed random or started from a high index.
                    val windowMins = (hour * 60 + minute) - (fromHour * 60 + fromMinute)
                    val maxAllowed = windowMins - 1   // guarantees spacing >= 1 min
                    if (remCount > maxAllowed) {
                        Toast.makeText(
                            context,
                            "Max $maxAllowed reminders for a ${windowMins}-min window " +
                                    "(need at least 1 min between each). Please reduce the count.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@Button
                    }

                    val task = Task(
                        title           = title.trim(),
                        note            = note.trim(),
                        startDate       = startDate,
                        endDate         = endDate,
                        hour            = hour,
                        minute          = minute,
                        fromHour        = fromHour,
                        fromMinute      = fromMinute,
                        reminderCount   = remCount,
                        importanceLevel = importanceLevel                     // ← NEW
                    )
                    onSave(task)
                    scheduleAlarm(context, task)
                    scheduleReminderNotifications(context, task)
                },
                // Button tint matches selected importance colour
                colors = ButtonDefaults.buttonColors(containerColor = importanceLevel.color)
            ) {
                Text("Save", color = importanceLevel.onColor)
            }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add Task") },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

                TextField(title, { title = it }, label = { Text("Title") },  modifier = Modifier.fillMaxWidth())
                TextField(note,  { note  = it }, label = { Text("Notes") },  modifier = Modifier.fillMaxWidth())

                // ── Importance selector ────────────────────────────────────
                ImportanceSelector(
                    selected = importanceLevel,
                    onSelect = { importanceLevel = it },
                    modifier = Modifier.fillMaxWidth()
                )

                // Start date
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val cal = Calendar.getInstance()
                    android.app.DatePickerDialog(context, { _, y, m, d ->
                        startDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                        if (endDate < startDate) endDate = startDate + 86_400_000L
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                        .apply { datePicker.minDate = todayMidnight }
                        .show()
                }) { Text("📅 Start Date: $startLabel") }

                // End date
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val startCal = Calendar.getInstance().apply { timeInMillis = startDate }
                    android.app.DatePickerDialog(context, { _, y, m, d ->
                        endDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                    }, startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH), startCal.get(Calendar.DAY_OF_MONTH))
                        .apply { datePicker.minDate = startDate }
                        .show()
                }) { Text("📅 End Date: $endLabel") }

                // From time
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    android.app.TimePickerDialog(context, { _, h, m ->
                        if (!isTimeInFuture(startDate, h, m)) {
                            Toast.makeText(
                                context,
                                "That time has already passed${if (isToday(startDate)) " today" else ""}. Please pick a future time.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else { fromHour = h; fromMinute = m }
                    }, fromHour, fromMinute, false).show()
                }) { Text("🔔 Reminders from: ${formatHM(fromHour, fromMinute)}") }

                // Alarm time
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    android.app.TimePickerDialog(context, { _, h, m ->
                        if (!isTimeInFuture(startDate, h, m)) {
                            Toast.makeText(
                                context,
                                "That time has already passed${if (isToday(startDate)) " today" else ""}. Please pick a future time.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else { hour = h; minute = m }
                    }, hour, minute, false).show()
                }) { Text("⏰ Alarm at: ${formatHM(hour, minute)}") }

                // Reminder count
                TextField(
                    value         = reminderCount,
                    onValueChange = { reminderCount = it },
                    label         = { Text("Number of notifications") },
                    modifier      = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

// ── Task card ──────────────────────────────────────────────────────────────────
@Composable
fun TaskCard(task: Task, onDelete: () -> Unit, onClick: () -> Unit) {
    val level = task.importanceLevel

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = level.color.copy(alpha = 0.12f)   // soft tint of importance colour
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 2.dp,
            color = level.color.copy(alpha = 0.6f)             // coloured border
        )
    ) {
        Column(Modifier.padding(16.dp)) {

            // Title row with colour dot
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(level.color)
                )
                Text(task.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(4.dp))

            // Importance badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(level.color)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text  = "${level.emoji} ${level.label}",
                    color = level.onColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(6.dp))

            if (task.note.isNotEmpty())
                Text(task.note, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(4.dp))

            Text(
                "📅 ${dateFmt.format(task.startDate)}  " +
                        "🔔 ${formatHM(task.fromHour, task.fromMinute)} → " +
                        "⏰ ${formatHM(task.hour, task.minute)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${task.reminderCount} notifications for completion of \"${task.title}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClick)  { Text("View",   color = level.color) }
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
*/
/*
package com.example.project_android_dev_2026

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.project_android_dev_2026.ui.theme.Project_android_dev_2026Theme

// ── Importance Level ────────────────────────────────────────────────────────────
enum class ImportanceLevel(
    val label     : String,
    val emoji     : String,
    val color     : Color,
    val onColor   : Color,
    val colorArgb : Int       // plain Android @ColorInt — safe to use in BroadcastReceiver
) {
    VERY_VERY_IMPORTANT(
        label     = "Very Very Important",
        emoji     = "🔴",
        color     = Color(0xFFD32F2F),
        onColor   = Color.White,
        colorArgb = 0xFFD32F2F.toInt()
    ),
    VERY_IMPORTANT(
        label     = "Very Important",
        emoji     = "🟠",
        color     = Color(0xFFE64A19),
        onColor   = Color.White,
        colorArgb = 0xFFE64A19.toInt()
    ),
    IMPORTANT(
        label     = "Important",
        emoji     = "🟡",
        color     = Color(0xFFF9A825),
        onColor   = Color(0xFF212121),
        colorArgb = 0xFFF9A825.toInt()
    ),
    CAN_BE_DONE_LATER(
        label     = "Important – Can Do Later",
        emoji     = "🟢",
        color     = Color(0xFF388E3C),
        onColor   = Color.White,
        colorArgb = 0xFF388E3C.toInt()
    ),
    ANY_TIME(
        label     = "Any Time Is OK",
        emoji     = "🔵",
        color     = Color(0xFF1565C0),
        onColor   = Color.White,
        colorArgb = 0xFF1565C0.toInt()
    )
}

// ── BroadcastReceiver ──────────────────────────────────────────────────────────
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle   = intent.getStringExtra("task_title")  ?: "Task Reminder"
        val reminderNum = intent.getIntExtra("reminder_num",    0)
        val total       = intent.getIntExtra("total_reminders", 0)
        val colorArgb   = intent.getIntExtra("color_argb",     0xFF1565C0.toInt())
        val levelEmoji  = intent.getStringExtra("level_emoji") ?: "\uD83D\uDD14"
        val levelLabel  = intent.getStringExtra("level_label") ?: ""

        // FIX: Title = emoji + task name  e.g. "\uD83D\uDD34 sdfgf"
        val notifTitle = "$levelEmoji $taskTitle"

        // FIX: reminderNum is now the sequential slot (1, 2, 3...) not the
        //      raw loop index, so it always starts from 1 regardless of how
        //      many past reminders were skipped.
        val contentText = if (reminderNum > 0 && total > 0)
            "$levelLabel  \u2022  Reminder $reminderNum of $total"
        else
            "$levelLabel  \u2022  \u23F0 Deadline reached!"

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // FIX: setColor tints the notification accent to the importance colour
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setColor(colorArgb)
            .setColorized(true)
            .setContentTitle(notifTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        nm.notify(intent.getIntExtra("notif_id", 0), notification)
    }
}

const val CHANNEL_ID = "task_reminder_channel"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        enableEdgeToEdge()
        setContent {
            Project_android_dev_2026Theme {
                PermissionGate { App() }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Notifies you when a task is due" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

// ── Permission Gate ────────────────────────────────────────────────────────────
@Composable
fun PermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var permissionsDone by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted)
            Toast.makeText(context, "Notifications disabled — reminders won't appear", Toast.LENGTH_LONG).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) { showAlarmDialog = true; return@rememberLauncherForActivityResult }
        }
        permissionsDone = true
    }

    LaunchedEffect(Unit) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED ->
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val am = context.getSystemService(AlarmManager::class.java)
                if (!am.canScheduleExactAlarms()) showAlarmDialog = true else permissionsDone = true
            }
            else -> permissionsDone = true
        }
    }

    if (showAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false; permissionsDone = true },
            title = { Text("Allow Exact Alarms") },
            text  = { Text("To fire reminders at the exact time you set, please enable 'Alarms & Reminders' for this app in Settings.") },
            confirmButton = {
                Button(onClick = {
                    showAlarmDialog = false; permissionsDone = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }) { Text("Open Settings") }
            },
            dismissButton = {
                Button(onClick = { showAlarmDialog = false; permissionsDone = true }) { Text("Skip") }
            }
        )
    }

    if (permissionsDone) content()
}

// ── Helpers ────────────────────────────────────────────────────────────────────
private val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
private val timeFmt = SimpleDateFormat("hh:mm a",     Locale.getDefault())

private fun toMidnight(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun formatHM(hour: Int, minute: Int): String =
    timeFmt.format(Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    }.time)

private fun buildTriggerCalendar(dateMillis: Long, hour: Int, minute: Int): Calendar =
    Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE,      minute)
        set(Calendar.SECOND,      0)
        set(Calendar.MILLISECOND, 0)
    }

private fun isToday(dateMillis: Long): Boolean =
    toMidnight(dateMillis) == toMidnight(System.currentTimeMillis())

private fun isTimeInFuture(dateMillis: Long, hour: Int, minute: Int): Boolean =
    buildTriggerCalendar(dateMillis, hour, minute).timeInMillis > System.currentTimeMillis()

// ── Data model ─────────────────────────────────────────────────────────────────
data class Task(
    val title           : String,
    val note            : String,
    val startDate       : Long,
    val endDate         : Long,
    val hour            : Int,
    val minute          : Int,
    val fromHour        : Int,
    val fromMinute      : Int,
    val reminderCount   : Int,
    val importanceLevel : ImportanceLevel = ImportanceLevel.IMPORTANT   // ← NEW
)

private fun notifId(task: Task, slot: Int): Int =
    (task.title.hashCode() and 0x00FFFFFF) * 100 + slot

// ── Alarm scheduling ───────────────────────────────────────────────────────────
fun scheduleAlarm(context: Context, task: Task) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putExtra("task_title",      task.title)
        putExtra("notif_id",        notifId(task, 0))
        putExtra("reminder_num",    0)
        putExtra("total_reminders", task.reminderCount)
        // Pass importance colour + label so the notification is themed correctly
        putExtra("color_argb",      task.importanceLevel.colorArgb)
        putExtra("level_emoji",     task.importanceLevel.emoji)
        putExtra("level_label",     task.importanceLevel.label)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context, notifId(task, 0), intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = buildTriggerCalendar(task.startDate, task.hour, task.minute).timeInMillis
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        else
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        Toast.makeText(context, "Alarm set for ${formatHM(task.hour, task.minute)}", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show()
    }
}

fun scheduleReminderNotifications(context: Context, task: Task) {
    if (task.reminderCount <= 0) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val fromMins  = task.fromHour * 60 + task.fromMinute
    val alarmMins = task.hour     * 60 + task.minute
    val totalMins = alarmMins - fromMins
    if (totalMins <= 0) {
        Toast.makeText(context, "From time must be before alarm time", Toast.LENGTH_SHORT).show()
        return
    }
    val spacing = totalMins / (task.reminderCount + 1)

    // ── PASS 1: collect only future trigger times ──────────────────────────────
    // This gives us the real total before we start scheduling, so the
    // "Reminder X of Y" counter is always accurate and starts from 1.
    val futureTriggers = (1..task.reminderCount).mapNotNull { i ->
        val minuteOfDay = fromMins + i * spacing
        val triggerAt = buildTriggerCalendar(task.startDate, minuteOfDay / 60, minuteOfDay % 60).timeInMillis
        if (triggerAt > System.currentTimeMillis()) triggerAt else null
    }

    val realTotal = futureTriggers.size

    // ── PASS 2: schedule with sequential 1-based slot numbers ─────────────────
    futureTriggers.forEachIndexed { index, triggerAt ->
        val sequentialSlot = index + 1          // always 1, 2, 3 … never 84, 85
        val id = notifId(task, sequentialSlot)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("task_title",      task.title)
            putExtra("notif_id",        id)
            putExtra("reminder_num",    sequentialSlot)   // FIX: sequential, not loop index
            putExtra("total_reminders", realTotal)        // FIX: only future reminders
            putExtra("color_argb",      task.importanceLevel.colorArgb)
            putExtra("level_emoji",     task.importanceLevel.emoji)
            putExtra("level_label",     task.importanceLevel.label)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            else
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (e: SecurityException) {
            Toast.makeText(context, "Enable 'Alarms & Reminders' in Settings", Toast.LENGTH_LONG).show()
            return
        }
    }

    val skipped = task.reminderCount - realTotal
    val msg = when {
        realTotal == 0  -> "All reminder times are in the past — no reminders set"
        skipped    > 0  -> "$realTotal of ${task.reminderCount} reminders set ($skipped were in the past)"
        else            -> "$realTotal reminders scheduled for \"${task.title}\""
    }
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
}

// ── Splash + App entry ─────────────────────────────────────────────────────────
@Composable
fun App() {
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(2000); showSplash = false }
    if (showSplash) SplashScreen() else HomeScreen()
}

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("DayFlow", style = MaterialTheme.typography.headlineLarge)
    }
}

// ── Filter tab row ─────────────────────────────────────────────────────────────
// null = "All";  non-null = a specific ImportanceLevel
@Composable
fun FilterTabRow(
    selected : ImportanceLevel?,
    taskCounts: Map<ImportanceLevel?, Int>,   // how many tasks per bucket
    onSelect : (ImportanceLevel?) -> Unit
) {
    val tabs: List<ImportanceLevel?> = listOf(null) + ImportanceLevel.entries

    androidx.compose.foundation.lazy.LazyRow(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs) { level ->
            val isSelected = level == selected
            val bgColor    = level?.color ?: MaterialTheme.colorScheme.primary
            val textColor  = level?.onColor ?: MaterialTheme.colorScheme.onPrimary
            val count      = taskCounts[level] ?: 0

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) bgColor
                        else            bgColor.copy(alpha = 0.15f)
                    )
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = bgColor.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelect(level) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment      = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (level == null) {
                        Text(
                            text  = "All",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else            MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(text = level.emoji, style = MaterialTheme.typography.labelLarge)
                        if (isSelected) {
                            Text(
                                text  = level.label.split("–", "–").first().trim(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                    }
                    // count badge
                    if (count > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.30f)
                                    else            bgColor.copy(alpha = 0.25f)
                                )
                        ) {
                            Text(
                                text  = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) textColor else bgColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Home screen ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    var tasks        by remember { mutableStateOf(listOf<Task>()) }
    var showDialog   by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<Task?>(null) }

    // null = All tab selected (default on first open)
    var activeFilter by remember { mutableStateOf<ImportanceLevel?>(null) }

    val filteredTasks = remember(tasks, activeFilter) {
        if (activeFilter == null) tasks
        else tasks.filter { it.importanceLevel == activeFilter }
    }

    // Count per level + total for "All" badge
    val taskCounts = remember(tasks) {
        val map = mutableMapOf<ImportanceLevel?, Int>()
        map[null] = tasks.size
        ImportanceLevel.entries.forEach { lvl ->
            map[lvl] = tasks.count { it.importanceLevel == lvl }
        }
        map.toMap()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Tasks") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            // ── Colour filter tabs ──────────────────────────────────────────
            FilterTabRow(
                selected   = activeFilter,
                taskCounts = taskCounts,
                onSelect   = { activeFilter = it }
            )

            // ── Task list ───────────────────────────────────────────────────
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (filteredTasks.isEmpty()) {
                    val msg = if (activeFilter == null)
                        "No tasks yet. Click + to add one."
                    else
                        "No ${activeFilter!!.label} tasks."
                    Text(msg, modifier = Modifier.padding(top = 16.dp))
                }
                LazyColumn {
                    items(filteredTasks) { task ->
                        TaskCard(
                            task     = task,
                            onDelete = { tasks = tasks - task },
                            onClick  = { selectedTask = task }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddTaskDialog(
            onDismiss = { showDialog = false },
            onSave    = { tasks = tasks + it; showDialog = false }
        )
    }

    selectedTask?.let { task ->
        val level = task.importanceLevel
        AlertDialog(
            onDismissRequest = { selectedTask = null },
            confirmButton    = { Button(onClick = { selectedTask = null }) { Text("Close") } },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(level.color)
                    )
                    Text(task.title)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Importance badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(level.color)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text  = "${level.emoji} ${level.label}",
                            color = level.onColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (task.note.isNotEmpty()) Text("Note: ${task.note}")
                    Text("Date: ${dateFmt.format(task.startDate)} → ${dateFmt.format(task.endDate)}")
                    Text("Reminders from: ${formatHM(task.fromHour, task.fromMinute)}")
                    Text("Alarm at: ${formatHM(task.hour, task.minute)}")
                    Text("Notifications: ${task.reminderCount} in between + end alarm")
                }
            }
        )
    }
}

// ── Importance Selector (5-colour grid) ───────────────────────────────────────
@Composable
fun ImportanceSelector(
    selected  : ImportanceLevel,
    onSelect  : (ImportanceLevel) -> Unit,
    modifier  : Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text  = "Importance Level",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 5 chips in a row — wrap if narrow
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ImportanceLevel.entries.forEach { level ->
                val isSelected = level == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)                               // square chip
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) level.color
                            else level.color.copy(alpha = 0.18f)       // dim when not selected
                        )
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) level.color.copy(alpha = 0.9f)
                            else level.color.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(level) }
                        .padding(4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text  = level.emoji,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isSelected) {
                            Text(
                                text  = level.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = level.onColor,
                                maxLines = 2,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Show full label of selected level in a styled pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(selected.color)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text  = "${selected.emoji}  ${selected.label}",
                color = selected.onColor,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ── Add Task dialog ────────────────────────────────────────────────────────────
@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    val context = LocalContext.current

    var title           by remember { mutableStateOf("") }
    var note            by remember { mutableStateOf("") }
    var reminderCount   by remember { mutableStateOf("3") }
    var importanceLevel by remember { mutableStateOf(ImportanceLevel.IMPORTANT) }   // ← NEW

    val todayMidnight = remember { toMidnight(System.currentTimeMillis()) }
    var startDate by remember { mutableStateOf(todayMidnight) }
    var endDate   by remember { mutableStateOf(todayMidnight + 86_400_000L) }

    var fromHour   by remember { mutableIntStateOf(8) }
    var fromMinute by remember { mutableIntStateOf(0) }
    var hour       by remember { mutableIntStateOf(17) }
    var minute     by remember { mutableIntStateOf(0) }

    val startLabel = remember(startDate) { dateFmt.format(startDate) }
    val endLabel   = remember(endDate)   { dateFmt.format(endDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        Toast.makeText(context, "Title cannot be empty", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val remCount = reminderCount.trim().toIntOrNull()
                    if (remCount == null || remCount < 1) {
                        Toast.makeText(context, "Reminder count must be at least 1", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (endDate < startDate) {
                        Toast.makeText(context, "End date must be after start date", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!isTimeInFuture(startDate, fromHour, fromMinute)) {
                        Toast.makeText(context, "From time has already passed — please pick a future time", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if (!isTimeInFuture(startDate, hour, minute)) {
                        Toast.makeText(context, "Alarm time has already passed — please pick a future time", Toast.LENGTH_LONG).show()
                        return@Button
                    }
                    if ((hour * 60 + minute) <= (fromHour * 60 + fromMinute)) {
                        Toast.makeText(context, "Alarm time must be after From time", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val task = Task(
                        title           = title.trim(),
                        note            = note.trim(),
                        startDate       = startDate,
                        endDate         = endDate,
                        hour            = hour,
                        minute          = minute,
                        fromHour        = fromHour,
                        fromMinute      = fromMinute,
                        reminderCount   = remCount,
                        importanceLevel = importanceLevel                     // ← NEW
                    )
                    onSave(task)
                    scheduleAlarm(context, task)
                    scheduleReminderNotifications(context, task)
                },
                // Button tint matches selected importance colour
                colors = ButtonDefaults.buttonColors(containerColor = importanceLevel.color)
            ) {
                Text("Save", color = importanceLevel.onColor)
            }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add Task") },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

                TextField(title, { title = it }, label = { Text("Title") },  modifier = Modifier.fillMaxWidth())
                TextField(note,  { note  = it }, label = { Text("Notes") },  modifier = Modifier.fillMaxWidth())

                // ── Importance selector ────────────────────────────────────
                ImportanceSelector(
                    selected = importanceLevel,
                    onSelect = { importanceLevel = it },
                    modifier = Modifier.fillMaxWidth()
                )

                // Start date
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val cal = Calendar.getInstance()
                    android.app.DatePickerDialog(context, { _, y, m, d ->
                        startDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                        if (endDate < startDate) endDate = startDate + 86_400_000L
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                        .apply { datePicker.minDate = todayMidnight }
                        .show()
                }) { Text("📅 Start Date: $startLabel") }

                // End date
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val startCal = Calendar.getInstance().apply { timeInMillis = startDate }
                    android.app.DatePickerDialog(context, { _, y, m, d ->
                        endDate = toMidnight(Calendar.getInstance().apply { set(y, m, d) }.timeInMillis)
                    }, startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH), startCal.get(Calendar.DAY_OF_MONTH))
                        .apply { datePicker.minDate = startDate }
                        .show()
                }) { Text("📅 End Date: $endLabel") }

                // From time
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    android.app.TimePickerDialog(context, { _, h, m ->
                        if (!isTimeInFuture(startDate, h, m)) {
                            Toast.makeText(
                                context,
                                "That time has already passed${if (isToday(startDate)) " today" else ""}. Please pick a future time.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else { fromHour = h; fromMinute = m }
                    }, fromHour, fromMinute, false).show()
                }) { Text("🔔 Reminders from: ${formatHM(fromHour, fromMinute)}") }

                // Alarm time
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    android.app.TimePickerDialog(context, { _, h, m ->
                        if (!isTimeInFuture(startDate, h, m)) {
                            Toast.makeText(
                                context,
                                "That time has already passed${if (isToday(startDate)) " today" else ""}. Please pick a future time.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else { hour = h; minute = m }
                    }, hour, minute, false).show()
                }) { Text("⏰ Alarm at: ${formatHM(hour, minute)}") }

                // Reminder count
                TextField(
                    value         = reminderCount,
                    onValueChange = { reminderCount = it },
                    label         = { Text("No. of reminders in between") },
                    modifier      = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

// ── Task card ──────────────────────────────────────────────────────────────────
@Composable
fun TaskCard(task: Task, onDelete: () -> Unit, onClick: () -> Unit) {
    val level = task.importanceLevel

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = level.color.copy(alpha = 0.12f)   // soft tint of importance colour
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 2.dp,
            color = level.color.copy(alpha = 0.6f)             // coloured border
        )
    ) {
        Column(Modifier.padding(16.dp)) {

            // Title row with colour dot
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(level.color)
                )
                Text(task.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(4.dp))

            // Importance badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(level.color)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text  = "${level.emoji} ${level.label}",
                    color = level.onColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(6.dp))

            if (task.note.isNotEmpty())
                Text(task.note, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(4.dp))

            Text(
                "📅 ${dateFmt.format(task.startDate)}  " +
                        "🔔 ${formatHM(task.fromHour, task.fromMinute)} → " +
                        "⏰ ${formatHM(task.hour, task.minute)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${task.reminderCount} reminders in between",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClick)  { Text("View",   color = level.color) }
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
*/