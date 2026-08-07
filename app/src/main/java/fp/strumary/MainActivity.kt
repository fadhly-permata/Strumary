package fp.strumary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import fp.strumary.ui.navigation.StrumaryNavApp
import fp.strumary.ui.viewmodel.SongViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SongViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            StrumaryNavApp(viewModel = viewModel)
        }
    }
}
