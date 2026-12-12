package com.weldrite.app.ui.screens.downloads

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.weldrite.app.data.repository.BrochureItem
import com.weldrite.app.data.repository.DownloadState
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class DownloadsViewModel(private val container: AppContainer) : ViewModel() {
    val items: StateFlow<List<BrochureItem>> = container.brochures.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun download(id: String) = container.brochures.download(id)
    fun cancel(id: String) = container.brochures.cancel(id)
    fun delete(id: String) = container.brochures.delete(id)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { DownloadsViewModel(container) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(onOpen: (String) -> Unit, viewModel: DownloadsViewModel = viewModel(factory = DownloadsViewModel.Factory)) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    Scaffold(topBar = { WeldriteTopBar(stringResource(R.string.downloads_title)) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Text(
                    stringResource(R.string.downloads_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
            items(items, key = { it.brochure.id }) { item ->
                BrochureCard(
                    item,
                    onDownload = { viewModel.download(item.brochure.id) },
                    onCancel = { viewModel.cancel(item.brochure.id) },
                    onDelete = { viewModel.delete(item.brochure.id) },
                    onOpen = { onOpen(item.brochure.id) },
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BrochureCard(
    item: BrochureItem,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brochure = item.brochure
    val size = Formatter.formatShortFileSize(context, brochure.sizeBytes)
    val published = runCatching {
        LocalDate.parse(brochure.published).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }.getOrDefault(brochure.published)

    OutlinedCard(modifier) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(brochure.title, style = MaterialTheme.typography.titleMedium)
                    Text(brochure.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.downloads_meta, size, published),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (brochure.current) SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.downloads_current)) })
            }
            Spacer(Modifier.height(12.dp))
            when (val state = item.state) {
                DownloadState.NotDownloaded -> Button(onClick = onDownload) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.downloads_download), modifier = Modifier.padding(start = 8.dp))
                }
                is DownloadState.Downloading -> Column {
                    val fraction = state.fraction
                    if (fraction != null) LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(
                                R.string.downloads_progress,
                                Formatter.formatShortFileSize(context, state.bytesRead),
                                Formatter.formatShortFileSize(context, state.totalBytes),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
                    }
                }
                is DownloadState.Downloaded -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.downloads_offline),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 6.dp).weight(1f),
                    )
                    IconButton(onClick = { ExternalActions.sharePdf(context, state.file, brochure.title) }) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                    Button(onClick = onOpen) { Text(stringResource(R.string.downloads_open)) }
                }
                is DownloadState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.downloads_failed),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 6.dp).weight(1f),
                    )
                    OutlinedButton(onClick = onDownload) { Text(stringResource(R.string.action_retry)) }
                }
            }
        }
    }
}
