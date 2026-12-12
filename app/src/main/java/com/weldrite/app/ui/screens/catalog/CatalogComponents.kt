package com.weldrite.app.ui.screens.catalog

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.weldrite.app.R
import com.weldrite.app.data.preferences.CatalogFreshness
import com.weldrite.app.data.repository.SortOrder
import com.weldrite.app.ui.components.LoadingState
import com.weldrite.app.ui.components.MessageState
import com.weldrite.app.ui.components.ProductCard
import com.weldrite.content.model.Product

/** Paged product grid with loading and empty states; [header] scrolls with the grid. */
@Composable
fun ProductGrid(
    products: LazyPagingItems<Product>,
    imageFor: (Product) -> Any,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    emptyTitle: String = stringResource(R.string.catalog_empty_title),
    emptyMessage: String = stringResource(R.string.catalog_empty_message),
    header: LazyGridScope.() -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        header()
        val refresh = products.loadState.refresh
        when {
            refresh is LoadState.Loading && products.itemCount == 0 ->
                item(span = { GridItemSpan(maxLineSpan) }) { LoadingState(Modifier.padding(48.dp)) }
            refresh is LoadState.NotLoading && products.itemCount == 0 ->
                item(span = { GridItemSpan(maxLineSpan) }) { MessageState(Icons.Outlined.SearchOff, emptyTitle, emptyMessage) }
        }
        items(
            count = products.itemCount,
            key = products.itemKey { it.id },
            contentType = products.itemContentType { "product" },
        ) { index ->
            products[index]?.let { product ->
                ProductCard(product, imageFor(product), onClick = { onProductClick(product.slug) })
            }
        }
        if (products.loadState.append is LoadState.Loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
}

/** A horizontal row of single-choice filter chips with an "All" option first. */
@Composable
fun <T> ChipRow(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    allLabel: String,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(allLabel) }) }
        items(options) { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
fun SortMenu(current: SortOrder, onSort: (SortOrder) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = stringResource(R.string.sort_title))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(stringResource(order.label())) },
                    onClick = {
                        onSort(order)
                        open = false
                    },
                    trailingIcon = { if (order == current) Icon(Icons.Outlined.Check, contentDescription = null) },
                )
            }
        }
    }
}

private fun SortOrder.label(): Int = when (this) {
    SortOrder.RECOMMENDED -> R.string.sort_recommended
    SortOrder.NAME_ASC -> R.string.sort_name_asc
    SortOrder.NAME_DESC -> R.string.sort_name_desc
    SortOrder.NEWEST -> R.string.sort_newest
}

/** "Catalogue updated 5 minutes ago" or the date of the bundled snapshot. */
@Composable
fun FreshnessText(freshness: CatalogFreshness?, modifier: Modifier = Modifier) {
    freshness ?: return
    val text = if (freshness.fromLiveSite) {
        val ago = DateUtils.getRelativeTimeSpanString(
            freshness.updatedAtMillis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
        ).toString()
        stringResource(R.string.catalog_updated_live, ago)
    } else {
        stringResource(R.string.catalog_updated_bundled, DateUtils.formatDateTime(null, freshness.updatedAtMillis, DateUtils.FORMAT_SHOW_DATE))
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}
