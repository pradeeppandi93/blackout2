package com.blackout.app

import java.security.MessageDigest

object Store {
    const val PREF = "blackout_settings"
    fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
