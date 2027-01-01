package com.gymhelper.app

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.gymhelper.app.ui.GymHelperNavHost
import com.gymhelper.app.ui.theme.GymHelperTheme

/** AppCompat provides per-app language and the Light/Dark night mode on every Android version. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The volume keys set the media volume, which the gong plays at.
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            GymHelperTheme {
                GymHelperNavHost()
            }
        }
    }
}
