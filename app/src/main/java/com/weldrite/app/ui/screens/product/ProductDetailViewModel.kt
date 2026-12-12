package com.weldrite.app.ui.screens.product

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.weldrite.app.core.AppContainer
import com.weldrite.app.ui.container
import com.weldrite.app.ui.navigation.ProductRoute
import com.weldrite.content.model.Brochure
import com.weldrite.content.model.Certification
import com.weldrite.content.model.Contact
import com.weldrite.content.model.Product
import com.weldrite.content.model.ProductGroup
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

sealed interface ProductDetailState {
    data object Loading : ProductDetailState
    data object NotFound : ProductDetailState
    data class Loaded(
        val product: Product,
        val group: ProductGroup?,
        val applications: List<String>,
        val certifications: List<Certification>,
        val related: List<Product>,
    ) : ProductDetailState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModel(savedState: SavedStateHandle, private val container: AppContainer) : ViewModel() {

    private val slug = savedState.toRoute<ProductRoute>().slug
    private val content get() = container.seed.content

    val contact: Contact get() = content.contact
    val brochure: Brochure? get() = content.brochures.firstOrNull { it.current }

    val state: StateFlow<ProductDetailState> = container.catalog.observeProduct(slug)
        .mapLatest { product ->
            if (product == null) return@mapLatest ProductDetailState.NotFound
            val group = container.catalog.groupForCategory(product.categorySlug)
            ProductDetailState.Loaded(
                product = product,
                group = group,
                applications = content.applications[product.categorySlug].orEmpty(),
                certifications = content.certifications.filter { it.appliesTo(group?.slug) },
                related = container.catalog.related(product),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductDetailState.Loading)

    fun categoryName(slug: String): String? = content.categories.firstOrNull { it.slug == slug }?.name

    fun fullImage(product: Product): String = container.productImages.full(product)
    fun placeholder(product: Product): String? = container.productImages.placeholder(product)
    fun thumbnail(product: Product): String = container.productImages.thumbnail(product)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ProductDetailViewModel(createSavedStateHandle(), container) }
        }
    }
}
