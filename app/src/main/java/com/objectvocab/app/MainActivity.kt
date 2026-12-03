package com.objectvocab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.objectvocab.app.ui.navigation.AppNavHost
import com.objectvocab.app.ui.theme.AIObjectVocabularyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AIObjectVocabularyTheme {
                AppNavHost()
            }
        }
    }
}
