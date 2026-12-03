package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.myapplication.navigation.AppNav
import com.example.myapplication.ui.theme.MasterMartiniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MasterApp).container
        setContent {
            val darkPref by container.session.darkMode.collectAsState(initial = null)
            MasterMartiniTheme(darkTheme = darkPref ?: false) {
                Surface(Modifier.fillMaxSize()) { AppNav(container) }
            }
        }
    }
}
