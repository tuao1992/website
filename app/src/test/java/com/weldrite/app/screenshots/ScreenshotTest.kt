package com.weldrite.app.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.serviceLoaderEnabled
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.weldrite.app.WeldriteApplication
import com.weldrite.app.data.preferences.ThemeMode
import com.weldrite.app.ui.WeldriteApp
import com.weldrite.app.ui.screens.about.AboutScreen
import com.weldrite.app.ui.screens.about.CertificationsScreen
import com.weldrite.app.ui.screens.catalog.GroupScreen
import com.weldrite.app.ui.screens.catalog.GroupViewModel
import com.weldrite.app.ui.screens.catalog.ProductsScreen
import com.weldrite.app.ui.screens.contact.ContactScreen
import com.weldrite.app.ui.screens.contact.DistributorScreen
import com.weldrite.app.ui.screens.contact.InquiryScreen
import com.weldrite.app.ui.screens.contact.InquiryViewModel
import com.weldrite.app.ui.screens.dealers.DealersScreen
import com.weldrite.app.ui.screens.downloads.DownloadsScreen
import com.weldrite.app.ui.screens.home.HomeScreen
import com.weldrite.app.ui.screens.product.ProductDetailScreen
import com.weldrite.app.ui.screens.product.ProductDetailViewModel
import com.weldrite.app.ui.screens.profile.ProfileScreen
import com.weldrite.app.ui.screens.profile.SettingsScreen
import com.weldrite.app.ui.screens.search.SearchScreen
import com.weldrite.app.ui.screens.search.SearchViewModel
import com.weldrite.app.ui.theme.WeldriteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/**
 * Renders each screen on the JVM with its real ViewModel, the seeded Room catalogue and the
 * bundled content. Record with ./gradlew :app:recordRoborazziDebug; verify with
 * :app:verifyRoborazziDebug.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: WeldriteApplication get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        // Hermetic, synchronous images: bundled assets load at once and nothing hits the network
        // (remote photos fall back to their bundled placeholder, as they do offline).
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(app).coroutineContext(Dispatchers.Unconfined).serviceLoaderEnabled(false).build(),
        )
        runBlocking { app.container.catalog.ensureSeeded() }
    }

    private fun show(dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent { WeldriteTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT, content) }
        compose.waitForIdle()
    }

    private fun capture(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")

    /** Waits for text that only appears once a screen's data has loaded. */
    private fun awaitText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    private val ignore: () -> Unit = {}
    private val ignore1: (String) -> Unit = {}
    private val ignore2: (String, String?) -> Unit = { _, _ -> }

    @Test
    fun appShell() {
        show { WeldriteApp(app.container, rememberNavController()) }
        capture("shell_home")
    }

    @Test
    fun home() {
        show { HomeScreen(ignore1, ignore2, ignore, ignore, ignore, ignore, ignore, ignore, ignore) }
        capture("home_1_top")
        for ((index, key) in listOf("stats", "groups", "new", "pillars", "reasons", "callback", "footer").withIndex()) {
            compose.onNode(hasScrollToKeyAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).performScrollToKey(key)
            compose.waitForIdle()
            capture("home_${index + 2}_$key")
        }
    }

    @Test
    fun homeDark() {
        show(dark = true) { HomeScreen(ignore1, ignore2, ignore, ignore, ignore, ignore, ignore, ignore, ignore) }
        capture("home_dark")
    }

    @Test
    fun products() {
        show { ProductsScreen(ignore1, ignore, ignore1) }
        capture("products")
    }

    @Test
    fun group() {
        val viewModel = GroupViewModel(SavedStateHandle(mapOf("slug" to "solvent-cements")), app.container)
        show { GroupScreen(ignore, ignore1, ignore, viewModel) }
        capture("group_solvent_cements")
    }

    @Test
    fun search() {
        val viewModel = SearchViewModel(SavedStateHandle(mapOf("query" to "cpvc 118")), app.container)
        show { SearchScreen(ignore, ignore1, ignore2, viewModel) }
        // The query is debounced on the main looper; advance it past the delay.
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        awaitText("CPVC")
        capture("search_cpvc")
    }

    private fun product(slug: String, name: String, scrollSteps: Int = 0) {
        val viewModel = ProductDetailViewModel(SavedStateHandle(mapOf("slug" to slug)), app.container)
        show { ProductDetailScreen(ignore, ignore1, ignore2, ignore1, ignore, ignore, viewModel) }
        awaitText("Highlights")
        capture("product_${name}_1")
        repeat(scrollSteps) { step ->
            compose.onNode(hasScrollAction()).performScrollToIndex(2 + step * 2)
            compose.waitForIdle()
            capture("product_${name}_${step + 2}")
        }
    }

    @Test fun productTankSeal() = product("tankseal", "tankseal", scrollSteps = 1)

    @Test fun productUpvc542() = product("upvc-hd-clear-542", "upvc542", scrollSteps = 2)

    @Test fun productBallValve() = product("upvc-long-handle-ball-valve", "ballvalve", scrollSteps = 1)

    @Test
    fun dealers() {
        show { DealersScreen(ignore) }
        capture("dealers")
    }

    @Test
    fun downloads() {
        show { DownloadsScreen(ignore1) }
        capture("downloads")
    }

    @Test
    fun contact() {
        show { ContactScreen(ignore, ignore) }
        capture("contact_1")
        compose.onNode(hasScrollAction()).performScrollToIndex(2)
        compose.waitForIdle()
        capture("contact_2_form")
    }

    @Test
    fun productInquiry() {
        val viewModel = InquiryViewModel(SavedStateHandle(mapOf("kind" to "PRODUCT", "productSlug" to "upvc-hd-clear-542")), app.container)
        show { InquiryScreen(ignore, viewModel) }
        capture("inquiry_product")
    }

    @Test
    fun distributor() {
        show { DistributorScreen(ignore) }
        capture("distributor")
    }

    @Test
    fun about() {
        show { AboutScreen(ignore, ignore, ignore) }
        capture("about")
    }

    @Test
    fun certifications() {
        show { CertificationsScreen(ignore, ignore) }
        capture("certifications")
    }

    @Test
    fun profile() {
        show { ProfileScreen(ignore, ignore, ignore, ignore, ignore) }
        capture("profile")
    }

    @Test
    fun settings() {
        show { SettingsScreen(ignore) }
        capture("settings")
    }
}

