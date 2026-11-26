package com.weldrite.content.model

import kotlinx.serialization.Serializable

/**
 * A product's packaging table exactly as weldrite.in publishes it — Size | Inner Carton |
 * Master Carton for most products, Size | PKG PCS for ball valves.
 */
@Serializable
data class PackagingTable(
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
) {
    fun isEmpty(): Boolean = rows.isEmpty()

    companion object {
        val EMPTY = PackagingTable()
    }
}
