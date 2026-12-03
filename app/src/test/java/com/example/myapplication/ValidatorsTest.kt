package com.example.myapplication

import com.example.myapplication.viewmodel.Validators
import org.junit.Assert.*
import org.junit.Test

class ValidatorsTest {
    @Test fun validEmails() { assertTrue(Validators.isEmailValid("ana@duocuc.cl")); assertTrue(Validators.isEmailValid(" a.b+c@x.co ")) }
    @Test fun invalidEmails() { listOf("", "ana", "ana@", "@x.cl", "ana@x", "a b@x.cl").forEach { assertFalse(it, Validators.isEmailValid(it)) } }
    @Test fun passwordNeedsLengthLettersAndDigits() {
        assertTrue(Validators.isPasswordValid("abcd1234"))
        assertFalse(Validators.isPasswordValid("abc1"))
        assertFalse(Validators.isPasswordValid("abcdefgh"))
        assertFalse(Validators.isPasswordValid("12345678"))
    }
    @Test fun codeMustBeSixDigits() {
        assertTrue(Validators.isCodeValid("123456")); assertTrue(Validators.isCodeValid(" 123456 "))
        assertFalse(Validators.isCodeValid("12345")); assertFalse(Validators.isCodeValid("12345a"))
    }
}
