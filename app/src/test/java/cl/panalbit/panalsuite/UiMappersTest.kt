package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.domain.Priority
import cl.panalbit.panalsuite.domain.Status
import cl.panalbit.panalsuite.ui.common.label
import cl.panalbit.panalsuite.ui.common.toDisplayDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UiMappersTest {

    @Test fun statusLabelsAreInSpanish() {
        assertEquals("Nueva", Status.NEW.label())
        assertEquals("Asignada", Status.ASSIGNED.label())
        assertEquals("En curso", Status.IN_PROGRESS.label())
        assertEquals("Resuelta", Status.RESOLVED.label())
        assertEquals("Cerrada", Status.CLOSED.label())
    }

    @Test fun priorityLabelsAreInSpanish() {
        assertEquals("Baja", Priority.LOW.label())
        assertEquals("Media", Priority.MEDIUM.label())
        assertEquals("Alta", Priority.HIGH.label())
        assertEquals("Crítica", Priority.CRITICAL.label())
    }

    @Test fun displayDateReplacesTheSeparator() =
        assertEquals("2026-10-02 09:00", "2026-10-02T09:00".toDisplayDate())
}
