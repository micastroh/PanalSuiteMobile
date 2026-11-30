package cl.panalbit.panalsuite.ui.common

import androidx.compose.ui.graphics.Color
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Status

fun Status.label(): String = when (this) {
    Status.NEW -> "Nueva"
    Status.ASSIGNED -> "Asignada"
    Status.IN_PROGRESS -> "En curso"
    Status.RESOLVED -> "Resuelta"
    Status.CLOSED -> "Cerrada"
}

fun Status.color(): Color = when (this) {
    Status.NEW -> Color(0xFF1565C0)
    Status.ASSIGNED -> Color(0xFF6A1B9A)
    Status.IN_PROGRESS -> Color(0xFF00838F)
    Status.RESOLVED -> Color(0xFF2E7D32)
    Status.CLOSED -> Color(0xFF616161)
}

fun Priority.label(): String = when (this) {
    Priority.LOW -> "Baja"
    Priority.MEDIUM -> "Media"
    Priority.HIGH -> "Alta"
    Priority.CRITICAL -> "Crítica"
}

fun Priority.color(): Color = when (this) {
    Priority.LOW -> Color(0xFF546E7A)
    Priority.MEDIUM -> Color(0xFFB26A00)
    Priority.HIGH -> Color(0xFFE65100)
    Priority.CRITICAL -> Color(0xFFB71C1C)
}

fun String.toDisplayDate(): String = replace('T', ' ')
