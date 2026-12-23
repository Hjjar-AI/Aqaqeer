package com.aqaqeer.app.security.files

/**
 * The single authority for the backup passphrase minimum. The envelope validator and the UI
 * buttons/fields all consult this so the rule cannot drift between them.
 */
internal object PassphraseRule {
    const val MIN_LENGTH = 8

    fun isValidLength(value: CharSequence): Boolean = Character.codePointCount(value, 0, value.length) >= MIN_LENGTH

    fun isValidLength(value: CharArray): Boolean = Character.codePointCount(value, 0, value.size) >= MIN_LENGTH

    /** Unpaired surrogates would be replaced differently by providers; reject them up front. */
    fun validSurrogates(chars: CharArray): Boolean {
        var i = 0
        while (i < chars.size) {
            val c = chars[i++]
            if (c.isHighSurrogate()) { if (i == chars.size || !chars[i++].isLowSurrogate()) return false }
            else if (c.isLowSurrogate()) return false
        }
        return true
    }

    /** True when the typed password satisfies the minimum and matches its confirmation. */
    fun isAcceptable(password: String, confirmation: String): Boolean =
        password == confirmation && isValidLength(password)

    fun isAcceptable(password: CharArray): Boolean =
        isValidLength(password) && (!password.any { it.isSurrogate() } || validSurrogates(password))
}
