package cl.panalbit.panalsuite.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Small colored label used for status and priority. The color change is animated. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    val animated by animateColorAsState(targetValue = color, label = "pillColor")
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = animated) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
