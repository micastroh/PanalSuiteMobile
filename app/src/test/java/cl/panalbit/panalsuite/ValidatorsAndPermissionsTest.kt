package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.domain.FieldError
import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Role
import cl.panalbit.panalsuite.domain.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsAndPermissionsTest {

    @Test fun emailValido() = assertNull(Validators.validateEmail("isidora@demo.cl"))
    @Test fun emailVacio() = assertEquals(FieldError.EMPTY, Validators.validateEmail(""))
    @Test fun emailInvalido() = assertEquals(FieldError.INVALID_EMAIL, Validators.validateEmail("isidora@"))
    @Test fun passwordCorta() = assertEquals(FieldError.TOO_SHORT, Validators.validatePassword("abc"))
    @Test fun passwordValida() = assertNull(Validators.validatePassword("Demo1234"))
    @Test fun filtroEmailQuitaEspaciosYSimbolos() =
        assertEquals("a@b.cl", Validators.filterEmail("a @b<>.cl"))

    @Test fun soloSolicitanteYAdminCreanSolicitudes() {
        assertTrue(Permissions.canCreate(Role.REQUESTER))
        assertTrue(Permissions.canCreate(Role.ADMIN))
        assertFalse(Permissions.canCreate(Role.RESOLVER))
    }

    @Test fun soloResolutorYSupervisorCambianEstado() {
        assertTrue(Permissions.canResolve(Role.RESOLVER))
        assertTrue(Permissions.canResolve(Role.SUPERVISOR))
        assertFalse(Permissions.canResolve(Role.REQUESTER))
        assertFalse(Permissions.canResolve(Role.MANAGEMENT))
    }

    @Test fun soloSupervisorAsigna() {
        assertTrue(Permissions.canAssign(Role.SUPERVISOR))
        assertFalse(Permissions.canAssign(Role.RESOLVER))
    }
}
