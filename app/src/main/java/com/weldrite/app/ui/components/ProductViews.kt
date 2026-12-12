package com.weldrite.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.Product

/**
 * A product photo on a white plate (as on weldrite.in, in both themes). [placeholder] — usually
 * the bundled thumbnail — shows instantly and stays if the network image cannot load.
 */
@Composable
fun PhotoPlate(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: Any? = null,
    inset: Dp = 8.dp,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val fallback = if (placeholder != null) rememberAsyncImagePainter(placeholder) else ColorPainter(Brand.PhotoPlate)
    Box(modifier.background(Brand.PhotoPlate)) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = fallback,
            error = fallback,
            fallback = fallback,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize().padding(inset),
        )
    }
}

/** Grid card: photo, name, category and the first benefit line. */
@Composable
fun ProductCard(product: Product, imageModel: Any?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        PhotoPlate(imageModel, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                product.categoryName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                product.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            product.benefits.firstOrNull()?.let { first ->
                Spacer(Modifier.height(4.dp))
                Text(
                    first,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