/** Tablet layouts: navigation rail, wider grids and the two-pane product page. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = RobolectricDeviceQualifiers.MediumTablet)
class TabletScreenshotTest : ScreenshotTestBase()

/** Shares the phone suite's setup without re-running all of its tests on the tablet. */
abstract class ScreenshotTestBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: WeldriteApplication get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(app).coroutineContext(Dispatchers.Unconfined).serviceLoaderEnabled(false).build(),
        )
        runBlocking { app.container.catalog.ensureSeeded() }
    }

    @Test
    fun tabletShell() {
        compose.setContent { WeldriteTheme(ThemeMode.LIGHT) { WeldriteApp(app.container, rememberNavController()) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/tablet_home.png")
    }

    @Test
    fun tabletProduct() {
        val viewModel = ProductDetailViewModel(SavedStateHandle(mapOf("slug" to "cpvc-hd-yellow-956")), app.container)
        compose.setContent { WeldriteTheme(ThemeMode.LIGHT) { ProductDetailScreen({}, {}, { _, _ -> }, {}, {}, {}, viewModel) } }
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("Highlights").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/tablet_product.png")
    }

    @Test
    fun tabletProducts() {
        compose.setContent { WeldriteTheme(ThemeMode.LIGHT) { ProductsScreen({}, {}, {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/tablet_products.png")
    }
}
