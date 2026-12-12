package com.weldrite.app.ui.screens.contact

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.weldrite.app.R
import com.weldrite.app.core.AppContainer
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.data.repository.Inquiry
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.PhotoPlate
import com.weldrite.app.ui.components.SectionHeader
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.components.GridRows
import com.weldrite.app.ui.components.columns
import com.weldrite.app.ui.container
import com.weldrite.app.ui.navigation.InquiryRoute
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared ViewModel shape for every form screen: content, a form, and history on send. */
open class FormViewModel(protected val container: AppContainer, val form: InquiryFormState) : ViewModel() {
    val content: SiteContent get() = container.seed.content

    init {
        viewModelScope.launch { form.prefill(container.preferences.profile.first()) }
    }

    fun onSent(inquiry: Inquiry, channel: InquiryChannel) =
        viewModelScope.launch { container.recordSent(form, inquiry, channel) }
}

class ContactViewModel(container: AppContainer) : FormViewModel(
    container,
    InquiryFormState(
        fields = listOf(FormField.NAME, FormField.COMPANY, FormField.PHONE, FormField.EMAIL, FormField.CITY, FormField.STATE, FormField.MESSAGE),
        required = setOf(FormField.NAME, FormField.PHONE, FormField.MESSAGE),
    ),
) {
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { ContactViewModel(container) } }
    }
}

class InquiryViewModel(savedState: SavedStateHandle, container: AppContainer) : FormViewModel(
    container,
    InquiryFormState(
        fields = listOf(FormField.NAME, FormField.COMPANY, FormField.PHONE, FormField.EMAIL, FormField.CITY, FormField.STATE, FormField.MESSAGE),
        required = setOf(FormField.NAME, FormField.PHONE),
    ),
) {
    private val route = savedState.toRoute<InquiryRoute>()
    val kind: InquiryKind = runCatching { InquiryKind.valueOf(route.kind) }.getOrDefault(InquiryKind.CONTACT)

    val product: StateFlow<Product?> = (route.productSlug?.let { container.catalog.observeProduct(it) } ?: flowOf(null))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun thumbnail(product: Product) = container.productImages.thumbnail(product)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { InquiryViewModel(createSavedStateHandle(), container) }
        }
    }
}

class DistributorViewModel(container: AppContainer) : FormViewModel(
    container,
    // The website's distributor form fields, plus the firm's name.
    InquiryFormState(
        fields = listOf(
            FormField.FIRST_NAME, FormField.LAST_NAME, FormField.EMAIL, FormField.PHONE, FormField.COMPANY,
            FormField.GSTIN, FormField.ADDRESS, FormField.STATE, FormField.PINCODE, FormField.MESSAGE,
        ),
        required = setOf(FormField.FIRST_NAME, FormField.PHONE, FormField.STATE),
    ),
) {
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { DistributorViewModel(container) } }
    }
}

