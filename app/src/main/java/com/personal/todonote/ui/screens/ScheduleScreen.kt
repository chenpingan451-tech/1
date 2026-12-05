package com.personal.todonote.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.personal.todonote.R
import com.personal.todonote.data.model.CourseItem
import com.personal.todonote.data.prefs.ScheduleSettings
import com.personal.todonote.ui.theme.AccentRed
import com.personal.todonote.ui.theme.AppBackground
import com.personal.todonote.ui.theme.CardSurface
import com.personal.todonote.ui.theme.DividerLight
import com.personal.todonote.ui.theme.PrimaryBlue
import com.personal.todonote.ui.theme.PrimaryBlueSoft
import com.personal.todonote.ui.theme.TextPrimary
import com.personal.todonote.ui.theme.TextSecondary
import com.personal.todonote.util.OcrCourseCandidate
import com.personal.todonote.util.WeekCalculator
import com.personal.todonote.util.WeekInfo
import java.io.File

private val COURSE_COLORS = listOf(
    0xFF3B82F6,
    0xFF10B981,
    0xFFF59E0B,
    0xFF8B5CF6,
    0xFFEC4899,
    0xFF06B6D4,
    0xFFEF4444,
    0xFF6366F1
)

@Composable
fun ScheduleScreen(
    courses: List<CourseItem>,
    settings: ScheduleSettings,
    weekInfo: WeekInfo,
    ocrCandidates: List<OcrCourseCandidate>?,
    ocrTargetWeekType: Int,
    isOcrLoading: Boolean,
    onSetMode: (Int) -> Unit,
    onImportScheduleImage: (isOddWeek: Boolean, uri: Uri) -> Unit,
    onRunOcr: (isOddWeek: Boolean) -> Unit,
    onConfirmOcr: (List<OcrCourseCandidate>, Int, Boolean) -> Unit,
    onDismissOcr: () -> Unit,
    onSaveCourse: (CourseItem) -> Unit,
    onDeleteCourse: (CourseItem) -> Unit
) {
    var viewingOddWeek by remember { mutableStateOf(weekInfo.isOddWeek) }
    LaunchedEffect(weekInfo.isOddWeek) {
        viewingOddWeek = weekInfo.isOddWeek
    }

    var editingCourse by remember { mutableStateOf<CourseItem?>(null) }
    var showAddCourseDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onImportScheduleImage(viewingOddWeek, uri)
        }
    }

    Scaffold(
        containerColor = AppBackground,
        floatingActionButton = {
            if (settings.scheduleMode == 1) {
                FloatingActionButton(
                    onClick = { showAddCourseDialog = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "添加课程")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "双周课表",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "当前第 ${weekInfo.weekNumber} 周 · ${weekInfo.parityLabel}",
                        fontSize = 12.sp,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardSurface,
                    shadowElevation = 1.dp
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        ModePill(
                            label = "课表图",
                            iconRes = R.drawable.ic_photo,
                            selected = settings.scheduleMode == 0,
                            onClick = { onSetMode(0) }
                        )
                        ModePill(
                            label = "课程表",
                            iconRes = R.drawable.ic_grid,
                            selected = settings.scheduleMode == 1,
                            onClick = { onSetMode(1) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeekParityButton(
                    title = "奇数周（单周）",
                    isCurrentWeek = weekInfo.isOddWeek,
                    selected = viewingOddWeek,
                    modifier = Modifier.weight(1f),
                    onClick = { viewingOddWeek = true }
                )
                WeekParityButton(
                    title = "偶数周（双周）",
                    isCurrentWeek = !weekInfo.isOddWeek,
                    selected = !viewingOddWeek,
                    modifier = Modifier.weight(1f),
                    onClick = { viewingOddWeek = false }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (settings.scheduleMode == 0) {
                ScheduleImageModeView(
                    isOddWeek = viewingOddWeek,
                    imagePath = if (viewingOddWeek) settings.oddWeekImagePath else settings.evenWeekImagePath,
                    isOcrLoading = isOcrLoading,
                    onPickImage = { imagePicker.launch("image/*") },
                    onRunOcr = { onRunOcr(viewingOddWeek) }
                )
            } else {
                val targetParity = if (viewingOddWeek) 1 else 2
                val visibleCourses = remember(courses, targetParity) {
                    courses.filter { it.weekType == 0 || it.weekType == targetParity }
                }
                ScheduleGridModeView(
                    courses = visibleCourses,
                    highlightDay = if (viewingOddWeek == weekInfo.isOddWeek) weekInfo.todayDayOfWeek else -1,
                    onCourseClick = { editingCourse = it }
                )
            }
        }
    }

    if (showAddCourseDialog || editingCourse != null) {
        CourseEditorDialog(
            initial = editingCourse,
            defaultWeekType = if (viewingOddWeek) 1 else 2,
            onDismiss = {
                showAddCourseDialog = false
                editingCourse = null
            },
            onSave = { course ->
                onSaveCourse(course)
                showAddCourseDialog = false
                editingCourse = null
            },
            onDelete = editingCourse?.let { target ->
                {
                    onDeleteCourse(target)
                    editingCourse = null
                }
            }
        )
    }

    if (ocrCandidates != null) {
        OcrReviewDialog(
            initialCandidates = ocrCandidates,
            targetWeekType = ocrTargetWeekType,
            onDismiss = onDismissOcr,
            onConfirm = { list, replaceOld -> onConfirmOcr(list, ocrTargetWeekType, replaceOld) }
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) PrimaryBlue else Color.Transparent,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) Color.White else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) Color.White else TextSecondary
            )
        }
    }
}

