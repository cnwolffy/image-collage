package tech.honghu.image_collage

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import tech.honghu.image_collage.collage.CollageScreen
import tech.honghu.image_collage.ui.theme.ImagecollageTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ImagecollageTheme(darkTheme = true) {
                CollageScreen()
            }
        }
    }
}
