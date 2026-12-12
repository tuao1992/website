package com.weldrite.app.ui.screens.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.weldrite.app.R
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.core.ProductImages
import com.weldrite.app.ui.components.MessageState
import com.weldrite.app.ui.components.PhotoPlate
import com.weldrite.app.ui.components.WeldriteTopBar

/** Products tab: every product, filterable by the website's groups and categories. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    onProductClick: (String) -> Unit,
    onSearch: () -> Unit,
    onGroupDetails: (String) -> Unit,
    viewModel: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val freshness by viewModel.freshness.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val products = viewModel.products.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }
    val failed = stringResource(R.string.catalog_refresh_failed)
    LaunchedEffect(viewModel) { viewModel.refreshFailed.collect { snackbar.showSnackbar(failed) } }
    val selectedGroup = viewModel.groups.firstOrNull { it.slug == filter.groupSlug }
    val groupCategories = categories.filter { selectedGroup != null && it.slug in selectedGroup.categorySlugs }

    Scaffold(
        topBar = {
            WeldriteTopBar(stringResource(R.string.products_title)) {
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.action_search)) }
                SortMenu(filter.sort, viewModel::setSort)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize().padding(padding)) {
            ProductGrid(products, viewModel::thumbnail, onProductClick, Modifier.fillMaxSize()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        ChipRow(
                            options = viewModel.groups,
                            selected = selectedGroup,
                            label = { it.name },
                            allLabel = stringResource(R.string.filter_all_products),
                            onSelect = { viewModel.selectGroup(it?.slug) },
                        )
                        if (groupCategories.size > 1) {
                            Spacer(Modifier.height(4.dp))
                            ChipRow(
                                options = groupCategories,
                                selected = groupCategories.firstOrNull { it.slug == filter.categorySlug },
                                label = { it.name },
                                allLabel = stringResource(R.string.filter_all_in_group, selectedGroup!!.name),
                                onSelect = { viewModel.selectCategory(it?.slug) },
                            )
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            FreshnessText(freshness, Modifier.weight(1f))
                            if (selectedGroup != null) {
                                TextButton(onClick = { onGroupDetails(selectedGroup.slug) }) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.group_about), modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A website product group ("Solvent Cements") with its own category filter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onSearch: () -> Unit,
    viewModel: GroupViewModel = viewModel(factory = GroupViewModel.Factory),
) {
    val group = viewModel.group
    val context = LocalContext.current
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selected by viewModel.category.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val products = viewModel.products.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            WeldriteTopBar(group?.name ?: stringResource(R.string.products_title), onBack = onBack) {
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.action_search)) }
            }
        },
    ) { padding ->
        if (group == null) {
            MessageState(
                Icons.Outlined.Info,
                stringResource(R.string.group_missing_title),
                stringResource(R.string.group_missing_message),
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize().padding(padding)) {
            ProductGrid(products, viewModel::thumbnail, onProductClick, Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PhotoPlate(
                                ProductImages.asset(group.image),
                                contentDescription = null,
                                modifier = Modifier.size(96.dp),
                            )
                            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                                Text(group.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    group.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = { ExternalActions.openUrl(context, group.webUrl) },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(stringResource(R.string.view_on_website), modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                        if (categories.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            ChipRow(
                                options = categories,
                                selected = categories.firstOrNull { it.slug == selected },
                                label = { it.name },
                                allLabel = stringResource(R.string.filter_all_in_group, group.name),
                                onSelect = { viewModel.selectCategory(it?.slug) },
                            )
                        }
                    }
                }
            }
        }
    }
}
