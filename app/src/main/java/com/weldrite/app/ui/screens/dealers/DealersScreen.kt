package com.weldrite.app.ui.screens.dealers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.weldrite.app.R
import com.weldrite.app.core.AppContainer
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.FormDropdown
import com.weldrite.app.ui.components.FormTextField
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.container
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.Contact
import com.weldrite.content.model.Dealer
import com.weldrite.content.model.IndianStates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class DealerSearch(val state: String = "", val city: String = "") {
    val isEmpty: Boolean get() = state.isBlank() && city.isBlank()
    val place: String get() = listOf(city.trim(), state).filter { it.isNotBlank() }.joinToString(", ")
}

data class DealersUiState(val search: DealerSearch = DealerSearch(), val matches: List<Dealer> = emptyList(), val all: List<Dealer> = emptyList())

class DealersViewModel(container: AppContainer) : ViewModel() {
    val contact: Contact = container.seed.content.contact
    private val search = MutableStateFlow(DealerSearch())

    val state: StateFlow<DealersUiState> = combine(container.dealers.observe(), search) { dealers, q ->
        val matches = dealers.filter { d ->
            (q.state.isBlank() || d.state.equals(q.state, ignoreCase = true)) &&
                (q.city.isBlank() || d.city.contains(q.city.trim(), ignoreCase = true))
        }
        DealersUiState(q, matches, dealers)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DealersUiState())

    fun setState(value: String) = search.update { it.copy(state = if (value == ALL_INDIA) "" else value) }
    fun setCity(value: String) = search.update { it.copy(city = value) }

    companion object {
        const val ALL_INDIA = "All India"
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { DealersViewModel(container) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealersScreen(onDistributor: () -> Unit, viewModel: DealersViewModel = viewModel(factory = DealersViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val search = state.search
    val requestText = stringResource(R.string.dealers_request_message, search.place.ifBlank { stringResource(R.string.dealers_my_area) })

    Scaffold(topBar = { WeldriteTopBar(stringResource(R.string.dealers_title)) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    Text(stringResource(R.string.dealers_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FormDropdown(
                        value = search.state.ifBlank { DealersViewModel.ALL_INDIA },
                        options = listOf(DealersViewModel.ALL_INDIA) + IndianStates.ALL,
                        onSelect = viewModel::setState,
                        label = stringResource(R.string.field_state),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                    FormTextField(
                        value = search.city,
                        onValueChange = viewModel::setCity,
                        label = stringResource(R.string.field_city),
                    )
                }
            }
            if (!search.isEmpty) {
                item {
                    Text(
                        if (state.matches.isEmpty()) stringResource(R.string.dealers_none_listed, search.place)
                        else pluralStringResource(R.plurals.dealers_results, state.matches.size, state.matches.size, search.place),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().semantics { heading() },
                    )
                }
            }
            val shown = if (search.isEmpty) state.all else state.matches
            items(shown, key = { it.id }) { dealer -> DealerCard(dealer, Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) }
            item {
                // weldrite.in lists no dealer directory: route people to the team that knows it.
                Card(
                    Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Brand.Rose, contentColor = Brand.Navy),
                    border = BorderStroke(1.dp, Brand.Maroon),
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.TravelExplore, contentDescription = null, tint = Brand.Maroon)
                            Text(stringResource(R.string.dealers_ask_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 10.dp))
                        }
                        Text(stringResource(R.string.dealers_ask_body), style = MaterialTheme.typography.bodyMedium, color = Brand.Charcoal, modifier = Modifier.padding(top = 6.dp))
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { ExternalActions.whatsApp(context, viewModel.contact.whatsapp, requestText) }) {
                                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.dealers_ask_action), modifier = Modifier.padding(start = 8.dp))
                            }
                            TextButton(onClick = { ExternalActions.dial(context, viewModel.contact.phone) }) {
                                Text(stringResource(R.string.action_call))
                            }
                        }
                    }
                }
            }
            item {
                OutlinedCard(onClick = onDistributor, modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(stringResource(R.string.cta_distributor_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.dealers_distributor_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealerCard(dealer: Dealer, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    OutlinedCard(modifier) {
        Column(Modifier.padding(18.dp)) {
            Text(dealer.name, style = MaterialTheme.typography.titleMedium)
            Text(dealer.type, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                dealer.addressLines.joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { ExternalActions.dial(context, dealer.phone) }) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.action_call), modifier = Modifier.padding(start = 6.dp))
                }
                dealer.whatsapp?.let { number ->
                    OutlinedButton(onClick = { ExternalActions.whatsApp(context, number, "") }) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.action_whatsapp), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dealer.latitude != null && dealer.longitude != null) {
                    TextButton(onClick = { ExternalActions.openMap(context, dealer.latitude!!, dealer.longitude!!, dealer.name) }) {
                        Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.action_directions), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                dealer.email?.let { email ->
                    TextButton(onClick = { ExternalActions.email(context, email, "", "") }) {
                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.action_email), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}
