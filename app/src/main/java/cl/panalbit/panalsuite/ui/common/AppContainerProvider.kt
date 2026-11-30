package cl.panalbit.panalsuite.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import cl.panalbit.panalsuite.AppContainer
import cl.panalbit.panalsuite.PanalApp

@Composable
fun rememberAppContainer(): AppContainer {
    val context = LocalContext.current
    return remember { (context.applicationContext as PanalApp).container }
}
