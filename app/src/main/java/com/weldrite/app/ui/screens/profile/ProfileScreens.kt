package com.weldrite.app.ui.screens.profile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.SingletonImageLoader
import com.weldrite.app.BuildConfig
import com.weldrite.app.R
import com.weldrite.app.WeldriteApplication
import com.weldrite.app.core.AppContainer
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.data.preferences.AppSettings
import com.weldrite.app.data.preferences.Profile
import com.weldrite.app.data.preferences.ThemeMode
import com.weldrite.app.data.repository.BrochureItem
import com.weldrite.app.data.repository.DownloadState
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.data.repository.InquiryMessage
import com.weldrite.app.data.repository.SentInquiry
import com.weldrite.app.notifications.PushTopics
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.container
import com.weldrite.app.ui.screens.catalog.FreshnessText
import com.weldrite.app.ui.screens.catalog.RefreshingViewModel
import com.weldrite.app.ui.screens.contact.FormField
import com.weldrite.app.ui.screens.contact.InquiryFormFields
import com.weldrite.app.ui.screens.contact.InquiryFormState
import com.weldrite.content.model.SiteContent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(private val container: AppContainer) : ViewModel() {
    val content: SiteContent get() = container.seed.content

    /** Every field is optional here; anything entered must still be valid. */
    val form = InquiryFormState(
        fields = listOf(FormField.NAME, FormField.COMPANY, FormField.PHONE, FormField.EMAIL, FormField.CITY, FormField.STATE, FormField.PINCODE, FormField.ROLE),
        required = emptySet(),
    )

    val history: StateFlow<List<SentInquiry>> = container.inquiries.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { form.prefill(container.preferences.profile.first()) }
    }

    /** Saves exactly what is on screen (a blank field clears it); false when a field is invalid. */
    fun save(): Boolean {
        if (!form.validateAll()) return false
        val i = form.toInquiry(InquiryKind.CONTACT)
        viewModelScope.launch {
            container.preferences.saveProfile(Profile(i.name, i.company, i.phone, i.email, i.city, i.state, i.pincode, i.role))
        }
        return true
    }

    fun clear() {
        form.clearAll()
        viewModelScope.launch { container.preferences.clearProfile() }
    }

    fun delete(id: Long) = viewModelScope.launch { container.inquiries.delete(id) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { ProfileViewModel(container) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onCertifications: () -> Unit,
    onDistributor: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val contact = viewModel.content.contact
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.profile_saved)

    Scaffold(
        topBar = {
            WeldriteTopBar(stringResource(R.string.profile_title), onBack = onBack) {
                IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings_title)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Card(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.profile_details), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                        Text(
                            stringResource(R.string.profile_details_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        InquiryFormFields(viewModel.form, viewModel.content.company.leadRoles)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { if (viewModel.save()) scope.launch { snackbar.showSnackbar(saved) } }) {
                                Text(stringResource(R.string.action_save))
                            }
                            OutlinedButton(onClick = viewModel::clear) { Text(stringResource(R.string.action_clear)) }
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.profile_inquiries),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(top = 8.dp).semantics { heading() },
                )
            }
            if (history.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.profile_inquiries_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                    )
                }
            }
            items(history, key = { it.id }) { sent ->
                ListItem(
                    headlineContent = { Text(sent.inquiry.productName.ifBlank { sent.inquiry.kind.label }) },
                    overlineContent = { Text(sent.inquiry.kind.label.uppercase()) },
                    supportingContent = {
                        Text(
                            stringResource(
                                if (sent.channel == InquiryChannel.WHATSAPP) R.string.profile_sent_whatsapp else R.string.profile_sent_email,
                                DateUtils.getRelativeTimeSpanString(sent.sentAtMillis).toString(),
                            ),
                        )
                    },
                    leadingContent = {
                        Icon(if (sent.channel == InquiryChannel.WHATSAPP) Icons.AutoMirrored.Outlined.Chat else Icons.Outlined.Email, contentDescription = null)
                    },
                    trailingContent = {
                        Row {
                            TextButton(onClick = {
                                when (sent.channel) {
                                    InquiryChannel.WHATSAPP -> ExternalActions.whatsApp(context, contact.whatsapp, InquiryMessage.body(sent.inquiry))
                                    InquiryChannel.EMAIL -> ExternalActions.email(context, contact.email, InquiryMessage.subject(sent.inquiry), InquiryMessage.body(sent.inquiry))
                                }
                            }) { Text(stringResource(R.string.profile_send_again)) }
                            IconButton(onClick = { viewModel.delete(sent.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
                            }
                        }
                    },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(top = 8.dp)) {
                    HorizontalDivider()
                    LinkRow(Icons.Outlined.Info, R.string.about_title, onAbout)
                    LinkRow(Icons.Outlined.Verified, R.string.certifications_title, onCertifications)
                    LinkRow(Icons.Outlined.Handshake, R.string.cta_distributor_title, onDistributor)
                    LinkRow(Icons.Outlined.Policy, R.string.privacy_policy) {
                        ExternalActions.openUrl(context, viewModel.content.company.privacyPolicyUrl)
                    }
                    LinkRow(Icons.Outlined.Settings, R.string.settings_title, onSettings)
                }
            }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, label: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
        modifier = Modifier.selectable(selected = false, onClick = onClick, role = Role.Button),
    )
}

