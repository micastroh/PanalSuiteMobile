package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.domain.FieldError
import cl.panalbit.panalsuite.domain.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test fun validEmailHasNoError() = assertNull(Validators.validateEmail("isidora@demo.cl"))
    @Test fun blankEmailIsEmptyError() = assertEquals(FieldError.EMPTY, Validators.validateEmail("  "))
    @Test fun emailWithoutDomainIsInvalid() = assertEquals(FieldError.INVALID_EMAIL, Validators.validateEmail("isidora@"))
    @Test fun shortPasswordIsTooShort() = assertEquals(FieldError.TOO_SHORT, Validators.validatePassword("abc"))
    @Test fun emptyPasswordIsEmptyError() = assertEquals(FieldError.EMPTY, Validators.validatePassword(""))
    @Test fun validPasswordHasNoError() = assertNull(Validators.validatePassword("Demo1234"))

    @Test fun emailFilterRemovesSpacesAndSymbols() =
        assertEquals("a@b.cl", Validators.filterEmail("a @b<>.cl"))

    @Test fun emailFilterKeepsAllowedSymbols() =
        assertEquals("a.b_c+d-e@x.cl", Validators.filterEmail("a.b_c+d-e@x.cl"))

    @Test fun passwordFilterRemovesWhitespace() =
        assertEquals("ab12", Validators.filterPassword("a b\t1\n2"))
}
