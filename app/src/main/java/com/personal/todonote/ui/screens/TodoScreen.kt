package com.personal.todonote.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.todonote.R
import com.personal.todonote.data.model.TodoItem
import com.personal.todonote.ui.theme.AccentAmber
import com.personal.todonote.ui.theme.AccentAmberSoft
import com.personal.todonote.ui.theme.AccentGreen
import com.personal.todonote.ui.theme.AccentGreenSoft
import com.personal.todonote.ui.theme.AccentRed
import com.personal.todonote.ui.theme.AppBackground
import com.personal.todonote.ui.theme.CardSurface
import com.personal.todonote.ui.theme.PrimaryBlue
import com.personal.todonote.ui.theme.PrimaryBlueSoft
import com.personal.todonote.ui.theme.TextPrimary
import com.personal.todonote.ui.theme.TextSecondary
import com.personal.todonote.util.BarcodeGenerator
import com.personal.todonote.util.WeekInfo
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DEFAULT_TAGS = listOf("全部", "便签", "取件码", "取餐码", "学习", "生活")

/**
 * Smart 1-line quick parser (100% offline):
 * - "蜜雪冰城 4567" -> title="蜜雪冰城", content="4567", tag="取餐码"
 * - "菜鸟驿站 1-2-3045" -> title="菜鸟驿站", content="1-2-3045", tag="取件码"
 * - "交高数作业" -> title="交高数作业", content="", tag=selectedTag (or "便签")
 */
private fun parseQuickInput(raw: String, currentTagFilter: String): TodoItem {
    val trimmed = raw.trim()
    val fallbackTag = if (currentTagFilter == "全部") "便签" else currentTagFilter
    val codeSplit = Regex("^(.+?)\\s+([A-Za-z0-9#-]{2,18})$").find(trimmed)
    if (codeSplit != null) {
        val left = codeSplit.groupValues[1].trim()
        val right = codeSplit.groupValues[2].trim()
        val inferredTag = when {
            left.contains("快递") || left.contains("驿站") || left.contains("菜鸟") ||
                left.contains("丰巢") || right.contains("-") -> "取件码"
            left.contains("茶") || left.contains("咖啡") || left.contains("冰城") ||
                left.contains("麦当劳") || left.contains("肯德基") || left.contains("外卖") -> "取餐码"
            else -> fallbackTag
        }
        return TodoItem(title = left, content = right, tag = inferredTag)
    }
    return TodoItem(title = trimmed, content = "", tag = fallbackTag)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    todos: List<TodoItem>,
    weekInfo: WeekInfo,
    onSaveTodo: (TodoItem) -> Unit,
    onToggleComplete: (TodoItem) -> Unit,
    onTogglePin: (TodoItem) -> Unit,
    onDeleteTodo: (TodoItem) -> Unit,
    onNavigateToSchedule: () -> Unit
) {
    var selectedTag by remember { mutableStateOf("全部") }
    var quickText by remember { mutableStateOf("") }
    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var qrPreviewTodo by remember { mutableStateOf<TodoItem?>(null) }

    val pendingCount = todos.count { !it.isCompleted }
    val filteredTodos = remember(todos, selectedTag) {
        if (selectedTag == "全部") todos else todos.filter { it.tag == selectedTag }
    }

    fun submitQuickNote() {
        if (quickText.isBlank()) return
        onSaveTodo(parseQuickInput(quickText, selectedTag))
        quickText = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$pendingCount 待办",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "底部一行速记 · 右滑完成 · 左滑删除",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PrimaryBlueSoft,
                modifier = Modifier.clickable { onNavigateToSchedule() }
            ) {
                Text(
                    text = "第${weekInfo.weekNumber}周 · ${weekInfo.parityShort}",
                    color = PrimaryBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Tag Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DEFAULT_TAGS) { tag ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { selectedTag = tag },
                    label = { Text(tag, fontSize = 13.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main List
        Box(modifier = Modifier.weight(1f)) {
            if (filteredTodos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("暂无便签或待办", fontSize = 16.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "直接在下方输入，例如「菜鸟驿站 1-2-3045」回车即存",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTodos, key = { it.id }) { item ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        onToggleComplete(item)
                                        false
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        onDeleteTodo(item)
                                        true
                                    }
                                    SwipeToDismissBoxValue.Settled -> false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val direction = dismissState.dismissDirection
                                val bgColor = when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> PrimaryBlue
                                    SwipeToDismissBoxValue.EndToStart -> AccentRed
                                    else -> Color.Transparent
                                }
                                val align = when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                    else -> Alignment.CenterEnd
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(bgColor)
                                        .padding(horizontal = 24.dp),
                                    contentAlignment = align
                                ) {
                                    Icon(
                                        imageVector = if (direction == SwipeToDismissBoxValue.StartToEnd)
                                            Icons.Default.Check else Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        ) {
                            TodoCard(
                                item = item,
                                onClick = { editingTodo = item },
                                onToggleComplete = { onToggleComplete(item) },
                                onTogglePin = { onTogglePin(item) },
                                onShowQr = { qrPreviewTodo = item }
                            )
                        }
                    }
                }
            }
        }

        // Inline Quick-Add Bar (zero-dialog fast note capture!)
        Surface(
            color = CardSurface,
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showDetailDialog = true },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "完整编辑",
                        tint = PrimaryBlue
                    )
                }

                OutlinedTextField(
                    value = quickText,
                    onValueChange = { quickText = it },
                    placeholder = {
                        Text(
                            text = "快速记一条（如：蜜雪冰城 4567）",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = Color(0xFFE5E7EB),
                        focusedContainerColor = AppBackground,
                        unfocusedContainerColor = AppBackground
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitQuickNote() }),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = CircleShape,
                    color = if (quickText.isNotBlank()) PrimaryBlue else Color(0xFFD1D5DB),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(enabled = quickText.isNotBlank()) { submitQuickNote() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "保存",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDetailDialog || editingTodo != null) {
        TodoEditorDialog(
            initial = editingTodo,
            prefillTitle = if (editingTodo == null) quickText.trim() else "",
            onDismiss = {
                showDetailDialog = false
                editingTodo = null
            },
            onSave = { item ->
                onSaveTodo(item)
                if (editingTodo == null) quickText = ""
                showDetailDialog = false
                editingTodo = null
            },
            onDelete = editingTodo?.let { target ->
                {
                    onDeleteTodo(target)
                    editingTodo = null
                }
            }
        )
    }

    qrPreviewTodo?.let { item ->
        TodoQrDialog(
            title = item.title,
            qrContent = item.qrContent,
            onDismiss = { qrPreviewTodo = null }
        )
    }
}