data class StorageInfo(val brochureCount: Int = 0, val brochureBytes: Long = 0)

class SettingsViewModel(private val app: WeldriteApplication, container: AppContainer) : RefreshingViewModel(container) {
    val settings: StateFlow<AppSettings> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val brochures: StateFlow<List<BrochureItem>> = container.brochures.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pushConfigured: Boolean = PushTopics.isAvailable(app)
    val privacyPolicyUrl: String get() = container.seed.content.company.privacyPolicyUrl

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { container.preferences.setThemeMode(mode) }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { container.preferences.setNotificationsEnabled(enabled) }
    fun clearSearchHistory() = viewModelScope.launch { container.preferences.clearRecentSearches() }

    fun deleteBrochures() = brochures.value
        .filter { it.state is DownloadState.Downloaded }
        .forEach { container.brochures.delete(it.brochure.id) }

    fun clearImageCache() {
        val loader = SingletonImageLoader.get(app)
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as WeldriteApplication
                SettingsViewModel(app, container)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val freshness by viewModel.freshness.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val brochures by viewModel.brochures.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showLicences by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.catalog_refresh_failed)
    val done = stringResource(R.string.settings_done)
    LaunchedEffect(viewModel) { viewModel.refreshFailed.collect { snackbar.showSnackbar(failed) } }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
        if (!granted) {
            // Permanently refused: the system settings page is the only way back.
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }
    val onNotifications: (Boolean) -> Unit = { enabled ->
        val needsPermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.setNotifications(enabled)
    }
    val downloaded = brochures.mapNotNull { (it.state as? DownloadState.Downloaded)?.file }

    Scaffold(
        topBar = { WeldriteTopBar(stringResource(R.string.settings_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            item { SettingsHeader(R.string.settings_appearance) }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().selectableGroup()) {
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark,
                    ).forEach { (mode, label) ->
                        ListItem(
                            headlineContent = { Text(stringResource(label)) },
                            leadingContent = { RadioButton(selected = settings.themeMode == mode, onClick = null) },
                            modifier = Modifier.selectable(selected = settings.themeMode == mode, onClick = { viewModel.setTheme(mode) }, role = Role.RadioButton),
                        )
                    }
                }
            }
            item { SettingsHeader(R.string.settings_notifications) }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_notifications_label)) },
                    supportingContent = {
                        Text(stringResource(if (viewModel.pushConfigured) R.string.settings_notifications_body else R.string.settings_notifications_pending))
                    },
                    trailingContent = { Switch(checked = settings.notificationsEnabled, onCheckedChange = onNotifications) },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
            item { SettingsHeader(R.string.settings_catalogue) }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_refresh)) },
                    supportingContent = { FreshnessText(freshness) },
                    trailingContent = {
                        if (refreshing) CircularProgressIndicator(Modifier.size(24.dp))
                        else TextButton(onClick = viewModel::refresh) { Text(stringResource(R.string.settings_refresh_action)) }
                    },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
            item { SettingsHeader(R.string.settings_storage) }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_brochures)) },
                        supportingContent = {
                            Text(stringResource(R.string.settings_brochures_body, downloaded.size, Formatter.formatShortFileSize(context, downloaded.sumOf { it.length() })))
                        },
                        trailingContent = {
                            TextButton(onClick = viewModel::deleteBrochures, enabled = downloaded.isNotEmpty()) { Text(stringResource(R.string.action_delete)) }
                        },
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_image_cache)) },
                        supportingContent = { Text(stringResource(R.string.settings_image_cache_body)) },
                        trailingContent = {
                            TextButton(onClick = {
                                viewModel.clearImageCache()
                                scope.launch { snackbar.showSnackbar(done) }
                            }) { Text(stringResource(R.string.action_clear)) }
                        },
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_search_history)) },
                        trailingContent = {
                            TextButton(onClick = {
                                viewModel.clearSearchHistory()
                                scope.launch { snackbar.showSnackbar(done) }
                            }) { Text(stringResource(R.string.action_clear)) }
                        },
                    )
                }
            }
            item { SettingsHeader(R.string.settings_about) }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_version)) },
                        supportingContent = { Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})") },
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.privacy_policy)) },
                        modifier = Modifier.selectable(selected = false, role = Role.Button, onClick = { ExternalActions.openUrl(context, viewModel.privacyPolicyUrl) }),
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_licences)) },
                        modifier = Modifier.selectable(selected = false, role = Role.Button, onClick = { showLicences = true }),
                    )
                }
            }
        }
    }
    if (showLicences) LicencesDialog(onDismiss = { showLicences = false })
}

@Composable
private fun SettingsHeader(label: Int) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(start = 16.dp, top = 20.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** Third-party notices; the fonts' full OFL text ships in assets/licenses. */
@Composable
private fun LicencesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ofl = remember { runCatching { context.assets.open("licenses/OFL-outfit.txt").bufferedReader().use { it.readText() } }.getOrDefault("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
        title = { Text(stringResource(R.string.settings_licences)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.licences_body), style = MaterialTheme.typography.bodyMedium)
                Text(ofl, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
            }
        },
    )
}
