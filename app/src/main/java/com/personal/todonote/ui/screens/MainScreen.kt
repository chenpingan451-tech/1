package com.personal.todonote.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.personal.todonote.R
import com.personal.todonote.ui.theme.AppBackground
import com.personal.todonote.ui.viewmodel.MainViewModel

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val todos by viewModel.todos.collectAsState()
    val walletCards by viewModel.walletCards.collectAsState()
    val courses by viewModel.courses.collectAsState()
    val scheduleSettings by viewModel.scheduleSettings.collectAsState()
    val weekInfo by viewModel.weekInfo.collectAsState()
    val ocrCandidates by viewModel.ocrCandidates.collectAsState()
    val ocrTargetWeekType by viewModel.ocrTargetWeekType.collectAsState()
    val isOcrLoading by viewModel.isOcrLoading.collectAsState()
    val message by viewModel.message.collectAsState()

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = "待办") },
                    label = { Text("待办") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "课表") },
                    label = { Text("课表") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_wallet),
                            contentDescription = "卡包",
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text("卡包") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "设置") },
                    label = { Text("设置") }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> TodoScreen(
                    todos = todos,
                    weekInfo = weekInfo,
                    onSaveTodo = viewModel::saveTodo,
                    onToggleComplete = viewModel::toggleTodoCompleted,
                    onTogglePin = viewModel::togglePinToNotification,
                    onDeleteTodo = viewModel::deleteTodo,
                    onNavigateToSchedule = { selectedTab = 1 }
                )
                1 -> ScheduleScreen(
                    courses = courses,
                    settings = scheduleSettings,
                    weekInfo = weekInfo,
                    ocrCandidates = ocrCandidates,
                    ocrTargetWeekType = ocrTargetWeekType,
                    isOcrLoading = isOcrLoading,
                    onSetMode = viewModel::setScheduleMode,
                    onImportScheduleImage = viewModel::importScheduleImage,
                    onRunOcr = viewModel::runOfflineOcrOnScheduleImage,
                    onConfirmOcr = viewModel::confirmImportOcrCandidates,
                    onDismissOcr = viewModel::dismissOcrDialog,
                    onSaveCourse = viewModel::saveCourse,
                    onDeleteCourse = viewModel::deleteCourse
                )
                2 -> WalletScreen(
                    cards = walletCards,
                    onSaveCard = viewModel::saveWalletCard,
                    onSaveImageCard = viewModel::saveWalletImageCard,
                    onDeleteCard = viewModel::deleteWalletCard
                )
                3 -> SettingsScreen(
                    settings = scheduleSettings,
                    weekInfo = weekInfo,
                    onSetSemesterStart = viewModel::setSemesterStartEpochDay,
                    onExportBackup = viewModel::exportBackup,
                    onImportBackup = viewModel::importBackup,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
        }
    }
}
