package com.miguelcinsfran.chaja

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChajaTheme {
                PantallaPrincipal((application as ChajaApp).contenedor)
            }
        }
    }
}
