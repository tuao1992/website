package com.weldrite.app.ui.screens.downloads

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.graphics.createBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.weldrite.app.data.repository.BrochureItem
import com.weldrite.app.data.repository.DownloadState
import com.weldrite.app.ui.components.LoadingState
import com.weldrite.app.ui.components.MessageState
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.container
import com.weldrite.app.ui.navigation.BrochureRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File

class BrochureViewerViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {
    private val id = savedState.toRoute<BrochureRoute>().id

    val item: StateFlow<BrochureItem?> = container.brochures.observe()
        .map { list -> list.firstOrNull { it.brochure.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun download() = container.brochures.download(id)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { BrochureViewerViewModel(createSavedStateHandle(), container) }
        }
    }
}

/** Reads a downloaded brochure in the app with Android's PdfRenderer: no PDF app required. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrochureViewerScreen(onBack: () -> Unit, viewModel: BrochureViewerViewModel = viewModel(factory = BrochureViewerViewModel.Factory)) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val file = (item?.state as? DownloadState.Downloaded)?.file
    val title = item?.brochure?.title.orEmpty()

    Scaffold(
        topBar = {
            WeldriteTopBar(title, onBack = onBack) {
                if (file != null) {
                    IconButton(onClick = { ExternalActions.sharePdf(context, file, title) }) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share))
                    }
                    IconButton(onClick = { ExternalActions.openPdf(context, file) }) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = stringResource(R.string.downloads_open_with))
                    }
                }
            }
        },
    ) { padding ->
        val current = item
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                current == null -> LoadingState()
                file != null -> PdfPages(file)
                current.state is DownloadState.Downloading -> LoadingState()
                else -> MessageState(
                    Icons.Outlined.PictureAsPdf,
                    stringResource(R.string.viewer_not_downloaded_title),
                    stringResource(R.string.viewer_not_downloaded_message),
                    actionLabel = stringResource(R.string.downloads_download),
                    onAction = viewModel::download,
                )
            }
        }
    }
}

/** PdfRenderer is not thread-safe: one instance per file, every call behind a lock. */
private class PdfDocument(file: File) : Closeable {
    private val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(descriptor)
    private val lock = Mutex()
    val pageCount: Int = renderer.pageCount

    /** Aspect ratio (width / height) of each page, for layout before rendering. */
    val aspectRatios: List<Float> = (0 until pageCount).map { index ->
        renderer.openPage(index).use { it.width.toFloat() / it.height.coerceAtLeast(1) }
    }

    suspend fun render(index: Int, widthPx: Int): Bitmap = withContext(Dispatchers.IO) {
        lock.withLock {
            renderer.openPage(index).use { page ->
                val height = (widthPx.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                createBitmap(widthPx, height).also { bitmap ->
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                }
            }
        }
    }

    override fun close() {
        renderer.close()
        descriptor.close()
    }
}

@Composable
private fun PdfPages(file: File) {
    val document = remember(file) { runCatching { PdfDocument(file) } }
    DisposableEffect(document) { onDispose { document.getOrNull()?.close() } }
    val pdf = document.getOrNull()
    if (pdf == null) {
        val context = LocalContext.current
        MessageState(
            Icons.Outlined.ErrorOutline,
            stringResource(R.string.viewer_error_title),
            stringResource(R.string.viewer_error_message),
            actionLabel = stringResource(R.string.downloads_open_with),
            onAction = { ExternalActions.openPdf(context, file) },
        )
        return
    }
    var zoomedPage by remember { mutableStateOf<Int?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        val pageWidthPx = with(LocalDensity.current) { minOf(maxWidth, 900.dp).toPx().toInt() }
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(pdf.pageCount) { index ->
                PdfPage(pdf, index, pageWidthPx, Modifier.widthIn(max = 900.dp).fillMaxWidth().clickable { zoomedPage = index })
            }
        }
    }
    zoomedPage?.let { index -> ZoomedPage(pdf, index) { zoomedPage = null } }
}

@Composable
private fun PdfPage(pdf: PdfDocument, index: Int, widthPx: Int, modifier: Modifier) {
    val bitmap by produceState<Bitmap?>(null, pdf, index, widthPx) { value = pdf.render(index, widthPx) }
    val description = stringResource(R.string.viewer_page, index + 1, pdf.pageCount)
    Box(modifier.aspectRatio(pdf.aspectRatios[index]).background(androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
        val page = bitmap
        if (page == null) CircularProgressIndicator()
        else Image(page.asImageBitmap(), contentDescription = description, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun ZoomedPage(pdf: PdfDocument, index: Int, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val widthPx = with(LocalDensity.current) { (maxWidth * 2).toPx().toInt().coerceAtMost(3000) }
                val bitmap by produceState<Bitmap?>(null, pdf, index) { value = pdf.render(index, widthPx) }
                bitmap?.let {
                    Image(
                        it.asImageBitmap(),
                        contentDescription = stringResource(R.string.viewer_page, index + 1, pdf.pageCount),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 6f)
                                    offset = if (scale == 1f) Offset.Zero else offset + pan
                                }
                            }
                            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                    )
                } ?: CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.extraLarge),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
            }
        }
    }
}
