package com.weldrite.app.ui

import com.weldrite.app.core.FieldError
import com.weldrite.app.data.preferences.Profile
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.ui.screens.contact.FormField
import com.weldrite.app.ui.screens.contact.InquiryFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InquiryFormStateTest {

    private fun contactForm() = InquiryFormState(
        fields = listOf(FormField.NAME, FormField.PHONE, FormField.EMAIL, FormField.MESSAGE),
        required = setOf(FormField.NAME, FormField.PHONE, FormField.MESSAGE),
    )

    @Test
    fun `shows errors only after the first submit attempt`() {
        val form = contactForm()
        assertNull(form.error(FormField.NAME))
        assertFalse(form.validateAll())
        assertEquals(FieldError.REQUIRED, form.error(FormField.NAME))
        form.onChange(FormField.NAME, "Ravi Kumar")
        assertNull(form.error(FormField.NAME))
    }

    @Test
    fun `optional fields are only checked when filled`() {
        val form = contactForm()
        form.onChange(FormField.NAME, "Ravi Kumar")
        form.onChange(FormField.PHONE, "9876543210")
        form.onChange(FormField.MESSAGE, "Price list please")
        assertTrue(form.validateAll())
        form.onChange(FormField.EMAIL, "not-an-email")
        assertFalse(form.validateAll())
    }

    @Test
    fun `prefills empty fields from the profile without overwriting typed ones`() {
        val form = contactForm()
        form.onChange(FormField.NAME, "Typed Name")
        form.prefill(Profile(name = "Saved Name", phone = "9876543210", email = "a@b.in"))
        assertEquals("Typed Name", form.value(FormField.NAME))
        assertEquals("9876543210", form.value(FormField.PHONE))
    }

    @Test
    fun `distributor form joins first and last name and upper-cases the GSTIN`() {
        val form = InquiryFormState(
            fields = listOf(FormField.FIRST_NAME, FormField.LAST_NAME, FormField.PHONE, FormField.GSTIN),
            required = setOf(FormField.FIRST_NAME, FormField.PHONE),
        )
        form.onChange(FormField.FIRST_NAME, "Asha")
        form.onChange(FormField.LAST_NAME, "Patil")
        form.onChange(FormField.PHONE, "7498911130")
        form.onChange(FormField.GSTIN, "27aapfu0939f1zv")
        assertTrue(form.validateAll())
        val inquiry = form.toInquiry(InquiryKind.DISTRIBUTOR)
        assertEquals("Asha Patil", inquiry.name)
        assertEquals("27AAPFU0939F1ZV", inquiry.gstin)
    }

    @Test
    fun `reset after sending keeps contact details and clears the message`() {
        val form = contactForm()
        form.onChange(FormField.NAME, "Ravi Kumar")
        form.onChange(FormField.MESSAGE, "Hello")
        form.reset()
        assertEquals("Ravi Kumar", form.value(FormField.NAME))
        assertEquals("", form.value(FormField.MESSAGE))
    }
}
