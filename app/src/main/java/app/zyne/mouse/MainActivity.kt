package app.zyne.mouse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import app.zyne.mouse.ui.ZyneApp
import app.zyne.mouse.ui.theme.ZyneTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ZyneViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.repo.refreshEngine()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZyneTheme {
                ZyneApp(viewModel)
            }
        }
    }
}
