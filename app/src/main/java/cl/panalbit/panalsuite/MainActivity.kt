package cl.panalbit.panalsuite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import cl.panalbit.panalsuite.ui.common.rememberAppContainer
import cl.panalbit.panalsuite.ui.navigation.PanalNavHost
import cl.panalbit.panalsuite.ui.theme.PanalSuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PanalSuiteTheme {
                PanalNavHost(rememberAppContainer())
            }
        }
    }
}
