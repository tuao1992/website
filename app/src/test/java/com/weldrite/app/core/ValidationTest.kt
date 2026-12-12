package com.weldrite.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {

    @Test
    fun `accepts Indian mobile numbers in common formats`() {
        listOf("9876543210", "+91 98765 43210", "098765-43210", "+91-7498911130", "6000000000").forEach {
            assertNull(it, Validation.phone(it))
        }
        assertEquals("9876543210", Validation.nationalNumber("+91 98765-43210"))
    }

    @Test
    fun `rejects numbers that are not Indian mobiles`() {
        assertEquals(FieldError.REQUIRED, Validation.phone(" "))
        listOf("5876543210", "98765", "98765432101", "022 2789 1234").forEach {
            assertEquals(it, FieldError.INVALID_PHONE, Validation.phone(it))
        }
    }

    @Test
    fun `validates email only when entered unless required`() {
        assertNull(Validation.email(""))
        assertEquals(FieldError.REQUIRED, Validation.email("", required = true))
        assertNull(Validation.email("info@sindhucon.com"))
        assertEquals(FieldError.INVALID_EMAIL, Validation.email("info@sindhucon"))
    }

    @Test
    fun `validates pincodes and GSTINs`() {
        assertNull(Validation.pincode("400703"))
        assertEquals(FieldError.INVALID_PINCODE, Validation.pincode("040070"))
        assertEquals(FieldError.INVALID_PINCODE, Validation.pincode("4007"))
        assertNull(Validation.gstin(""))
        assertNull(Validation.gstin("27aapfu0939f1zv"))
        assertEquals(FieldError.INVALID_GSTIN, Validation.gstin("27AAPFU0939F1Z"))
    }

    @Test
    fun `validates names and text length`() {
        assertNull(Validation.name("Ravi Kumar"))
        assertNull(Validation.name("D'Souza"))
        assertEquals(FieldError.INVALID_NAME, Validation.name("R"))
        assertEquals(FieldError.INVALID_NAME, Validation.name("12345"))
        assertEquals(FieldError.TOO_LONG, Validation.text("x".repeat(Validation.TEXT_MAX + 1)))
    }
}
