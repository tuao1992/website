package com.weldrite.app.data

import com.weldrite.app.data.repository.Inquiry
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.data.repository.InquiryMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InquiryMessageTest {

    private val inquiry = Inquiry(
        kind = InquiryKind.PRODUCT, name = "Ravi Kumar", phone = "9876543210", company = "Kumar Hardware",
        city = "Pune", state = "Maharashtra", message = "Need 10 cartons of 237 ml.",
        productSlug = "upvc-hd-clear-542", productName = "UPVC Heavy Duty Clear 542",
    )

    @Test
    fun `subject names the inquiry type and product`() {
        assertEquals("Weldrite app: Product inquiry – UPVC Heavy Duty Clear 542", InquiryMessage.subject(inquiry))
    }

    @Test
    fun `body labels every filled field and skips blank ones`() {
        val body = InquiryMessage.body(inquiry)
        listOf(
            "Product: UPVC Heavy Duty Clear 542", "Name: Ravi Kumar", "Company: Kumar Hardware",
            "Mobile: 9876543210", "City: Pune", "State: Maharashtra", "Need 10 cartons of 237 ml.",
        ).forEach { assertTrue(it, it in body) }
        listOf("Email:", "GSTIN:", "Pincode:", "Address:").forEach { assertFalse(it, it in body) }
    }

    @Test
    fun `distributor applications carry the business details`() {
        val body = InquiryMessage.body(
            Inquiry(
                kind = InquiryKind.DISTRIBUTOR, name = "Asha Patil", phone = "7498911130",
                gstin = "27AAPFU0939F1ZV", address = "Plot 7, MIDC", state = "Maharashtra", pincode = "411019",
            ),
        )
        listOf("Distributor application", "GSTIN: 27AAPFU0939F1ZV", "Address: Plot 7, MIDC", "Pincode: 411019")
            .forEach { assertTrue(it, it in body) }
    }
}
