package cl.panalbit.panalsuite.domain

enum class FieldError { EMPTY, INVALID_EMAIL, TOO_SHORT }

object Validators {
    const val MAX_EMAIL_LENGTH = 60
    const val MAX_PASSWORD_LENGTH = 32
    const val MIN_PASSWORD_LENGTH = 8

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")

    /** Whitelist: solo caracteres válidos en un correo. */
    fun filterEmail(value: String): String =
        value.filter { it.isLetterOrDigit() && it.code < 128 || it in "@._+-" }

    /** Sin espacios ni caracteres de control. */
    fun filterPassword(value: String): String =
        value.filter { !it.isWhitespace() && !it.isISOControl() }

    fun validateEmail(value: String): FieldError? = when {
        value.isBlank() -> FieldError.EMPTY
        !EMAIL_REGEX.matches(value) -> FieldError.INVALID_EMAIL
        else -> null
    }

    fun validatePassword(value: String): FieldError? = when {
        value.isEmpty() -> FieldError.EMPTY
        value.length < MIN_PASSWORD_LENGTH -> FieldError.TOO_SHORT
        else -> null
    }
}