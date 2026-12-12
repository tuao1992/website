package com.weldrite.app.ui.screens.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import com.weldrite.app.R
import com.weldrite.app.core.AppContainer
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.core.ProductImages
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.SectionHeader
import com.weldrite.app.ui.components.WeldriteTopBar
import com.weldrite.app.ui.container
import com.weldrite.app.ui.screens.home.PillarsSection
import com.weldrite.app.ui.screens.home.StatsRow
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.SiteContent

class SiteContentViewModel(private val container: AppContainer) : ViewModel() {
    val content: SiteContent get() = container.seed.content

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory { initializer { SiteContentViewModel(container) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onCertifications: () -> Unit,
    onContact: () -> Unit,
    viewModel: SiteContentViewModel = viewModel(factory = SiteContentViewModel.Factory),
) {
    val content = viewModel.content
    val company = content.company
    val context = LocalContext.current
    Scaffold(topBar = { WeldriteTopBar(stringResource(R.string.about_title), onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = padding,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(listOf("images/about/cpvc.jpg", "images/about/upvc.jpg")) { banner ->
                AsyncImage(
                    model = ProductImages.asset(banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                        .aspectRatio(13f / 6f).clip(MaterialTheme.shapes.large),
                )
            }
            item {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(20.dp)) {
                    SectionHeader(title = company.aboutHeadline, eyebrow = company.aboutEyebrow)
                    Text(
                        company.about,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Text(
                        stringResource(R.string.about_brand_of, company.brand, company.legalName, company.foundedYear),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            }
            item { StatsRow(company.stats) }
            item { PillarsSection(company.pillars) }
            item {
                Column(
                    Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(onClick = onCertifications, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.about_certifications), modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = onContact, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.cta_contact_title), modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = { ExternalActions.openUrl(context, content.contact.website) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.about_website), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificationsScreen(
    onBack: () -> Unit,
    onBrochures: () -> Unit,
    viewModel: SiteContentViewModel = viewModel(factory = SiteContentViewModel.Factory),
) {
    val content = viewModel.content
    Scaffold(topBar = { WeldriteTopBar(stringResource(R.string.certifications_title), onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp, top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                // The brand's own banner of certification marks.
                AsyncImage(
                    model = ProductImages.asset(content.heroSlides.first().image),
                    contentDescription = stringResource(R.string.certifications_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().aspectRatio(13f / 6f),
                )
            }
            item {
                Text(
                    stringResource(R.string.certifications_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            items(content.certifications, key = { it.id }) { cert ->
                OutlinedCard(
                    Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = 16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = Brand.Maroon, modifier = Modifier.size(28.dp))
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(cert.badge.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(cert.title, style = MaterialTheme.typography.titleMedium)
                            Text(cert.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val scope = if (cert.groups.isEmpty()) stringResource(R.string.certifications_scope_all)
                            else stringResource(
                                R.string.certifications_scope_groups,
                                cert.groups.joinToString { slug -> content.groups.firstOrNull { it.slug == slug }?.name ?: slug },
                            )
                            Text(scope, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = onBrochures, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.certifications_brochures), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
