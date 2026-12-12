# weldrite.in: site analysis and app mapping

This page records how weldrite.in is built and how each part of it maps to the app. It was checked against
the live site on 25 Nov 2026, and the catalogue snapshot was taken on 12 Dec 2026.

## Platform

- WordPress with WooCommerce, used as a catalogue only: no prices, no cart, "Read more" instead of "Add to
  cart". Pages are built with Elementor on the "Transpi" theme, and product pages use WooLentor templates.
- Plugins: Contact Form 7 6.1.3, Click to Chat for WhatsApp, WPCargo (a leftover from the theme demo).
- LiteSpeed server, PHP 8.3.
- The public, read-only WooCommerce Store API (`/wp-json/wc/store/v1/products`, `/products/categories`)
  serves the full catalogue as JSON. The app and the content-sync tool both read it.

## Sitemap

From `wp-sitemap.xml`:

| URL | Content | In the app |
|---|---|---|
| `/` | Home | **Home** tab |
| `/about/` | Company profile | **About** (from Home and Profile) |
| `/products/` | All products | **Products** tab |
| `/solvent-cements/`, `/ball-valve/`, `/teflon-tape/`, `/adhesives-instant-glue/`, `/cleaner/`, `/waterproofing/` | The six range pages | **Category** screen with category chips |
| `/product/<slug>/` (37) | Product pages | **Product details**; links open in the app |
| `/product-category/<slug>/` (11) | WooCommerce categories | Category chips within each range |
| `/contact/` | Contact cards, map, lead form | **Contact** tab |
| `/become-a-distributor/` | Distributor form | **Become a distributor** |
| Menu "Download" → `/wp-content/uploads/2026/10/Weldrite-Brochure-2026.pdf` | Current brochure | **Downloads** tab (with the three earlier brochures) |
| `/privacy-policy/` | Privacy policy | Linked from Profile and Settings |
| `/track-form/` | WPCargo shipment tracking, not linked from the menu | Not included: a theme leftover unrelated to Weldrite |
| `/my-account/` | WooCommerce account | Not included: the site has no customer accounts in use |
| `/home-three/` | Theme demo page | Not included |

## Navigation

The site menu is HOME · ABOUT US · PRODUCTS ▸ (six ranges) · CONTACT US · DOWNLOAD · BECOME A DISTRIBUTOR,
plus a floating WhatsApp button.

The app's bottom navigation is Home · Products · Dealers · Downloads · Contact. About, Certifications, Become
a distributor, Profile and Settings are one tap away. WhatsApp is offered wherever the site offers it.

## Ranges and categories

All 37 products are covered:

| Range (menu) | Products | WooCommerce categories |
|---|---|---|
| Solvent Cements | 15 | CPVC 5, UPVC 7, PVC 1, ABS 1, Primer 1 |
| Ball Valve | 3 | Ball Valve |
| Teflon Tape | 6 | Teflon Tape |
| Adhesives & Instant Glue | 7 | Adhesives 6, Rubber Lubricant 1 |
| Cleaner | 3 | Cleaner |
| Waterproofing | 3 | Waterproofing |

A product whose category is in no menu range yet still appears under All products and in search.

## Home page → Home screen

| Site section (top to bottom) | App |
|---|---|
| Header: logo, menu | Top bar with logo, search and profile |
| Slider: all-products banner (phones) and five range slides (CPVC, UPVC, PVC, Teflon, Epoxy) | Hero slider with the same six images; each slide opens its range |
| Banner badges: NSF/ANSI 14, IAPMO, ISO 9001:2015, Bluestream USA, Lo-VOC, ASTM, Make in India | Certified-quality highlight, then **Certifications** |
| Intro: "Weldrite Solvent Cement – Your Trusted Bonding Partner", "Strong & Reliable Solvent Cement" | Same copy; "Discover more" opens the catalogue |
| Stats: 17+ years, 200+ distributors, Pan India, ISO | Stats row |
| "What we do" / "Why Weldrite?" (three cards) | Three pillar cards |
| "What we provide" / "Our Products" | Range tiles with product counts |
| — | **New launches** (newest products, from the live catalogue) |
| "Why choose us?" / "We Bond Strength & Reliability." (six points) | Same six points |
| Lead form (name, phone, role, pincode) | Call-back form with the same fields, sent by WhatsApp or email |
| Footer: about, social links, products, contact, © | Footer with address, phone, email and copyright |

