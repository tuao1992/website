package com.weldrite.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.weldrite.content.model.Category
import com.weldrite.content.model.PackagingTable
import com.weldrite.content.model.Product

@Entity(
    tableName = "products",
    indices = [Index("slug", unique = true), Index("categorySlug"), Index("groupSlug"), Index("sortName")],
)
data class ProductEntity(
    @PrimaryKey val id: Int,
    val slug: String,
    val name: String,
    val sku: String,
    val categorySlug: String,
    val categoryName: String,
    /** The website menu group the category belongs to ("other" when unassigned). */
    val groupSlug: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val permalink: String,
    val summary: String,
    val benefits: List<String>,
    val usage: List<String>,
    val packaging: PackagingTable,
    val description: String,
    /** Normalised name, category, group, benefits and pack sizes for search. */
    val searchText: String,
    /** Lower-cased name for alphabetical sorting. */
    val sortName: String,
    /** Position in the site's own ordering (newest first). */
    val position: Int,
)

@Entity(tableName = "categories", indices = [Index("slug", unique = true)])
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val slug: String,
    val name: String,
    val productCount: Int,
    val groupSlug: String,
    val position: Int,
)

/** An inquiry the user sent from the app, kept so they can see and resend it. */
@Entity(tableName = "inquiries")
data class InquiryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    @ColumnInfo(defaultValue = "") val productSlug: String = "",
    @ColumnInfo(defaultValue = "") val productName: String = "",
    val name: String,
    val company: String,
    val phone: String,
    val email: String,
    val city: String,
    val state: String,
    val pincode: String,
    val role: String,
    val gstin: String,
    val address: String,
    val message: String,
    val channel: String,
    val createdAt: Long,
)

fun ProductEntity.toProduct() = Product(
    id = id, slug = slug, name = name, sku = sku, categorySlug = categorySlug, categoryName = categoryName,
    imageUrl = imageUrl, thumbnailUrl = thumbnailUrl, permalink = permalink, summary = summary,
    benefits = benefits, usage = usage, packaging = packaging, description = description,
)

fun CategoryEntity.toCategory() = Category(id = id, slug = slug, name = name, productCount = productCount)
