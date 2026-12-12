package com.weldrite.app.core

import com.weldrite.content.store.StoreApi

/**
 * Central technical configuration (endpoints, caching, sync cadence, feature flags, security).
 * Editorial content (company copy, contact details, groups, brochures, certifications,
 * dealers) lives in tools/content-sync/curated.json and ships in assets/content.json.
 */
object Config {

    /** Website and the public, read-only WooCommerce Store API the catalogue refreshes from. */
    const val WEBSITE_URL = "https://weldrite.in"
    const val API_BASE_URL = StoreApi.BASE_URL

    /** Bundled catalogue snapshot, complete enough to run fully offline. */
    const val CONTENT_ASSET = "content.json"
    const val PRODUCT_THUMBNAIL_DIR = "images/products"

    /** A foreground refresh is skipped when the catalogue is younger than this. */
    const val CATALOG_MAX_AGE_HOURS = 6L

    /** Background catalogue sync cadence (WorkManager, only on a network connection). */
    const val BACKGROUND_SYNC_HOURS = 12L

    /** Products per page in the catalogue grid. */
    const val PAGE_SIZE = 20

    /**
     * Optional dealer directory: a JSON array of dealers in the content.json format. Leave empty
     * to show only the head office; set it once Weldrite publishes a dealer list.
     */
    const val DEALERS_FEED_URL = ""

    /** FCM topic every installation subscribes to while notifications are on. */
    const val NOTIFICATION_TOPIC = "weldrite-updates"

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 30L
    const val HTTP_CACHE_BYTES = 10L * 1024 * 1024
    const val IMAGE_DISK_CACHE_BYTES = 100L * 1024 * 1024

    /**
     * Certificate pinning for [PINNED_HOST]. Implemented in NetworkModule but off by default:
     * weldrite.in's certificates rotate between CAs (Certificate Transparency logs show Google
     * Trust Services WE1 on 2026-09-05 and 2026-11-03, Sectigo DV E36 on 2026-09-07 and Let's
     * Encrypt YR1 on 2026-10-18), so any pin set would break the catalogue refresh at the next
     * rotation. The app only reads public catalogue data from the host; inquiries go out via
     * WhatsApp or email. Enable once the site uses a stable certificate, pinning the issuing
     * CA plus a backup ("sha256/<base64 SPKI hash>"); see README › Security.
     */
    const val CERTIFICATE_PINNING_ENABLED = false
    const val PINNED_HOST = "weldrite.in"
    val CERTIFICATE_PINS: List<String> = emptyList()
}
