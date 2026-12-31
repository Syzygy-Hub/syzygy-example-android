package com.syzygyhub.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.navigation.AppNavigation
import com.syzygyhub.example.theme.AppTheme
import com.syzygyhub.example.theme.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val host = (application as SyzygyExampleApplication).host

        setContent {
            val appearance by host.appearance.current.collectAsStateWithLifecycle()
            val dark = isDark(appearance)
            // The system bar icons follow the chosen theme, not only the system setting.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            AppTheme(appearance) {
                AppNavigation(host)
            }
        }
    }
}
