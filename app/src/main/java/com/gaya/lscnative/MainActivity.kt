package com.gaya.lscnative

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gaya.lscnative.di.AppGraph
import com.gaya.lscnative.ui.navigation.LscNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.get(applicationContext)
        enableEdgeToEdge()
        setContent {
            LscNavHost()
        }
    }
}
