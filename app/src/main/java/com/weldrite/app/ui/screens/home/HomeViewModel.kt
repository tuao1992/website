package com.weldrite.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.weldrite.app.core.AppContainer
import com.weldrite.app.data.repository.GroupSummary
import com.weldrite.app.data.repository.Inquiry
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.data.repository.InquiryKind
import com.weldrite.app.ui.container
import com.weldrite.app.ui.screens.contact.FormField
import com.weldrite.app.ui.screens.contact.InquiryFormState
import com.weldrite.app.ui.screens.contact.recordSent
import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val content: SiteContent get() = container.seed.content

    val groups: StateFlow<List<GroupSummary>> = container.catalog.observeGroupSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val newLaunches: StateFlow<List<Product>> = container.catalog.observeNewest(NEW_LAUNCHES)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val showNotificationPrompt: StateFlow<Boolean> = combine(
        container.preferences.notificationPromptDone,
        container.preferences.settings,
    ) { done, settings -> !done && settings.notificationsEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** The website's lead form: name, phone, role and pincode. */
    val callbackForm = InquiryFormState(
        fields = listOf(FormField.NAME, FormField.PHONE, FormField.ROLE, FormField.PINCODE),
        required = setOf(FormField.NAME, FormField.PHONE, FormField.ROLE),
    )

    init {
        viewModelScope.launch { callbackForm.prefill(container.preferences.profile.first()) }
    }

    fun thumbnail(product: Product): String = container.productImages.thumbnail(product)

    fun callbackInquiry(): Inquiry = callbackForm.toInquiry(InquiryKind.CALLBACK)

    fun onCallbackSent(inquiry: Inquiry, channel: InquiryChannel) =
        viewModelScope.launch { container.recordSent(callbackForm, inquiry, channel) }

    fun dismissNotificationPrompt() = viewModelScope.launch { container.preferences.setNotificationPromptDone() }

    companion object {
        private const val NEW_LAUNCHES = 8
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { HomeViewModel(container) } }
    }
}
