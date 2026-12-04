package com.geoakses.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.geoakses.app.ui.navigation.NavGraph
import com.geoakses.app.ui.theme.GeoAksesTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { getSharedPreferences("geoakses_preferences", MODE_PRIVATE) }
            var darkTheme by remember { mutableStateOf(preferences.getBoolean("dark_theme", true)) }
            GeoAksesTheme(darkTheme = darkTheme) {
                MainApp(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { enabled ->
                        darkTheme = enabled
                        preferences.edit().putBoolean("dark_theme", enabled).apply()
                    }
                )
            }
        }
    }
}

@Composable
fun MainApp(darkTheme: Boolean, onDarkThemeChange: (Boolean) -> Unit) {
    val navController = rememberNavController()
    Surface(modifier = Modifier.fillMaxSize()) {
        NavGraph(
            navController = navController,
            darkTheme = darkTheme,
            onDarkThemeChange = onDarkThemeChange
        )
    }
}