@Composable
private fun WeekParityButton(
    title: String,
    isCurrentWeek: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PrimaryBlue else CardSurface,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = if (selected) Color.White else TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (isCurrentWeek) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) Color.White.copy(alpha = 0.22f) else PrimaryBlueSoft
                ) {
                    Text(
                        text = "本周",
                        color = if (selected) Color.White else PrimaryBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleImageModeView(
    isOddWeek: Boolean,
    imagePath: String?,
    isOcrLoading: Boolean,
    onPickImage: () -> Unit,
    onRunOcr: () -> Unit
) {
    val weekLabel = if (isOddWeek) "单周（奇数周）" else "双周（偶数周）"
    var scale by remember(imagePath) { mutableFloatStateOf(1f) }
    var offset by remember(imagePath) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface)
        ) {
            val file = imagePath?.let { File(it) }
            if (file != null && file.exists()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .pointerInput(imagePath) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                offset = if (newScale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = file,
                        contentDescription = "${weekLabel}课表图片",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )

                    if (scale > 1.05f) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clickable {
                                    scale = 1f
                                    offset = Offset.Zero
                                }
                        ) {
                            Text(
                                text = "重置缩放",
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_photo),
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "尚未导入${weekLabel}课表图",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "建议裁剪掉多余状态栏后导入\n识别转课表会更精准",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPickImage,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (imagePath == null) "导入${if (isOddWeek) "单周" else "双周"}图"
                    else "更换${if (isOddWeek) "单周" else "双周"}图",
                    fontSize = 13.sp
                )
            }

            OutlinedButton(
                onClick = onRunOcr,
                enabled = imagePath != null && !isOcrLoading,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isOcrLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(17.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isOcrLoading) "离线识别中..." else "离线识别转课表", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ScheduleGridModeView(
    courses: List<CourseItem>,
    highlightDay: Int,
    onCourseClick: (CourseItem) -> Unit
) {
    val rowHeight = 56.dp
    val totalSections = 12

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            Box(modifier = Modifier.width(28.dp))
            for (day in 1..7) {
                val isToday = day == highlightDay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isToday) PrimaryBlueSoft else Color.Transparent)
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = WeekCalculator.dayName(day),
                        fontSize = 12.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) PrimaryBlue else TextSecondary
                    )
                }
            }
        }

        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(CardSurface)
                .verticalScroll(scrollState)
        ) {
            val totalHeight = rowHeight * totalSections

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
            ) {
                Column(modifier = Modifier.width(28.dp)) {
                    for (sec in 1..totalSections) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(rowHeight)
                                .border(0.5.dp, DividerLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "$sec", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                for (day in 1..7) {
                    val dayCourses = courses.filter { it.dayOfWeek == day }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (day == highlightDay) PrimaryBlueSoft.copy(alpha = 0.25f) else Color.Transparent)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            for (sec in 1..totalSections) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(rowHeight)
                                        .border(0.5.dp, DividerLight.copy(alpha = 0.6f))
                                )
                            }
                        }

                        dayCourses.forEach { course ->
                            val start = course.startSection.coerceIn(1, totalSections)
                            val end = course.endSection.coerceIn(start, totalSections)
                            val span = (end - start + 1).coerceAtLeast(1)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = rowHeight * (start - 1))
                                    .height(rowHeight * span)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(course.colorHex))
                                    .clickable { onCourseClick(course) }
                                    .padding(4.dp)
                            ) {
                                Column {
                                    Text(
                                        text = course.name,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 13.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (course.location.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "@${course.location}",
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseEditorDialog(
    initial: CourseItem?,
    defaultWeekType: Int,
    onDismiss: () -> Unit,
    onSave: (CourseItem) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: 1) }
    var startSection by remember { mutableIntStateOf(initial?.startSection ?: 1) }
    var endSection by remember { mutableIntStateOf(initial?.endSection ?: 2) }
    var weekType by remember { mutableIntStateOf(initial?.weekType ?: defaultWeekType) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: COURSE_COLORS.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "添加课程" else "编辑课程") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("课程名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("教室地点（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("任课老师（选填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("单双周属性", fontSize = 13.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = weekType == 0,
                        onClick = { weekType = 0 },
                        label = { Text("每周") }
                    )
                    FilterChip(
                        selected = weekType == 1,
                        onClick = { weekType = 1 },
                        label = { Text("仅单周") }
                    )
                    FilterChip(
                        selected = weekType == 2,
                        onClick = { weekType = 2 },
                        label = { Text("仅双周") }
                    )
                }

                Text("星期：${WeekCalculator.dayName(dayOfWeek)}", fontSize = 13.sp, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (d in 1..7) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (dayOfWeek == d) PrimaryBlue else AppBackground,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { dayOfWeek = d }
                        ) {
                            Text(
                                text = WeekCalculator.dayName(d).removePrefix("周"),
                                color = if (dayOfWeek == d) Color.White else TextPrimary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("节次：第 $startSection - $endSection 节", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            if (startSection > 1) {
                                startSection--
                                if (endSection < startSection) endSection = startSection
                            }
                        }) { Text("起-") }
                        OutlinedButton(onClick = {
                            if (startSection < 12) {
                                startSection++
                                if (endSection < startSection) endSection = startSection
                            }
                        }) { Text("起+") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            if (endSection > startSection) endSection--
                        }) { Text("止-") }
                        OutlinedButton(onClick = {
                            if (endSection < 12) endSection++
                        }) { Text("止+") }
                    }
                }

                Text("卡片颜色", fontSize = 13.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    COURSE_COLORS.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (colorHex == hex) Modifier.border(2.dp, TextPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            (initial ?: CourseItem(name = name.trim())).copy(
                                name = name.trim(),
                                location = location.trim(),
                                teacher = teacher.trim(),
                                dayOfWeek = dayOfWeek,
                                startSection = startSection,
                                endSection = endSection.coerceAtLeast(startSection),
                                weekType = weekType,
                                colorHex = colorHex
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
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
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun OcrReviewDialog(
    initialCandidates: List<OcrCourseCandidate>,
    targetWeekType: Int,
    onDismiss: () -> Unit,
    onConfirm: (List<OcrCourseCandidate>, Boolean) -> Unit
) {
    var items by remember(initialCandidates) { mutableStateOf(initialCandidates) }
    var replaceOld by remember { mutableStateOf(true) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    val weekLabel = if (targetWeekType == 1) "单周（奇数周）" else "双周（偶数周）"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("离线识别结果校对")
                Text(
                    text = "按列切分聚合共 ${items.size} 门课 · 点右侧铅笔可微调",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { replaceOld = !replaceOld }
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = replaceOld, onCheckedChange = { replaceOld = it })
                    Text(
                        text = "导入前清空原「${weekLabel}」课表（避免重叠）",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items, key = { _, item -> item.id }) { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppBackground
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { checked ->
                                        items = items.toMutableList().also {
                                            it[idx] = item.copy(selected = checked)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    val locText = if (item.location.isNotBlank()) " · ${item.location}" else ""
                                    Text(
                                        text = "${WeekCalculator.dayName(item.dayOfWeek)} 第${item.startSection}-${item.endSection}节$locText",
                                        fontSize = 11.sp,
                                        color = PrimaryBlue
                                    )
                                }
                                IconButton(
                                    onClick = { editingIndex = idx },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "编辑",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(items, replaceOld) }) {
                Text("导入所选 (${items.count { it.selected }})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )

    editingIndex?.let { idx ->
        val current = items.getOrNull(idx)
        if (current != null) {
            var editName by remember(current) { mutableStateOf(current.name) }
            var editLoc by remember(current) { mutableStateOf(current.location) }
            var editDay by remember(current) { mutableIntStateOf(current.dayOfWeek) }
            var editStart by remember(current) { mutableIntStateOf(current.startSection) }
            var editEnd by remember(current) { mutableIntStateOf(current.endSection) }

            AlertDialog(
                onDismissRequest = { editingIndex = null },
                title = { Text("微调识别项") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("课程名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editLoc,
                            onValueChange = { editLoc = it },
                            label = { Text("教室地点") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (d in 1..7) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (editDay == d) PrimaryBlue else AppBackground,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editDay = d }
                                ) {
                                    Text(
                                        text = WeekCalculator.dayName(d).removePrefix("周"),
                                        color = if (editDay == d) Color.White else TextPrimary,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("第 $editStart - $editEnd 节", fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { if (editStart > 1) editStart-- }) { Text("起-") }
                                OutlinedButton(onClick = {
                                    if (editStart < 12) {
                                        editStart++
                                        if (editEnd < editStart) editEnd = editStart
                                    }
                                }) { Text("起+") }
                                OutlinedButton(onClick = { if (editEnd > editStart) editEnd-- }) { Text("止-") }
                                OutlinedButton(onClick = { if (editEnd < 12) editEnd++ }) { Text("止+") }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        items = items.toMutableList().also {
                            it[idx] = current.copy(
                                name = editName.trim(),
                                location = editLoc.trim(),
                                dayOfWeek = editDay,
                                startSection = editStart,
                                endSection = editEnd.coerceAtLeast(editStart)
                            )
                        }
                        editingIndex = null
                    }) { Text("确定") }
                },
                dismissButton = {
                    TextButton(onClick = { editingIndex = null }) { Text("取消") }
                }
            )
        }
    }
}
