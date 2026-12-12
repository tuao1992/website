package com.weldrite.content.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/**
 * Everything the app ships with in assets/content.json: the curated company content plus a
 * snapshot of the live catalogue, so the app is complete offline from the first launch.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SiteContent(
    @EncodeDefault val schemaVersion: Int = SCHEMA_VERSION,
    /** ISO-8601 time the catalogue snapshot was taken. */
    val syncedAt: String,
    val company: Company,
    val contact: Contact,
    val heroSlides: List<HeroSlide>,
    val groups: List<ProductGroup>,
    /** What each category is used for, keyed by category slug (curated from the product copy). */
    val applications: Map<String, List<String>> = emptyMap(),
    val categories: List<Category>,
    val products: List<Product>,
    val brochures: List<Brochure>,
    val certifications: List<Certification>,
    val dealers: List<Dealer>,
) {
    companion object {
        const val SCHEMA_VERSION = 1
    }
}

@Serializable
data class Company(
    val brand: String,
    val legalName: String,
    val foundedYear: Int,
    val tagline: String,
    val headline: String,
    val welcome: String,
    val highlights: List<String>,
    val aboutEyebrow: String,
    val aboutHeadline: String,
    val about: String,
    val footerAbout: String,
    val stats: List<Stat>,
    val pillars: List<Pillar>,
    val reasons: List<String>,
    val leadRoles: List<String>,
    val social: List<SocialLink>,
    val privacyPolicyUrl: String,
)

@Serializable
data class Stat(val value: String, val label: String)

/** A "Why Weldrite?" card: a title and its numbered points. */
@Serializable
data class Pillar(val title: String, val points: List<String>)

@Serializable
data class SocialLink(val network: String, val label: String, val url: String)

@Serializable
data class Contact(
    val phone: String,
    val phoneDisplay: String,
    val whatsapp: String,
    val whatsappGreeting: String,
    val email: String,
    val hours: String,
    val addressLines: List<String>,
    val city: String,
    val state: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double,
    val mapsUrl: String,
    val website: String,
) {
    val address: String get() = addressLines.joinToString(", ")
}

/** A homepage banner; tapping it opens the group (and category) it advertises. */
@Serializable
data class HeroSlide(
    val image: String,
    val title: String,
    val subtitle: String,
    val groupSlug: String? = null,
    val categorySlug: String? = null,
)

@Serializable
data class Brochure(
    val id: String,
    val title: String,
    val description: String,
    val url: String,
    val sizeBytes: Long,
    /** Publication date, yyyy-MM-dd. */
    val published: String,
    /** The edition the website currently links from its "Download" menu. */
    val current: Boolean = false,
)

@Serializable
data class Certification(
    val id: String,
    val title: String,
    val badge: String,
    val detail: String,
    /** Product groups whose labels carry this mark; empty means it covers the whole company. */
    val groups: List<String> = emptyList(),
) {
    fun appliesTo(groupSlug: String?): Boolean = groups.isEmpty() || groupSlug in groups
}

/** A place to buy Weldrite. Ships with the head office; more can come from a remote feed. */
@Serializable
data class Dealer(
    val id: String,
    val name: String,
    val type: String,
    val addressLines: List<String>,
    val city: String,
    val state: String,
    val pincode: String,
    val phone: String,
    val whatsapp: String? = null,
    val email: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)