@Composable
private fun TodoCard(
    item: TodoItem,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onTogglePin: () -> Unit,
    onShowQr: () -> Unit
) {
    val isCodeStyle = item.content.isNotBlank() && item.content.length <= 16 && !item.content.contains("\n")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (item.isCompleted) PrimaryBlue else Color(0xFFE5E7EB))
                    .clickable { onToggleComplete() },
                contentAlignment = Alignment.Center
            ) {
                if (item.isCompleted) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "已完成",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (item.isCompleted) TextSecondary else TextPrimary,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.content,
                        fontSize = if (isCodeStyle) 22.sp else 13.sp,
                        fontWeight = if (isCodeStyle) FontWeight.Bold else FontWeight.Normal,
                        color = if (item.isCompleted) TextSecondary else TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AccentGreenSoft,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = item.tag,
                            color = AccentGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (item.reminderTimeMillis != null && !item.isCompleted) {
                        val timeStr = remember(item.reminderTimeMillis) {
                            Instant.ofEpochMilli(item.reminderTimeMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
                        }
                        Surface(
                            color = AccentAmberSoft,
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = AccentAmber,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(timeStr, color = AccentAmber, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            if (item.qrContent.isNotBlank()) {
                IconButton(onClick = onShowQr) {
                    Icon(
                        painter = painterResource(R.drawable.ic_qr),
                        contentDescription = "显示二维码",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!item.isCompleted) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pin),
                        contentDescription = "置顶到通知栏",
                        tint = if (item.isPinnedToNotification) PrimaryBlue else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TodoEditorDialog(
    initial: TodoItem?,
    prefillTitle: String,
    onDismiss: () -> Unit,
    onSave: (TodoItem) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: prefillTitle) }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var tag by remember { mutableStateOf(initial?.tag ?: "便签") }
    var qrContent by remember { mutableStateOf(initial?.qrContent ?: "") }
    var isPinned by remember { mutableStateOf(initial?.isPinnedToNotification ?: false) }
    var reminderMillis by remember { mutableStateOf(initial?.reminderTimeMillis) }

    val tags = listOf("便签", "取件码", "取餐码", "学习", "生活")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "详细便签 / 待办" else "编辑便签 / 待办") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("标题") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("内容 / 取件码（短文本自动大字号）") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("分类标签", fontSize = 13.sp, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tags) { t ->
                        FilterChip(
                            selected = tag == t,
                            onClick = { tag = t },
                            label = { Text(t, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = qrContent,
                    onValueChange = { qrContent = it },
                    label = { Text("关联二维码内容（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("定时提醒（选填）", fontSize = 13.sp, color = TextSecondary)
                if (reminderMillis != null) {
                    val formatted = Instant.ofEpochMilli(reminderMillis!!)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    Text("已设提醒：$formatted", fontSize = 12.sp, color = PrimaryBlue)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        OutlinedButton(onClick = {
                            reminderMillis = System.currentTimeMillis() + 15 * 60_000L
                        }) { Text("15分钟后", fontSize = 12.sp) }
                    }
                    item {
                        OutlinedButton(onClick = {
                            reminderMillis = System.currentTimeMillis() + 60 * 60_000L
                        }) { Text("1小时后", fontSize = 12.sp) }
                    }
                    item {
                        OutlinedButton(onClick = {
                            val tonight = LocalDate.now().atTime(LocalTime.of(20, 0))
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            reminderMillis = if (tonight > System.currentTimeMillis()) tonight
                            else LocalDate.now().plusDays(1).atTime(LocalTime.of(20, 0))
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }) { Text("今晚20:00", fontSize = 12.sp) }
                    }
                    item {
                        OutlinedButton(onClick = {
                            reminderMillis = LocalDate.now().plusDays(1).atTime(LocalTime.of(8, 0))
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }) { Text("明早8:00", fontSize = 12.sp) }
                    }
                    if (reminderMillis != null) {
                        item {
                            TextButton(onClick = { reminderMillis = null }) {
                                Text("清除", color = AccentRed, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("置顶到通知栏常驻", fontSize = 14.sp)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            (initial ?: TodoItem(title = title.trim())).copy(
                                title = title.trim(),
                                content = content.trim(),
                                tag = tag,
                                qrContent = qrContent.trim(),
                                isPinnedToNotification = isPinned,
                                reminderTimeMillis = reminderMillis
                            )
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除", color = AccentRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
}

@Composable
private fun TodoQrDialog(
    title: String,
    qrContent: String,
    onDismiss: () -> Unit
) {
    val bitmap: Bitmap? = remember(qrContent) {
        BarcodeGenerator.generateQrCode(qrContent, 640)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "二维码",
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(qrContent, fontSize = 13.sp, color = TextSecondary)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("关闭") }
        }
    )
}
