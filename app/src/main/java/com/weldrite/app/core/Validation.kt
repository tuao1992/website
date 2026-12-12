package com.weldrite.app.core

/** Why a form field was rejected; the UI maps each to a localized message. */
enum class FieldError { REQUIRED, TOO_LONG, INVALID_NAME, INVALID_PHONE, INVALID_EMAIL, INVALID_PINCODE, INVALID_GSTIN }

/** Input validation for every form in the app. Returns null when the value is acceptable. */
object Validation {
    private val NAME = Regex("""^[\p{L}][\p{L} .'\-]{1,59}$""")
    private val INDIAN_MOBILE = Regex("""^[6-9]\d{9}$""")
    private val EMAIL = Regex("""^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""")
    private val PINCODE = Regex("""^[1-9]\d{5}$""")
    // 2-digit state code, PAN (5 letters, 4 digits, 1 letter), entity number, 'Z', checksum.
    private val GSTIN = Regex("""^\d{2}[A-Z]{5}\d{4}[A-Z][1-9A-Z]Z[0-9A-Z]$""")

    const val MESSAGE_MAX = 1000
    const val TEXT_MAX = 120

    fun name(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        !NAME.matches(value.trim()) -> FieldError.INVALID_NAME
        else -> null
    }

    fun phone(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        !INDIAN_MOBILE.matches(nationalNumber(value)) -> FieldError.INVALID_PHONE
        else -> null
    }

    fun email(value: String, required: Boolean = false): FieldError? = when {
        value.isBlank() -> if (required) FieldError.REQUIRED else null
        value.length > TEXT_MAX || !EMAIL.matches(value.trim()) -> FieldError.INVALID_EMAIL
        else -> null
    }

    fun pincode(value: String, required: Boolean = false): FieldError? = when {
        value.isBlank() -> if (required) FieldError.REQUIRED else null
        !PINCODE.matches(value.trim()) -> FieldError.INVALID_PINCODE
        else -> null
    }

    fun gstin(value: String): FieldError? = when {
        value.isBlank() -> null
        !GSTIN.matches(value.trim().uppercase()) -> FieldError.INVALID_GSTIN
        else -> null
    }

    fun text(value: String, required: Boolean = false, max: Int = TEXT_MAX): FieldError? = when {
        value.isBlank() -> if (required) FieldError.REQUIRED else null
        value.trim().length > max -> FieldError.TOO_LONG
        else -> null
    }

    /** "+91 98765-43210", "098765 43210" and "9876543210" all give "9876543210". */
    fun nationalNumber(value: String): String {
        val digits = value.filter(Char::isDigit)
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
    }
}
