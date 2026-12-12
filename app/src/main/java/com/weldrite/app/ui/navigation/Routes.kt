package com.weldrite.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.ui.graphics.vector.ImageVector
import com.weldrite.app.R
import kotlinx.serialization.Serializable

// Type-safe navigation routes.
@Serializable data object HomeRoute
@Serializable data object ProductsRoute
@Serializable data object DealersRoute
@Serializable data object DownloadsRoute
@Serializable data object ContactRoute
@Serializable data class GroupRoute(val slug: String, val category: String? = null)
@Serializable data class ProductRoute(val slug: String)
@Serializable data class SearchRoute(val query: String = "")
@Serializable data object AboutRoute
@Serializable data object CertificationsRoute
@Serializable data class InquiryRoute(val kind: String, val productSlug: String? = null)
@Serializable data object DistributorRoute
@Serializable data object ProfileRoute
@Serializable data object SettingsRoute
@Serializable data class BrochureRoute(val id: String)

/** The five destinations in the bottom bar (phones) or navigation rail (tablets). */
enum class TopLevelDestination(
    val route: Any,
    val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(HomeRoute, R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    PRODUCTS(ProductsRoute, R.string.nav_products, Icons.Outlined.Category, Icons.Filled.Category),
    DEALERS(DealersRoute, R.string.nav_dealers, Icons.Outlined.Storefront, Icons.Filled.Storefront),
    DOWNLOADS(DownloadsRoute, R.string.nav_downloads, Icons.Outlined.FileDownload, Icons.Filled.FileDownload),
    CONTACT(ContactRoute, R.string.nav_contact, Icons.Outlined.SupportAgent, Icons.Filled.SupportAgent),
}
