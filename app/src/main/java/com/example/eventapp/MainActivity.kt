package com.example.eventapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.example.eventapp.navigation.AppNavGraph
import com.example.eventapp.ui.theme.EventAppTheme
import com.example.eventapp.ui.theme.ThemeState
import dagger.hilt.android.AndroidEntryPoint
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeState.loadTheme(context = this)
        askNotificationPermission()
        scheduleEventStatusChecker()
        enableEdgeToEdge()
        setContent {
            EventAppTheme(darkTheme = ThemeState.isDarkTheme.value) {
                val navController = rememberNavController()
                AppNavGraph(navController = navController)
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun scheduleEventStatusChecker() {
        val workRequest = PeriodicWorkRequestBuilder<EventStatusWorker>(15, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "event_status_checker",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}