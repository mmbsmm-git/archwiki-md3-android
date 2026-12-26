package dev.yuanbao.archwiki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.yuanbao.archwiki.ui.ArchWikiApp
import dev.yuanbao.archwiki.ui.WikiViewModel
import dev.yuanbao.archwiki.ui.theme.ArchWikiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val vm: WikiViewModel = viewModel()
            ArchWikiTheme(settings = vm.settings) {
                ArchWikiApp(vm)
            }
        }
    }
}
