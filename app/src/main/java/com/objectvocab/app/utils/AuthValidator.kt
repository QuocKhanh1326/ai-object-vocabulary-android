package com.objectvocab.app.utils

enum class PasswordStrength(val label: String, val progress: Float) {
    NONE("", 0f),
    WEAK("Yếu", 0.33f),
    MEDIUM("Trung bình", 0.66f),
    STRONG("Mạnh", 1f)
}

object AuthValidator {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9](?:[A-Za-z0-9._%+-]{0,62}[A-Za-z0-9])?@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*\\.[A-Za-z]{2,12}$"
    )

    private val NAME_REGEX = Regex("^[\\p{L} ]+$")
    private val REPEATED_CHAR_REGEX = Regex("(.)\\1{3,}")
    private val SPECIAL_CHAR_REGEX = Regex("[^A-Za-z0-9\\s]")

    private val DISPOSABLE_DOMAINS = setOf(
        "mailinator.com", "guerrillamail.com", "guerrillamail.net", "guerrillamail.org",
        "sharklasers.com", "grr.la", "pokemail.net", "spam4.me",
        "10minutemail.com", "10minutemail.net", "10minemail.com",
        "tempmail.com", "temp-mail.org", "temp-mail.io", "tempmailo.com",
        "yopmail.com", "yopmail.fr", "yopmail.net",
        "throwawaymail.com", "trashmail.com", "trashmail.me", "trashmail.net",
        "fakeinbox.com", "getnada.com", "nada.email", "dispostable.com",
        "maildrop.cc", "mohmal.com", "emailondeck.com", "mintemail.com",
        "mytemp.email", "dropmail.me", "mailnesia.com", "getairmail.com",
        "burnermail.io", "inboxbear.com", "crazymailing.com", "harakirimail.com",
        "example.com", "example.org", "example.net", "test.com", "abc.com", "xyz.com",
        "fake.com", "temp.com", "mail.test", "invalid.com"
    )

    private val COMMON_DOMAIN_TYPOS = mapOf(
        "gamil.com" to "gmail.com",
        "gmial.com" to "gmail.com",
        "gmai.com" to "gmail.com",
        "gmal.com" to "gmail.com",
        "gmail.co" to "gmail.com",
        "gmail.con" to "gmail.com",
        "yaho.com" to "yahoo.com",
        "yahooo.com" to "yahoo.com",
        "outlok.com" to "outlook.com",
        "hotmial.com" to "hotmail.com"
    )

    fun validateName(rawName: String): String? {
        val name = rawName.trim()
        return when {
            name.isEmpty() -> "Vui lòng nhập họ và tên"
            name.length < 2 -> "Họ tên phải có ít nhất 2 ký tự"
            name.length > 50 -> "Họ tên không được vượt quá 50 ký tự"
            !NAME_REGEX.matches(name) -> "Họ tên chỉ được chứa chữ cái và khoảng trắng"
            REPEATED_CHAR_REGEX.containsMatchIn(name.lowercase()) -> "Họ tên không hợp lệ"
            else -> null
        }
    }

    fun validateEmail(rawEmail: String): String? {
        val email = rawEmail.trim().lowercase()
        if (email.isEmpty()) return "Vui lòng nhập email"
        if (email.contains(" ") || email.contains("..")) return "Định dạng email không hợp lệ"
        if (!EMAIL_REGEX.matches(email)) return "Định dạng email không hợp lệ"

        val domain = email.substringAfter('@', "")
        val typoSuggestion = COMMON_DOMAIN_TYPOS[domain]
        if (typoSuggestion != null) {
            return "Email có thể bị gõ nhầm. Ý bạn là @$typoSuggestion?"
        }

        if (domain in DISPOSABLE_DOMAINS ||
            DISPOSABLE_DOMAINS.any { domain.endsWith(".$it") }
        ) {
            return "Không hỗ trợ email tạm thời/email rác. Vui lòng dùng email thật."
        }

        return null
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Vui lòng nhập mật khẩu"
            password.any { it.isWhitespace() } -> "Mật khẩu không được chứa khoảng trắng"
            password.length < 8 -> "Mật khẩu phải có ít nhất 8 ký tự"
            password.length > 64 -> "Mật khẩu không được vượt quá 64 ký tự"
            password.none { it in 'a'..'z' } -> "Mật khẩu phải chứa ít nhất 1 chữ thường (a-z)"
            password.none { it.isDigit() } -> "Mật khẩu phải chứa ít nhất 1 chữ số (0-9)"
            !SPECIAL_CHAR_REGEX.containsMatchIn(password) ->
                "Mật khẩu phải chứa ít nhất 1 ký tự đặc biệt (ví dụ: @, #, $, !...)"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Vui lòng xác nhận mật khẩu"
            password != confirmPassword -> "Mật khẩu xác nhận không khớp"
            else -> null
        }
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.NONE
        var score = 0
        if (password.length >= 8) score++
        if (password.any { it in 'a'..'z' }) score++
        if (password.any { it.isDigit() }) score++
        if (SPECIAL_CHAR_REGEX.containsMatchIn(password)) score++
        if (password.length >= 12 || password.any { it in 'A'..'Z' }) score++

        return when {
            score <= 2 -> PasswordStrength.WEAK
            score <= 4 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.STRONG
        }
    }
}
