package com.personal.todonote

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.todonote.ui.screens.MainScreen
import com.personal.todonote.ui.theme.TodoNoteTheme
import com.personal.todonote.ui.viewmodel.MainViewModel
import com.personal.todonote.util.NotificationHelper
import com.personal.todonote.widget.TodoWidgetProvider

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully on next notification action */ }

    override fun onResume() {
        super.onResume()
        TodoWidgetProvider.refreshAll(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.canPostNotifications(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            TodoNoteTheme {
                val mainViewModel: MainViewModel = viewModel()
                MainScreen(
                    viewModel = mainViewModel,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }
}
