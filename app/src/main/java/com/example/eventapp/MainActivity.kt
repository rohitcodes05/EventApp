package com.example.eventapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.example.eventapp.navigation.AppNavGraph
import com.example.eventapp.ui.theme.EventAppTheme
import com.example.eventapp.ui.theme.ThemeState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeState.loadTheme(this)
        enableEdgeToEdge()
        setContent {
            EventAppTheme(darkTheme = ThemeState.isDarkTheme.value) {
                val navController = rememberNavController()
                AppNavGraph(navController = navController)
            }
        }
    }
}
