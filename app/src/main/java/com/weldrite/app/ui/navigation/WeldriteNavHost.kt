package com.weldrite.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.weldrite.app.core.AppContainer
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.ui.navigateToTopLevel
import com.weldrite.app.ui.screens.about.AboutScreen
import com.weldrite.app.ui.screens.about.CertificationsScreen
import com.weldrite.app.ui.screens.catalog.GroupScreen
import com.weldrite.app.ui.screens.catalog.ProductsScreen
import com.weldrite.app.ui.screens.contact.ContactScreen
import com.weldrite.app.ui.screens.contact.DistributorScreen
import com.weldrite.app.ui.screens.contact.InquiryScreen
import com.weldrite.app.ui.screens.dealers.DealersScreen
import com.weldrite.app.ui.screens.downloads.BrochureViewerScreen
import com.weldrite.app.ui.screens.downloads.DownloadsScreen
import com.weldrite.app.ui.screens.home.HomeScreen
import com.weldrite.app.ui.screens.product.ProductDetailScreen
import com.weldrite.app.ui.screens.profile.ProfileScreen
import com.weldrite.app.ui.screens.profile.SettingsScreen
import com.weldrite.app.ui.screens.search.SearchScreen

@Composable
fun WeldriteNavHost(navController: NavHostController, container: AppContainer) {
    val back: () -> Unit = { navController.navigateUp() }
    val openProduct: (String) -> Unit = { navController.navigate(ProductRoute(it)) }
    val openGroup: (String, String?) -> Unit = { slug, category -> navController.navigate(GroupRoute(slug, category)) }
    val openSearch: () -> Unit = { navController.navigate(SearchRoute()) }
    val openTab: (TopLevelDestination) -> Unit = { navController.navigateToTopLevel(it) }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onProductClick = openProduct,
                onGroupClick = openGroup,
                onAllProducts = { openTab(TopLevelDestination.PRODUCTS) },
                onSearch = openSearch,
                onProfile = { navController.navigate(ProfileRoute) },
                onCertifications = { navController.navigate(CertificationsRoute) },
                onAbout = { navController.navigate(AboutRoute) },
                onContact = { openTab(TopLevelDestination.CONTACT) },
                onDistributor = { navController.navigate(DistributorRoute) },
            )
        }
        composable<ProductsRoute> {
            ProductsScreen(onProductClick = openProduct, onSearch = openSearch, onGroupDetails = { openGroup(it, null) })
        }
        composable<DealersRoute> {
            DealersScreen(onDistributor = { navController.navigate(DistributorRoute) })
        }
        composable<DownloadsRoute>(deepLinks = listOf(navDeepLink { uriPattern = "weldrite://downloads" })) {
            DownloadsScreen(onOpen = { navController.navigate(BrochureRoute(it)) })
        }
        composable<ContactRoute>(deepLinks = listOf(navDeepLink { uriPattern = "weldrite://contact" })) {
            ContactScreen(
                onDistributor = { navController.navigate(DistributorRoute) },
                onProfile = { navController.navigate(ProfileRoute) },
            )
        }
        composable<GroupRoute>(deepLinks = listOf(navDeepLink<GroupRoute>(basePath = "weldrite://group"))) {
            GroupScreen(onBack = back, onProductClick = openProduct, onSearch = openSearch)
        }
        composable<ProductRoute>(
            deepLinks = listOf(
                navDeepLink<ProductRoute>(basePath = "weldrite://product"),
                navDeepLink { uriPattern = "https://weldrite.in/product/{slug}/" },
                navDeepLink { uriPattern = "https://weldrite.in/product/{slug}" },
            ),
        ) {
            ProductDetailScreen(
                onBack = back,
                onProductClick = openProduct,
                onGroupClick = openGroup,
                onInquiry = { slug -> navController.navigate(InquiryRoute(InquiryKind.PRODUCT.name, slug)) },
                onCertifications = { navController.navigate(CertificationsRoute) },
                onBrochures = { openTab(TopLevelDestination.DOWNLOADS) },
            )
        }
        composable<SearchRoute> {
            SearchScreen(onBack = back, onProductClick = openProduct, onGroupClick = openGroup)
        }
        composable<AboutRoute> {
            AboutScreen(
                onBack = back,
                onCertifications = { navController.navigate(CertificationsRoute) },
                onContact = { openTab(TopLevelDestination.CONTACT) },
            )
        }
        composable<CertificationsRoute> {
            CertificationsScreen(onBack = back, onBrochures = { openTab(TopLevelDestination.DOWNLOADS) })
        }
        composable<InquiryRoute> { InquiryScreen(onBack = back) }
        composable<DistributorRoute> { DistributorScreen(onBack = back) }
        composable<ProfileRoute> {
            ProfileScreen(
                onBack = back,
                onSettings = { navController.navigate(SettingsRoute) },
                onAbout = { navController.navigate(AboutRoute) },
                onCertifications = { navController.navigate(CertificationsRoute) },
                onDistributor = { navController.navigate(DistributorRoute) },
            )
        }
        composable<SettingsRoute> { SettingsScreen(onBack = back) }
        composable<BrochureRoute> { BrochureViewerScreen(onBack = back) }
    }
}
