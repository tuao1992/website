package com.weldrite.app.ui.screens.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.weldrite.app.R
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.ui.components.CheckList
import com.weldrite.app.ui.components.LoadingState
import com.weldrite.app.ui.components.MessageState
import com.weldrite.app.ui.components.NumberedSteps
import com.weldrite.app.ui.components.PhotoPlate
import com.weldrite.app.ui.components.ProductCard
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.components.WidthClass
import com.weldrite.app.ui.components.widthClass
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.PackagingTable
import com.weldrite.content.model.Product

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onGroupClick: (String, String?) -> Unit,
    onInquiry: (String) -> Unit,
    onCertifications: () -> Unit,
    onBrochures: () -> Unit,
    viewModel: ProductDetailViewModel = viewModel(factory = ProductDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val loaded = state as? ProductDetailState.Loaded
    val product = loaded?.product
    var zoomed by rememberSaveable { mutableStateOf(false) }
    val whatsAppText = product?.let { stringResource(R.string.product_whatsapp_message, it.name, it.permalink) }.orEmpty()

    Scaffold(
        topBar = {
            WeldriteTopBar(stringResource(R.string.product_details_title), onBack = onBack) {
                if (product != null) {
                    IconButton(onClick = { ExternalActions.share(context, "${product.name}\n${product.permalink}", product.name) }) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share))
                    }
                }
            }
        },
        bottomBar = {
            if (product != null) {
                BottomAppBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    IconButton(onClick = { ExternalActions.whatsApp(context, viewModel.contact.whatsapp, whatsAppText) }) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(R.string.action_whatsapp), tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { ExternalActions.dial(context, viewModel.contact.phone) }) {
                        Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.action_call), tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { onInquiry(product.slug) }, modifier = Modifier.padding(end = 8.dp)) {
                        Text(stringResource(R.string.product_send_inquiry))
                    }
                }
            }
        },
    ) { padding ->
        when (val s = state) {
            ProductDetailState.Loading -> LoadingState(Modifier.padding(padding))
            ProductDetailState.NotFound -> MessageState(
                Icons.Outlined.Inventory2,
                stringResource(R.string.product_missing_title),
                stringResource(R.string.product_missing_message),
                modifier = Modifier.padding(padding),
            )
            is ProductDetailState.Loaded -> {
                val image: @Composable (Modifier) -> Unit = { modifier ->
                    Box(modifier.clickable { zoomed = true }) {
                        PhotoPlate(
                            viewModel.fullImage(s.product),
                            contentDescription = s.product.name,
                            placeholder = viewModel.placeholder(s.product),
                            modifier = Modifier.fillMaxSize(),
                            inset = 20.dp,
                        )
                        Icon(
                            Icons.Outlined.ZoomIn,
                            contentDescription = stringResource(R.string.product_zoom),
                            tint = Brand.Charcoal,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                        )
                    }
                }
                if (widthClass() == WidthClass.EXPANDED) {
                    Row(Modifier.fillMaxSize().padding(padding)) {
                        image(Modifier.weight(0.45f).fillMaxHeight().padding(24.dp))
                        LazyColumn(Modifier.weight(0.55f), contentPadding = PaddingValues(vertical = 16.dp)) {
                            details(s, viewModel, onGroupClick, onProductClick, onCertifications, onBrochures)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                        item { image(Modifier.fillMaxWidth().widthIn(max = 520.dp).aspectRatio(1f)) }
                        details(s, viewModel, onGroupClick, onProductClick, onCertifications, onBrochures)
                    }
                }
                if (zoomed) ZoomDialog(viewModel.fullImage(s.product), s.product.name, viewModel.placeholder(s.product)) { zoomed = false }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.details(
    s: ProductDetailState.Loaded,
    viewModel: ProductDetailViewModel,
    onGroupClick: (String, String?) -> Unit,
    onProductClick: (String) -> Unit,
    onCertifications: () -> Unit,
    onBrochures: () -> Unit,
) {
    val product = s.product
    item {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.group?.let { group -> AssistChip(onClick = { onGroupClick(group.slug, null) }, label = { Text(group.name) }) }
                AssistChip(
                    onClick = { s.group?.let { onGroupClick(it.slug, product.categorySlug) } },
                    label = { Text(product.categoryName) },
                )
            }
            Text(
                product.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() },
            )
            if (product.sku.isNotBlank()) {
                Text(stringResource(R.string.product_sku, product.sku), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    if (product.benefits.isNotEmpty()) {
        section(R.string.product_benefits) { CheckList(product.benefits) }
    }
    if (product.usage.isNotEmpty()) {
        section(R.string.product_how_to_apply) { NumberedSteps(product.usage) }
    }
    if (product.description.isNotBlank()) {
        section(R.string.product_description) {
            Text(product.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (!product.packaging.isEmpty()) {
        section(R.string.product_packaging) { PackagingTableCard(product.packaging) }
    }
    if (s.applications.isNotEmpty()) {
        section(R.string.product_applications) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                s.applications.forEach { use ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
                        Text(use, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        }
    }
    if (s.certifications.isNotEmpty()) {
        section(R.string.product_certifications) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.certifications.forEach { cert ->
                    SuggestionChip(
                        onClick = onCertifications,
                        label = { Text(cert.badge) },
                        icon = { Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }
        }
    }
    item {
        val context = LocalContext.current
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            viewModel.brochure?.let { brochure ->
                OutlinedCard(onClick = onBrochures, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(stringResource(R.string.product_brochure_title), style = MaterialTheme.typography.titleSmall)
                            Text(brochure.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
            if (product.permalink.isNotBlank()) {
                TextButton(onClick = { ExternalActions.openUrl(context, product.permalink) }) {
                    Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.view_on_website), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    if (s.related.isNotEmpty()) {
        item {
            Text(
                stringResource(R.string.product_related),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 10.dp).semantics { heading() },
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(s.related, key = { it.id }) { related ->
                    ProductCard(related, viewModel.thumbnail(related), onClick = { onProductClick(related.slug) }, modifier = Modifier.width(160.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun LazyListScope.section(title: Int, content: @Composable () -> Unit) {
    item {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
            )
            content()
        }
    }
}

/** The packaging table, styled like weldrite.in's: maroon header, one row per pack size. */
@Composable
fun PackagingTableCard(table: PackagingTable, modifier: Modifier = Modifier) {
    val weight = { column: Int -> if (column == 0) 1.5f else 1f }
    Card(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().background(Brand.Maroon).padding(horizontal = 14.dp, vertical = 12.dp)) {
            table.headers.forEachIndexed { i, header ->
                Text(header, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(weight(i)))
            }
        }
        table.rows.forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
                row.forEachIndexed { i, cell ->
                    Text(
                        cell.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (i == 0) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(weight(i)),
                    )
                }
            }
            if (index < table.rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Full-screen photo with pinch-to-zoom and pan. */
@Composable
private fun ZoomDialog(model: String, description: String, placeholder: String?, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.White)) {
            AsyncImage(
                model = model,
                contentDescription = description,
                placeholder = placeholder?.let { coil3.compose.rememberAsyncImagePainter(it) },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.extraLarge),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
            }
            Text(
                description,
                style = MaterialTheme.typography.titleSmall,
                color = Brand.Navy,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
            )
        }
    }
}
