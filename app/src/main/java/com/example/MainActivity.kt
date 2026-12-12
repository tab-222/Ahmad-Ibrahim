package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.navigation.StreetAnimalRescueApp
import com.example.ui.viewmodel.RescueViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: RescueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StreetAnimalRescueApp(viewModel = viewModel)
        }
    }
}
