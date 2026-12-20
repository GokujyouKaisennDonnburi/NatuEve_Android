package org.natuportal.natueve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.natuportal.natueve.ui.NatuEveApp
import org.natuportal.natueve.ui.theme.NatuEveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NatuEveTheme {
                NatuEveApp()
            }
        }
    }
}
