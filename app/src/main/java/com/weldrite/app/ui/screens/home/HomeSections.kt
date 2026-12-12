package com.weldrite.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.weldrite.app.R
import com.weldrite.app.core.ExternalActions
import com.weldrite.app.core.ProductImages
import com.weldrite.app.data.repository.GroupSummary
import com.weldrite.app.data.repository.InquiryChannel
import com.weldrite.app.ui.components.CheckList
import com.weldrite.app.ui.components.ContentMaxWidth
import com.weldrite.app.ui.components.Eyebrow
import com.weldrite.app.ui.components.PhotoPlate
import com.weldrite.app.ui.components.ProductCard
import com.weldrite.app.ui.components.SectionHeader
import com.weldrite.app.ui.components.columns
import com.weldrite.app.ui.screens.contact.InquiryFormFields
import com.weldrite.app.ui.screens.contact.InquiryFormState
import com.weldrite.app.ui.screens.contact.SendInquiryActions
import com.weldrite.app.ui.theme.Brand
import com.weldrite.content.model.Certification
import com.weldrite.content.model.Company
import com.weldrite.content.model.HeroSlide
import com.weldrite.content.model.Pillar
import com.weldrite.content.model.Product
import com.weldrite.content.model.SiteContent
import com.weldrite.content.model.Stat
import kotlinx.coroutines.delay
import java.time.Year

private val SectionPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp)

private fun Modifier.section() = this.widthIn(max = ContentMaxWidth).fillMaxWidth()

