package fr.tirarc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fr.tirarc.app.cloud.Cloud
import fr.tirarc.app.ui.TirArcApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cloud.initialiser(this)
        enableEdgeToEdge()
        setContent { TirArcApp() }
    }
}