## Other pages → screens

- **Product page** (image, name, description, packaging table) → **Product details**. It adds highlights,
  how to apply, applications, certifications, related products, share and inquiry. The parser cleans the
  site's HTML (see below), so every table renders properly.
- **Contact** has Call Us 24/7 (+91) 7498911130, Mail Us At info@sindhucon.com, the address (Tulsi Darpan,
  Sector 28, Vashi, Navi Mumbai) and a Google Map. **Contact** has the same cards with call, email, WhatsApp
  and directions, plus the inquiry form: Name, Company, Mobile, Email, City, State, Message.
- **Become a distributor** has First/Last name, Email, Phone, GSTIN, Address, State, Pincode and Description.
  The app form has the same fields plus the firm's name, and validates the GSTIN format.
- **About** (company profile, ISO since 2007, Bluestream USA technology) → **About**.

## Brand

- **Fonts:** Outfit for headings (600/700) and DM Sans for body text (400/500/700), both bundled.
- **Colours:** maroon `#8D3132`, navy `#020E28`, cream `#FFFBD6`, deep maroon `#360606`, tan `#D8A265`,
  charcoal `#333333`, grey text `#848484`, section grey `#F8F8F8` and rose card `#FFF8F8`. The app's light
  and dark Material 3 schemes are built from these.
- **Social:** facebook.com/weldritescps, instagram.com/weldrite.india and the Sindhucon LinkedIn company page.

## Brochures

| File | Size | In the app |
|---|---|---|
| `2026/10/Weldrite-Brochure-2026.pdf` | 2.6 MB | Weldrite Brochure 2026 (current, linked from the menu) |
| `2026/03/Brochure-2026-New_compressed….pdf` | 2.0 MB | Weldrite Brochure 2026 (March edition) |
| `2025/04/WELDRITE-BROCHURE-2025.pdf` | 5.7 MB | Weldrite Brochure 2025 |
| `2025/04/WELDRITE-BROCHURE-2.pdf` | 6.8 MB | Weldrite Product Catalogue 2025 |

## Not on the site, so not in the app

- **Prices and online ordering.** The site is a catalogue, and inquiries replace a cart.
- **A dealer list.** The Dealers tab shows the head office and a WhatsApp request for the nearest dealer in
  the chosen state and city. Set `Config.DEALERS_FEED_URL` once Weldrite publishes a list.

## Website issues

These turned up during the analysis. The app works around them, but they are worth fixing on the site:

1. **The contact forms lose data.** In the Contact Form 7 lead form, Name and Pincode share the field name
   `text-707`. The distributor form uses `text-707` for First name, Last name, GSTIN, Address, State and
   Pincode. Only one value per name reaches Weldrite, so most of what people type is lost. The app sends
   inquiries by WhatsApp or email instead.
2. **Typos:**
   - "Internatioal" on the home page
   - "Portable Water" where the labels say POTABLE
   - "Drairage"

   The app corrects them in its copy.
3. **Product HTML quirks**, all handled by the app's parser:
   - Teflon tape tables missing `<tr>` rows
   - an entity-escaped ball valve table
   - a first packaging row stranded above the table on UPVC 542 and 929
   - stray "g+" text before some tables
   - "Description:" labels inside descriptions
   - malformed sizes such as "11/4″" (meaning 1 1/4″)
4. **The footer copyright** still reads "Weldrite @2025".
5. **Leftover theme pages** (`/track-form/`, `/home-three/`, `/my-account/`) are public and listed in the
   sitemap.
6. **TLS certificates rotate between certificate authorities**: Google Trust Services, Sectigo and Let's
   Encrypt within three months. That is why certificate pinning ships switched off (see README › Security).
