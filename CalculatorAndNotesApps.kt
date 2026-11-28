package com.novadesk.applications

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novadesk.coredata.NovaStorageManager
import com.novadesk.coremodel.CalendarEventItem
import com.novadesk.coreui.LocalNovaTokens
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

// 1. CALCULATOR
@Composable
fun CalculatorApp() {
    val tokens = LocalNovaTokens.current
    var display by remember { mutableStateOf("0") }
    var previousValue by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }

    fun evaluate(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b != 0.0) a / b else Double.NaN
        "%" -> a % b
        else -> b
    }

    fun formatNum(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Error"
        return if (v == v.toLong().toDouble()) v.toLong().toString()
        else "%.8f".format(v).trimEnd('0').trimEnd('.')
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"; previousValue = null; pendingOp = null; resetOnNextDigit = false
            }
            "⌫" -> {
                display = if (display.length > 1) display.dropLast(1) else "0"
            }
            "±" -> {
                val v = display.toDoubleOrNull() ?: 0.0
                display = formatNum(-v)
            }
            "+", "-", "×", "÷", "%" -> {
                val current = display.toDoubleOrNull() ?: 0.0
                if (previousValue != null && pendingOp != null && !resetOnNextDigit) {
                    val res = evaluate(previousValue!!, current, pendingOp!!)
                    previousValue = res
                    display = formatNum(res)
                } else {
                    previousValue = current
                }
                pendingOp = key
                resetOnNextDigit = true
            }
            "=" -> {
                val a = previousValue
                val op = pendingOp
                val b = display.toDoubleOrNull()
                if (a != null && op != null && b != null) {
                    val res = evaluate(a, b, op)
                    val resText = formatNum(res)
                    history = (listOf("${formatNum(a)} $op ${formatNum(b)} = $resText") + history).take(15)
                    display = resText
                    previousValue = null
                    pendingOp = null
                    resetOnNextDigit = true
                }
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."; resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display == "Error") {
                    display = key; resetOnNextDigit = false
                } else if (display.length < 16) {
                    display += key
                }
            }
        }
    }

    val keys = listOf(
        "C", "±", "%", "÷",
        "7", "8", "9", "×",
        "4", "5", "6", "-",
        "1", "2", "3", "+",
        "0", ".", "⌫", "="
    )

    Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1.3f).fillMaxHeight()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.textPrimary.copy(alpha = 0.06f),
                modifier = Modifier.fillMaxWidth().height(88.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (previousValue != null && pendingOp != null) "${formatNum(previousValue!!)} $pendingOp" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = display,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(keys) { k ->
                    val isOp = k in listOf("÷", "×", "-", "+", "=")
                    Button(
                        onClick = { onKey(k) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (k == "=") tokens.accent else if (isOp) tokens.accent.copy(alpha = 0.25f) else tokens.textPrimary.copy(alpha = 0.08f),
                            contentColor = if (k == "=") Color.White else tokens.textPrimary
                        ),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text(k, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(0.7f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.textPrimary.copy(alpha = 0.04f))
                .padding(10.dp)
        ) {
            Text("History", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Spacer(Modifier.height(6.dp))
            if (history.isEmpty()) {
                Text("No calculations yet", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(history) { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    }
                }
            }
        }
    }
}

// 2. NOTEPAD & 10. CODE/TEXT STUDIO
@Composable
fun NotepadAndEditorApp(
    storageManager: NovaStorageManager,
    initialFilePath: String? = null,
    isCodeStudio: Boolean = false,
    onFileSaved: (String) -> Unit = {}
) {
    val tokens = LocalNovaTokens.current
    var currentFile by remember {
        mutableStateOf(
            initialFilePath?.let { File(it) }?.takeIf { it.exists() && it.isFile }
                ?: File(storageManager.documentsDir, if (isCodeStudio) "script.kt" else "Untitled.txt")
        )
    }
    var content by remember(currentFile) {
        mutableStateOf(if (currentFile.exists()) runCatching { currentFile.readText() }.getOrDefault("") else "")
    }
    var statusText by remember { mutableStateOf("Auto-save enabled") }
    var saveAsDialog by remember { mutableStateOf(false) }

    // Auto-save debounce
    LaunchedEffect(content, currentFile) {
        delay(1200L)
        if (content.isNotEmpty()) {
            runCatching {
                currentFile.parentFile?.mkdirs()
                currentFile.writeText(content)
                statusText = "Saved: ${currentFile.name} (${content.length} chars)"
                onFileSaved(currentFile.absolutePath)
            }
        }
    }

    val docsList = remember(statusText) {
        storageManager.listDirectory(storageManager.documentsDir).filter { !it.isDirectory }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Sidebar file list
        Column(
            modifier = Modifier
                .width(180.dp)
                .fillMaxHeight()
                .background(tokens.titleBarSurface.copy(alpha = 0.5f))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Documents", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                IconButton(
                    onClick = {
                        val stamp = System.currentTimeMillis() % 10000
                        currentFile = File(storageManager.documentsDir, if (isCodeStudio) "code_$stamp.kt" else "Note_$stamp.txt")
                        content = ""
                    },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(Icons.Rounded.NoteAdd, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(docsList) { entry ->
                    val active = entry.path == currentFile.absolutePath
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (active) tokens.accent else tokens.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) tokens.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { currentFile = File(entry.path) }
                            .padding(8.dp)
                    )
                }
            }
        }

        VerticalDivider(color = tokens.borderSubtle)

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(currentFile.name, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { saveAsDialog = true }) {
                    Text("Save As...", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = {
                    currentFile.writeText(content)
                    statusText = "Manually saved ${currentFile.name}"
                    onFileSaved(currentFile.absolutePath)
                }) {
                    Text("Save", style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = if (isCodeStudio) FontFamily.Monospace else FontFamily.SansSerif,
                    color = tokens.textPrimary
                ),
                placeholder = { Text("Start typing...") },
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Lines: ${content.lines().size} | Words: ${content.split(Regex("\s+")).count { it.isNotBlank() }}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }
    }

    if (saveAsDialog) {
        var fileName by remember { mutableStateOf(currentFile.name) }
        AlertDialog(
            onDismissRequest = { saveAsDialog = false },
            title = { Text("Save File As") },
            text = { OutlinedTextField(value = fileName, onValueChange = { fileName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (fileName.isNotBlank()) {
                        val dest = File(storageManager.documentsDir, fileName.trim())
                        dest.writeText(content)
                        currentFile = dest
                        statusText = "Saved as ${dest.name}"
                    }
                    saveAsDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { saveAsDialog = false }) { Text("Cancel") } }
        )
    }
}

// 3. CALENDAR
@Composable
fun CalendarApp(
    events: List<CalendarEventItem>,
    onSaveEvents: (List<CalendarEventItem>) -> Unit
) {
    val tokens = LocalNovaTokens.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var newEventTitle by remember { mutableStateOf("") }
    var newEventTime by remember { mutableStateOf("10:00") }

    val firstOfMonth = currentMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value - 1
    val daysInMonth = currentMonth.lengthOfMonth()
    val cells = List(startOffset) { 0 } + (1..daysInMonth).toList()

    val selectedIso = selectedDate.toString()
    val dayEvents = events.filter { it.dateIso == selectedIso }

    Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(modifier = Modifier.weight(1.3f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronLeft, null, tint = tokens.textPrimary)
                }
                Text("${currentMonth.month.name} ${currentMonth.year}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronRight, null, tint = tokens.textPrimary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                    Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
            Spacer(Modifier.height(6.dp))

            LazyVerticalGrid(columns = GridCells.Fixed(7), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(cells) { day ->
                    if (day == 0) {
                        Box(Modifier.height(42.dp))
                    } else {
                        val date = currentMonth.atDay(day)
                        val isSelected = date == selectedDate
                        val hasEvents = events.any { it.dateIso == date.toString() }
                        Column(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) tokens.accent else tokens.textPrimary.copy(alpha = 0.05f))
                                .clickable { selectedDate = date },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("$day", color = if (isSelected) Color.White else tokens.textPrimary, style = MaterialTheme.typography.bodySmall)
                            if (hasEvents) {
                                Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(if (isSelected) Color.White else tokens.accent))
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.textPrimary.copy(alpha = 0.05f))
                .padding(12.dp)
        ) {
            Text("Schedule: $selectedIso", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newEventTitle,
                onValueChange = { newEventTitle = it },
                placeholder = { Text("Event title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newEventTime,
                    onValueChange = { newEventTime = it },
                    singleLine = true,
                    modifier = Modifier.width(100.dp)
                )
                Button(onClick = {
                    if (newEventTitle.isNotBlank()) {
                        val item = CalendarEventItem(UUID.randomUUID().toString(), newEventTitle.trim(), selectedIso, newEventTime)
                        onSaveEvents(events + item)
                        newEventTitle = ""
                    }
                }) { Text("Add") }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(dayEvents) { ev ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(tokens.panelSurface).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(ev.title, color = tokens.textPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(ev.timeLabel, color = tokens.accent, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onSaveEvents(events.filterNot { it.id == ev.id }) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Delete, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

// 4. CLOCK (World Clock, Stopwatch, Timer, Android Alarm Intent)
@Composable
fun ClockApp() {
    val tokens = LocalNovaTokens.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }

    // Stopwatch
    var swRunning by remember { mutableStateOf(false) }
    var swMillis by remember { mutableLongStateOf(0L) }
    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swMillis += 100L
        }
    }

    // Timer
    var timerSeconds by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSeconds > 0) {
            delay(1000L)
            timerSeconds -= 1
            if (timerSeconds == 0) timerRunning = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Stopwatch") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Timer") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Android Alarms") })
        }
        Spacer(Modifier.height(24.dp))
        when (tab) {
            0 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                val secs = swMillis / 1000
                val tenths = (swMillis % 1000) / 100
                Text(
                    text = "%02d:%02d.%d".format(secs / 60, secs % 60, tenths),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { swRunning = !swRunning }) { Text(if (swRunning) "Pause" else "Start") }
                    OutlinedButton(onClick = { swRunning = false; swMillis = 0L }) { Text("Reset") }
                }
            }
            1 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "%02d:%02d".format(timerSeconds / 60, timerSeconds % 60),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { timerSeconds += 60 }) { Text("+1 min") }
                    FilledTonalButton(onClick = { timerSeconds += 300 }) { Text("+5 min") }
                    Button(onClick = { timerRunning = !timerRunning }) { Text(if (timerRunning) "Stop" else "Start") }
                    OutlinedButton(onClick = { timerRunning = false; timerSeconds = 300 }) { Text("Reset") }
                }
            }
            2 -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("System Alarms use Android's native Clock provider.", color = tokens.textSecondary)
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }) {
                    Icon(Icons.Rounded.Alarm, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Android Alarms")
                }
            }
        }
    }
}