/** Banner carousel; advances every few seconds unless the user is dragging it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeroCarousel(slides: List<HeroSlide>, onSlideClick: (HeroSlide) -> Unit, modifier: Modifier = Modifier) {
    if (slides.isEmpty()) return
    val pager = rememberPagerState { slides.size }
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(pager, dragging) {
        if (dragging) return@LaunchedEffect
        while (true) {
            delay(4_500)
            pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
        }
    }
    Box(modifier.section()) {
        HorizontalPager(pager, modifier = Modifier.fillMaxWidth().aspectRatio(13f / 6f)) { page ->
            val slide = slides[page]
            AsyncImage(
                model = ProductImages.asset(slide.image),
                contentDescription = stringResource(R.string.hero_slide_description, slide.title, slide.subtitle),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clickable { onSlideClick(slide) },
            )
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                .background(Brand.Navy.copy(alpha = 0.35f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(slides.size) { index ->
                val active = index == pager.currentPage
                Box(
                    Modifier.size(width = if (active) 18.dp else 7.dp, height = 7.dp)
                        .background(if (active) Brand.Cream else Brand.Cream.copy(alpha = 0.55f), RoundedCornerShape(50)),
                )
            }
        }
    }
}

@Composable
fun NotificationPrompt(onAllow: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier.section().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(stringResource(R.string.notification_prompt_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.notification_prompt_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Row(Modifier.padding(top = 4.dp)) {
                    TextButton(onClick = onAllow) { Text(stringResource(R.string.notification_prompt_allow)) }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.notification_prompt_dismiss)) }
                }
            }
        }
    }
}

/** "Weldrite Solvent Cement – Your Trusted Bonding Partner" with the welcome copy. */
@Composable
fun IntroSection(company: Company, onDiscover: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.section().padding(SectionPadding)) {
        AsyncImage(
            model = ProductImages.asset("images/home/intro.jpg"),
            contentDescription = stringResource(R.string.intro_image_description),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(3f / 2f).clip(MaterialTheme.shapes.large),
        )
        Spacer(Modifier.height(20.dp))
        Eyebrow(company.tagline)
        Spacer(Modifier.height(8.dp))
        Text(company.headline, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text(company.welcome, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        company.highlights.forEach { item ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
                Text(item, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onDiscover, shape = MaterialTheme.shapes.small) {
            Text(stringResource(R.string.home_discover_more))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsRow(stats: List<Stat>, modifier: Modifier = Modifier) {
    val perRow = columns(compact = 2, medium = 4, expanded = 4)
    FlowRow(
        modifier.section().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = perRow,
    ) {
        stats.forEach { stat ->
            Column(
                Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
                    .padding(vertical = 16.dp, horizontal = 12.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stat.value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    stat.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** NSF/ANSI 14 headline plus the other marks printed on Weldrite's labels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CertificationHighlight(certifications: List<Certification>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val lead = certifications.firstOrNull() ?: return
    Card(
        onClick = onClick,
        modifier = modifier.section().padding(horizontal = 20.dp, vertical = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Cream, contentColor = Brand.Navy),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Verified, contentDescription = null, tint = Brand.Maroon, modifier = Modifier.size(28.dp))
                Text(
                    stringResource(R.string.home_cert_eyebrow).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Brand.Maroon,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(lead.title, style = MaterialTheme.typography.titleLarge)
            Text(lead.detail, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                certifications.drop(1).take(4).forEach { cert ->
                    AssistChip(
                        onClick = onClick,
                        label = { Text(cert.badge) },
                        colors = AssistChipDefaults.assistChipColors(labelColor = Brand.Navy),
                        border = BorderStroke(1.dp, Brand.Tan),
                    )
                }
            }
            Text(
                stringResource(R.string.home_cert_view),
                style = MaterialTheme.typography.labelLarge,
                color = Brand.Maroon,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** "What we provide / Our Products": the website's six product groups. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupsSection(
    groups: List<GroupSummary>,
    onGroupClick: (String) -> Unit,
    onAllProducts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val perRow = columns(compact = 2, medium = 3, expanded = 6)
    Box(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.section().padding(SectionPadding)) {
            SectionHeader(
                title = stringResource(R.string.home_products_title),
                eyebrow = stringResource(R.string.home_products_eyebrow),
            )
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = perRow,
            ) {
                groups.forEach { summary ->
                    GroupTile(summary, onClick = { onGroupClick(summary.group.slug) }, modifier = Modifier.weight(1f))
                }
                // Keep the last row's tiles the same width as the others.
                repeat((perRow - groups.size % perRow) % perRow) { Spacer(Modifier.weight(1f)) }
            }
            TextButton(onClick = onAllProducts, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.home_products_view_all))
            }
        }
    }
}

@Composable
private fun GroupTile(summary: GroupSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(onClick = onClick, modifier = modifier, colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        PhotoPlate(ProductImages.asset(summary.group.image), contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(summary.group.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
            Text(
                pluralStringResource(R.plurals.product_count, summary.productCount, summary.productCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun NewLaunchesSection(
    products: List<Product>,
    imageFor: (Product) -> Any,
    onProductClick: (String) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.section().padding(vertical = 28.dp)) {
        SectionHeader(
            title = stringResource(R.string.home_new_launches),
            eyebrow = stringResource(R.string.home_new_launches_eyebrow),
            modifier = Modifier.padding(horizontal = 20.dp),
            trailing = { TextButton(onClick = onSeeAll) { Text(stringResource(R.string.home_see_all)) } },
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(products, key = { it.id }) { product ->
                ProductCard(product, imageFor(product), onClick = { onProductClick(product.slug) }, modifier = Modifier.width(168.dp))
            }
        }
    }
}

/** "What we do / Why Weldrite?": the website's three navy cards. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillarsSection(pillars: List<Pillar>, modifier: Modifier = Modifier) {
    val perRow = columns(compact = 1, medium = 3, expanded = 3)
    Column(modifier.section().padding(SectionPadding)) {
        SectionHeader(
            title = stringResource(R.string.home_pillars_title),
            eyebrow = stringResource(R.string.home_pillars_eyebrow),
            centered = true,
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            maxItemsInEachRow = perRow,
        ) {
            pillars.forEach { pillar ->
                Column(
                    Modifier.weight(1f).background(Brand.Navy, MaterialTheme.shapes.medium).padding(24.dp),
                ) {
                    Text(pillar.title, style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.height(12.dp))
                    pillar.points.forEachIndexed { i, point ->
                        Text(
                            "${i + 1}. $point",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color(0xFFD5D9E3),
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReasonsSection(reasons: List<String>, modifier: Modifier = Modifier) {
    Column(modifier.section().padding(SectionPadding)) {
        SectionHeader(
            title = stringResource(R.string.home_reasons_title),
            eyebrow = stringResource(R.string.home_reasons_eyebrow),
        )
        Spacer(Modifier.height(18.dp))
        CheckList(reasons)
    }
}

/** The website's maroon lead form, as a working callback request. */
@Composable
fun CallbackCard(
    form: InquiryFormState,
    roles: List<String>,
    onSend: (InquiryChannel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier.section().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Brand.Maroon),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp)) {
            Text(stringResource(R.string.callback_title), style = MaterialTheme.typography.headlineSmall, color = Brand.Cream)
            Text(
                stringResource(R.string.callback_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Cream.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Card(
            Modifier.fillMaxWidth().padding(12.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(16.dp)) {
                InquiryFormFields(form, roles)
                SendInquiryActions(form, onSend)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CtaRow(onContact: () -> Unit, onDistributor: () -> Unit, modifier: Modifier = Modifier) {
    val perRow = columns(compact = 1, medium = 2, expanded = 2)
    FlowRow(
        modifier.section().padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = perRow,
    ) {
        CtaCard(Icons.Outlined.SupportAgent, R.string.cta_contact_title, R.string.cta_contact_body, onContact, Modifier.weight(1f))
        CtaCard(Icons.Outlined.Handshake, R.string.cta_distributor_title, R.string.cta_distributor_body, onDistributor, Modifier.weight(1f))
    }
}

@Composable
private fun CtaCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: Int, body: Int, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Brand.Rose, contentColor = Brand.Navy),
        border = BorderStroke(1.dp, Brand.Maroon),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Brand.Maroon, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = Brand.Charcoal)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Brand.Maroon)
        }
    }
}

/** The website's maroon footer: logo, about, social links and contact details. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FooterSection(content: SiteContent, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val contact = content.contact
    Box(modifier.fillMaxWidth().background(Brand.Maroon), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.section().padding(horizontal = 20.dp, vertical = 28.dp)) {
            Image(
                painterResource(R.drawable.logo_weldrite),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.height(44.dp),
            )
            Spacer(Modifier.height(18.dp))
            FooterHeading(stringResource(R.string.footer_about))
            Text(content.company.footerAbout, style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White)
            TextButton(onClick = onAbout, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.footer_about_link), color = Brand.Cream)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                content.company.social.forEach { link ->
                    AssistChip(
                        onClick = { ExternalActions.openUrl(context, link.url) },
                        label = { Text(link.label) },
                        colors = AssistChipDefaults.assistChipColors(labelColor = Brand.Cream),
                        border = BorderStroke(1.dp, Brand.Cream.copy(alpha = 0.6f)),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            FooterHeading(stringResource(R.string.footer_connect))
            FooterLink(Icons.Outlined.LocationOn, contact.address) {
                ExternalActions.openMap(context, contact.latitude, contact.longitude, content.company.brand)
            }
            FooterLink(Icons.Outlined.Call, contact.phoneDisplay) { ExternalActions.dial(context, contact.phone) }
            FooterLink(Icons.Outlined.Email, contact.email) { ExternalActions.email(context, contact.email, "", "") }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brand.Cream.copy(alpha = 0.35f)))
            Text(
                stringResource(R.string.footer_copyright, Year.now().value, content.company.legalName),
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Cream,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun FooterHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = Brand.Cream, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun FooterLink(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = text },
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = Brand.Cream, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.padding(start = 10.dp))
    }
}