/** Validates, hands the inquiry to WhatsApp or email, records it, and reports the outcome. */
@Composable
private fun rememberSubmit(
    viewModel: FormViewModel,
    snackbar: SnackbarHostState,
    build: () -> Inquiry,
): (InquiryChannel) -> Unit {
    val send = rememberInquirySender(viewModel.content.contact)
    val scope = rememberCoroutineScope()
    val noApp = stringResource(R.string.error_no_app, viewModel.content.contact.phoneDisplay)
    val readyWhatsApp = sentMessage(InquiryChannel.WHATSAPP)
    val readyEmail = sentMessage(InquiryChannel.EMAIL)
    return { channel ->
        if (viewModel.form.validateAll()) {
            val inquiry = build()
            if (send(inquiry, channel)) {
                viewModel.onSent(inquiry, channel)
                scope.launch { snackbar.showSnackbar(if (channel == InquiryChannel.WHATSAPP) readyWhatsApp else readyEmail) }
            } else {
                scope.launch { snackbar.showSnackbar(noApp) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactScreen(onDistributor: () -> Unit, onProfile: () -> Unit, viewModel: ContactViewModel = viewModel(factory = ContactViewModel.Factory)) {
    val context = LocalContext.current
    val content = viewModel.content
    val contact = content.contact
    val snackbar = remember { SnackbarHostState() }
    val submit = rememberSubmit(viewModel, snackbar) { viewModel.form.toInquiry(InquiryKind.CONTACT) }

    Scaffold(
        topBar = {
            WeldriteTopBar(stringResource(R.string.contact_title)) {
                IconButton(onClick = onProfile) { Icon(Icons.Outlined.AccountCircle, stringResource(R.string.action_profile)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                SectionHeader(
                    title = stringResource(R.string.contact_headline),
                    eyebrow = stringResource(R.string.contact_eyebrow),
                    modifier = Modifier.widthIn(max = ContentMaxWidth),
                )
            }
            item {
                // Stacked on phones, as on weldrite.in; side by side on wider screens.
                val cards = listOf(
                    ContactItem(Icons.Outlined.Call, stringResource(R.string.contact_call, contact.hours), contact.phoneDisplay) {
                        ExternalActions.dial(context, contact.phone)
                    },
                    ContactItem(Icons.Outlined.Email, stringResource(R.string.contact_mail), contact.email) {
                        ExternalActions.email(context, contact.email, "", "")
                    },
                    ContactItem(Icons.AutoMirrored.Outlined.Chat, stringResource(R.string.contact_whatsapp), contact.phoneDisplay) {
                        ExternalActions.whatsApp(context, contact.whatsapp, contact.whatsappGreeting)
                    },
                    ContactItem(Icons.Outlined.LocationOn, stringResource(R.string.contact_address), contact.addressLines.joinToString("\n")) {
                        ExternalActions.openMap(context, contact.latitude, contact.longitude, content.company.brand)
                    },
                )
                GridRows(cards, columns(compact = 1, medium = 2, expanded = 2), Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) { item, cell ->
                    ContactCard(item.icon, item.title, item.value, cell, item.onClick)
                }
            }
            item {
                Card(
                    Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.contact_form_headline),
                            eyebrow = stringResource(R.string.contact_form_eyebrow),
                        )
                        Spacer(Modifier.height(12.dp))
                        InquiryFormFields(viewModel.form, content.company.leadRoles)
                        SendInquiryActions(viewModel.form, submit)
                    }
                }
            }
            item {
                FlowRow(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    content.company.social.forEach { link ->
                        AssistChip(onClick = { ExternalActions.openUrl(context, link.url) }, label = { Text(link.label) })
                    }
                }
            }
            item {
                OutlinedCard(onClick = onDistributor, modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(stringResource(R.string.cta_distributor_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.cta_distributor_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private data class ContactItem(val icon: ImageVector, val title: String, val value: String, val onClick: () -> Unit)

/** The website's contact card: rose fill, maroon border and a round maroon icon. */
@Composable
private fun ContactCard(icon: ImageVector, title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Brand.Rose, contentColor = Brand.Navy),
        border = BorderStroke(1.dp, Brand.Maroon),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).background(Brand.Maroon, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(value, style = MaterialTheme.typography.bodyMedium, color = Brand.Charcoal)
            }
        }
    }
}

/** Product (or other) inquiry form; the product is attached to the message. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InquiryScreen(onBack: () -> Unit, viewModel: InquiryViewModel = viewModel(factory = InquiryViewModel.Factory)) {
    val product by viewModel.product.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val submit = rememberSubmit(viewModel, snackbar) {
        viewModel.form.toInquiry(viewModel.kind, product?.slug.orEmpty(), product?.name.orEmpty())
    }
    Scaffold(
        topBar = { WeldriteTopBar(viewModel.kind.label, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            product?.let { p ->
                item {
                    OutlinedCard(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            PhotoPlate(viewModel.thumbnail(p), contentDescription = null, modifier = Modifier.size(64.dp), inset = 4.dp)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(p.categoryName.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(p.name, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.inquiry_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    InquiryFormFields(viewModel.form, viewModel.content.company.leadRoles)
                    SendInquiryActions(viewModel.form, submit)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistributorScreen(onBack: () -> Unit, viewModel: DistributorViewModel = viewModel(factory = DistributorViewModel.Factory)) {
    val snackbar = remember { SnackbarHostState() }
    val submit = rememberSubmit(viewModel, snackbar) { viewModel.form.toInquiry(InquiryKind.DISTRIBUTOR) }
    val company = viewModel.content.company
    Scaffold(
        topBar = { WeldriteTopBar(stringResource(R.string.cta_distributor_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                // The website's tan "Become a Distributor" banner.
                Column(Modifier.fillMaxWidth().background(Brand.Tan).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.cta_distributor_title), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        company.footerAbout,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 6.dp).widthIn(max = 560.dp),
                    )
                }
            }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        stringResource(R.string.distributor_intro, company.stats.firstOrNull { it.label.contains("Distributor") }?.value ?: "200+"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    InquiryFormFields(viewModel.form, company.leadRoles)
                    SendInquiryActions(viewModel.form, submit)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
