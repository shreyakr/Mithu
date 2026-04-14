package com.mithuseekho

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.mithuseekho.navigation.MithuNavGraph
import com.mithuseekho.ui.theme.MithuSeekhoTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MithuSeekhoTheme {
                val navController = rememberNavController()
                MithuNavGraph(navController = navController)
            }
        }
    }
}
