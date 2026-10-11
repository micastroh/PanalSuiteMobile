package cl.panalbit.panalsuite.ui.common

import androidx.annotation.ColorRes
import cl.panalbit.panalsuite.R
import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Status

fun Status.label(): String = when (this) {
    Status.NEW -> "Nueva"
    Status.ASSIGNED -> "Asignada"
    Status.IN_PROGRESS -> "En curso"
    Status.RESOLVED -> "Resuelta"
    Status.CLOSED -> "Cerrada"
}

@ColorRes
fun Status.colorRes(): Int = when (this) {
    Status.NEW -> R.color.status_new
    Status.ASSIGNED -> R.color.status_assigned
    Status.IN_PROGRESS -> R.color.status_in_progress
    Status.RESOLVED -> R.color.status_resolved
    Status.CLOSED -> R.color.status_closed
}

fun Priority.label(): String = when (this) {
    Priority.LOW -> "Baja"
    Priority.MEDIUM -> "Media"
    Priority.HIGH -> "Alta"
    Priority.CRITICAL -> "Crítica"
}

@ColorRes
fun Priority.colorRes(): Int = when (this) {
    Priority.LOW -> R.color.priority_low
    Priority.MEDIUM -> R.color.priority_medium
    Priority.HIGH -> R.color.priority_high
    Priority.CRITICAL -> R.color.priority_critical
}

fun String.toDisplayDate(): String = replace('T', ' ')