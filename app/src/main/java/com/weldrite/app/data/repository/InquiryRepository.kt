package com.weldrite.app.data.repository

import com.weldrite.app.data.local.InquiryDao
import com.weldrite.app.data.local.InquiryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class InquiryKind(val label: String) {
    CALLBACK("Callback request"),
    CONTACT("General inquiry"),
    PRODUCT("Product inquiry"),
    DISTRIBUTOR("Distributor application"),
    DEALER("Dealer request"),
}

/** How an inquiry reaches Weldrite: through the user's own WhatsApp or email app. */
enum class InquiryChannel { WHATSAPP, EMAIL }

data class Inquiry(
    val kind: InquiryKind,
    val name: String,
    val phone: String,
    val company: String = "",
    val email: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val role: String = "",
    val gstin: String = "",
    val address: String = "",
    val message: String = "",
    val productSlug: String = "",
    val productName: String = "",
)

data class SentInquiry(val id: Long, val inquiry: Inquiry, val channel: InquiryChannel, val sentAtMillis: Long)

/** Builds the text Weldrite receives. Every field the user filled in is included, labelled. */
object InquiryMessage {
    fun subject(inquiry: Inquiry): String = buildString {
        append("Weldrite app: ").append(inquiry.kind.label)
        if (inquiry.productName.isNotBlank()) append(" – ").append(inquiry.productName)
    }

    fun body(inquiry: Inquiry): String = buildString {
        appendLine("Hello Weldrite,")
        appendLine("${inquiry.kind.label} from the Weldrite app.")
        appendLine()
        line("Product", inquiry.productName)
        line("Name", inquiry.name)
        line("Role", inquiry.role)
        line("Company", inquiry.company)
        line("GSTIN", inquiry.gstin)
        line("Mobile", inquiry.phone)
        line("Email", inquiry.email)
        line("Address", inquiry.address)
        line("City", inquiry.city)
        line("State", inquiry.state)
        line("Pincode", inquiry.pincode)
        if (inquiry.message.isNotBlank()) {
            appendLine()
            appendLine(inquiry.message.trim())
        }
    }.trimEnd()

    private fun StringBuilder.line(label: String, value: String) {
        if (value.isNotBlank()) appendLine("$label: ${value.trim()}")
    }
}

/** Keeps a local history of inquiries sent from the app (nothing leaves the device here). */
class InquiryRepository(private val dao: InquiryDao, private val clock: () -> Long = System::currentTimeMillis) {

    fun observeHistory(): Flow<List<SentInquiry>> = dao.observeAll().map { list -> list.map { it.toSent() } }

    suspend fun record(inquiry: Inquiry, channel: InquiryChannel): Long = dao.insert(
        InquiryEntity(
            kind = inquiry.kind.name, productSlug = inquiry.productSlug, productName = inquiry.productName,
            name = inquiry.name, company = inquiry.company, phone = inquiry.phone, email = inquiry.email,
            city = inquiry.city, state = inquiry.state, pincode = inquiry.pincode, role = inquiry.role,
            gstin = inquiry.gstin, address = inquiry.address, message = inquiry.message,
            channel = channel.name, createdAt = clock(),
        ),
    )

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun clearHistory() = dao.clear()

    private fun InquiryEntity.toSent() = SentInquiry(
        id = id,
        inquiry = Inquiry(
            kind = runCatching { InquiryKind.valueOf(kind) }.getOrDefault(InquiryKind.CONTACT),
            name = name, phone = phone, company = company, email = email, city = city, state = state,
            pincode = pincode, role = role, gstin = gstin, address = address, message = message,
            productSlug = productSlug, productName = productName,
        ),
        channel = runCatching { InquiryChannel.valueOf(channel) }.getOrDefault(InquiryChannel.WHATSAPP),
        sentAtMillis = createdAt,
    )
}
