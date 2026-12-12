package com.weldrite.app.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.weldrite.app.R
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.ui.components.LogoTopBar
import com.weldrite.app.ui.screens.contact.rememberInquirySender
import com.weldrite.app.ui.screens.contact.sentMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit,
    onGroupClick: (String, String?) -> Unit,
    onAllProducts: () -> Unit,
    onSearch: () -> Unit,
    onProfile: () -> Unit,
    onCertifications: () -> Unit,
    onAbout: () -> Unit,
    onContact: () -> Unit,
    onDistributor: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val content = viewModel.content
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val newLaunches by viewModel.newLaunches.collectAsStateWithLifecycle()
    val showPrompt by viewModel.showNotificationPrompt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val send = rememberInquirySender(content.contact)
    val noApp = stringResource(R.string.error_no_app, content.contact.phoneDisplay)
    val readyWhatsApp = sentMessage(InquiryChannel.WHATSAPP)
    val readyEmail = sentMessage(InquiryChannel.EMAIL)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.dismissNotificationPrompt()
    }
    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LogoTopBar(scrollBehavior) {
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.action_search)) }
                IconButton(onClick = onProfile) { Icon(Icons.Outlined.AccountCircle, stringResource(R.string.action_profile)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding, horizontalAlignment = Alignment.CenterHorizontally) {
            item(key = "hero") {
                HeroCarousel(content.heroSlides, onSlideClick = { slide ->
                    val group = slide.groupSlug
                    if (group != null) onGroupClick(group, slide.categorySlug) else onAllProducts()
                })
            }
            if (showPrompt && needsPermission) {
                item(key = "notifications") {
                    NotificationPrompt(
                        onAllow = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onDismiss = viewModel::dismissNotificationPrompt,
                    )
                }
            }
            item(key = "intro") { IntroSection(content.company, onDiscover = onAllProducts) }
            item(key = "stats") { StatsRow(content.company.stats) }
            item(key = "certification") { CertificationHighlight(content.certifications, onClick = onCertifications) }
            item(key = "groups") { GroupsSection(groups, onGroupClick = { onGroupClick(it, null) }, onAllProducts = onAllProducts) }
            if (newLaunches.isNotEmpty()) {
                item(key = "new") { NewLaunchesSection(newLaunches, viewModel::thumbnail, onProductClick, onSeeAll = onAllProducts) }
            }
            item(key = "pillars") { PillarsSection(content.company.pillars) }
            item(key = "reasons") { ReasonsSection(content.company.reasons) }
            item(key = "callback") {
                CallbackCard(viewModel.callbackForm, content.company.leadRoles, onSend = { channel ->
                    if (viewModel.callbackForm.validateAll()) {
                        val inquiry = viewModel.callbackInquiry()
                        if (send(inquiry, channel)) {
                            viewModel.onCallbackSent(inquiry, channel)
                            scope.launch { snackbar.showSnackbar(if (channel == InquiryChannel.WHATSAPP) readyWhatsApp else readyEmail) }
                        } else {
                            scope.launch { snackbar.showSnackbar(noApp) }
                        }
                    }
                })
            }
            item(key = "cta") { CtaRow(onContact = onContact, onDistributor = onDistributor) }
            item(key = "footer") { FooterSection(content, onAbout = onAbout) }
        }
    }
}
