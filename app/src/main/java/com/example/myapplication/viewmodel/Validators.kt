package com.example.myapplication.viewmodel

object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isEmailValid(email: String) = EMAIL.matches(email.trim())

    /** Mínimo 8 caracteres, con letras y números. */
    fun isPasswordValid(p: String) = p.length >= 8 && p.any { it.isLetter() } && p.any { it.isDigit() }

    fun isCodeValid(code: String) = code.trim().length == 6 && code.trim().all { it.isDigit() }
}
