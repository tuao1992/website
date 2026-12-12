package com.weldrite.tools.sync

import com.weldrite.content.model.Brochure
import com.weldrite.content.model.Certification
import com.weldrite.content.model.Company
import com.weldrite.content.model.Contact
import com.weldrite.content.model.Dealer
import com.weldrite.content.model.HeroSlide
import com.weldrite.content.model.ProductGroup
import kotlinx.serialization.Serializable

/** tools/content-sync/curated.json: the hand-maintained part of the app's content. */
@Serializable
data class CuratedFile(
    val company: Company,
    val contact: Contact,
    val heroSlides: List<HeroSlide>,
    val groups: List<ProductGroup>,
    val applications: Map<String, List<String>>,
    val brochures: List<Brochure>,
    val certifications: List<Certification>,
    val dealers: List<Dealer>,
    /** Site images to bundle as app assets (hero slides, group tiles, About banners). */
    val images: List<ImageSource>,
)

/** A weldrite.in image to bundle at [asset] (a path inside app assets), scaled to [maxWidth]. */
@Serializable
data class ImageSource(val asset: String, val url: String, val maxWidth: Int)
