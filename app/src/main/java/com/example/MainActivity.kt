package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.ui.navigation.MainAppLayout
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PlantiaViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel = ViewModelProvider(
        this,
        ViewModelProvider.AndroidViewModelFactory.getInstance(application)
      )[PlantiaViewModel::class.java]

      val isDark by viewModel.isDarkTheme.collectAsState()

      MyApplicationTheme(darkTheme = isDark) {
        MainAppLayout(viewModel = viewModel)
      }
    }
  }
}
