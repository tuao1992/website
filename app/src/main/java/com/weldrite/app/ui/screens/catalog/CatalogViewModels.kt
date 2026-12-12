package com.weldrite.app.ui.screens.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.weldrite.app.core.AppContainer
import com.weldrite.app.data.preferences.CatalogFreshness
import com.weldrite.app.data.repository.CatalogFilter
import com.weldrite.app.data.repository.RefreshResult
import com.weldrite.app.data.repository.SortOrder
import com.weldrite.app.ui.container
import com.weldrite.app.ui.navigation.GroupRoute
import com.weldrite.content.model.Category
import com.weldrite.content.model.Product
import com.weldrite.content.model.ProductGroup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pull-to-refresh against the live website, shared by the catalogue screens. */
abstract class RefreshingViewModel(protected val container: AppContainer) : ViewModel() {
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _refreshFailed = Channel<Unit>(Channel.CONFLATED)
    /** Emits when a manual refresh could not reach weldrite.in. */
    val refreshFailed: Flow<Unit> = _refreshFailed.receiveAsFlow()

    val freshness: StateFlow<CatalogFreshness?> = container.catalog.catalogFreshness
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            if (container.catalog.refresh(force = true) is RefreshResult.Failed) _refreshFailed.trySend(Unit)
            _refreshing.value = false
        }
    }

    fun thumbnail(product: Product): String = container.productImages.thumbnail(product)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModel(container: AppContainer) : RefreshingViewModel(container) {

    private val _filter = MutableStateFlow(CatalogFilter())
    val filter: StateFlow<CatalogFilter> = _filter.asStateFlow()

    val groups: List<ProductGroup> = container.catalog.groups

    /** Categories of the selected group, for the second row of filter chips. */
    val categories: StateFlow<List<Category>> = container.catalog.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val products: Flow<PagingData<Product>> = _filter
        .flatMapLatest { container.catalog.pagedProducts(it) }
        .cachedIn(viewModelScope)

    fun selectGroup(slug: String?) = _filter.update { it.copy(groupSlug = slug, categorySlug = null) }

    fun selectCategory(slug: String?) = _filter.update { it.copy(categorySlug = slug) }

    fun setSort(sort: SortOrder) = _filter.update { it.copy(sort = sort) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { ProductsViewModel(container) } }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GroupViewModel(savedState: SavedStateHandle, container: AppContainer) : RefreshingViewModel(container) {

    private val route = savedState.toRoute<GroupRoute>()

    /** Null when a stale link names a group that no longer exists. */
    val group: ProductGroup? = container.catalog.group(route.slug)

    val applications: Map<String, List<String>> get() = container.seed.content.applications

    private val _category = MutableStateFlow(route.category)
    val category: StateFlow<String?> = _category.asStateFlow()

    val categories: StateFlow<List<Category>> = container.catalog.observeCategories()
        .map { all -> all.filter { group != null && it.slug in group.categorySlugs } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val products: Flow<PagingData<Product>> = _category
        .flatMapLatest { container.catalog.pagedProducts(CatalogFilter(groupSlug = route.slug, categorySlug = it)) }
        .cachedIn(viewModelScope)

    fun selectCategory(slug: String?) {
        _category.value = slug
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { GroupViewModel(createSavedStateHandle(), container) }
        }
    }
}
