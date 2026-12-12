# GSTIN Bulk Lookup

**One HTML file. Double-click it.** No install, no npm, no server, no account.

Paste or drop a list of Indian **GSTINs**, get back a checked, enriched table —
registered business name, full address, status, PAN, state, holder type — and
export it to Excel, CSV, PDF or JSON.

![The tool with a vendor master loaded: 8 found, 4 validated only, 2 invalid](docs/screenshot.png)

```
gstin-lookup.html        ← the whole application (80 KB)
samples/                 ← files to try it with
```

Open `gstin-lookup.html` in Chrome, Edge, Firefox or Safari. That's the install.

---

## Try it in 30 seconds

1. Open **`gstin-lookup.html`**.
2. Press **Load sample**, then **Look up**. Twelve valid GSTINs are decoded; two
   deliberately broken ones are flagged with the reason.
3. Drag **`samples/vendor-master.xlsx`** onto the **Reference data** box and press
   **Look up** again. Now eight of them come back with a name and address.

---

## How you get names and addresses without an API key

A GSTIN is a structured code, not a lookup key you can expand offline. It
encodes the state, the holder's PAN and the type of holder — but **not** the
business name or address. Those live in GSTN's registry, and GSTN's own Search
Taxpayer page is captcha-gated with terms that forbid scraping. There is no
honest keyless live API, so this tool does not pretend there is one.

Instead it works from data you already have.

### Drop in reference data ← the practical route

Almost every business already holds GSTIN → name → address mappings:

| Where to look | What it gives you |
|---|---|
| Vendor or customer master exported from Tally, SAP, Zoho, Busy | GSTIN, legal name, full address — everything |
| Purchase or sales register | GSTIN, party name, usually the address |
| **GSTR-2A / GSTR-2B JSON**, free from the GST portal for any return period | Every supplier GSTIN you transacted with, plus trade name |
| A previous JSON export from this tool | Everything a past lookup found — reuse it forever |

Drop any of those on the **Reference data** box. Columns are detected
automatically — `GSTIN` / `GST No` / `ctin`, `Legal Name` / `Party Name` / `lgnm`,
a single `Address` column or separate `City` / `State` / `Pincode`, and so on — so
an untouched ERP export usually just works. Tally, Busy and SAP exports normally
put the company name, a report title and a date range *above* the real header
row, so the header is searched for rather than assumed to be row 1. CSV, TSV,
XLSX and JSON are all read **inside the page**; nothing is uploaded. Add several
files; later ones win.

Two details worth knowing:

- **A typo in your reference file can never answer a lookup.** Every reference
  row is validated before it is indexed, and rows that fail are counted and
  dropped.
- **Same-PAN inference.** If a GSTIN is not in your file but another
  registration under the same PAN is, the legal name carries over — same PAN
  means the same legal entity. That row is marked *Validated only* and names the
  registration it borrowed from. The address is left blank, because a different
  state registration has a different address.

### Without any reference data

Every GSTIN is still checked for structure, state code, embedded PAN and check
digit, and the tool reports what the code itself proves: **state of
registration, PAN, type of PAN holder** (company / LLP / partnership /
proprietor / trust / …), registration serial and registration class (regular,
TDS, TCS, UIN).

Those rows are labelled **Validated only**, never *Found*. Enough to clean a
5,000-row list, catch every typo before it reaches a filing, route vendors by
state, and separate companies from proprietors.

### If you do have an API key

Section 3 accepts a key for gstincheck.co.in, Appyflow, or any URL containing
`{gstin}`, used only for GSTINs your reference data misses. The key stays in the
page and is sent only to the provider you picked.

One honest caveat: a page opened from a file can only call APIs that permit
cross-origin browser requests, and most GST providers do not. When that happens
you get a clear message saying so rather than a silent failure. Reference data
needs no network at all and is the reliable route.

---

## What you get back

Every GSTIN produces exactly one row — nothing is silently skipped — tagged:

| Result | Meaning |
|---|---|
| **Found** | Matched in your reference data, or returned by the API |
| **Validated only** | Valid GSTIN, decoded, but no name/address available |
| **Invalid GSTIN** | Failed structure, state code, PAN or check digit — with the reason |
| **Not found** | The API says no taxpayer exists under it |
| **Lookup failed** | The API call failed — with what went wrong |

Click any row for the full detail, including where each fact came from. Search
across names, cities, PANs and messages; sort any column; click a counter to
filter.

**Exports** contain exactly the rows you are looking at, failures included:

- **Excel (.xlsx)** — 27 columns, frozen header, autofilter, plus a summary sheet
- **CSV** — UTF-8 with BOM, so Excel opens Indian business names correctly
- **PDF** — opens your browser's print view; choose *Save as PDF*
- **JSON** — full records, and re-loadable as reference data later

---

## Privacy

Everything runs in the page. Your GSTIN list and your vendor master are read by
JavaScript in your own browser and never leave the machine — there is no server
to send them to. The only exception is the optional live API, which you have to
switch on yourself.

---

## Sample files

| File | What it is |
|---|---|
| `samples/vendors.csv` | A purchase-register-shaped list: vendors, GSTINs, PO numbers — including a typo, a truncated GSTIN and an `N/A`. Drop it on box 1. |
| `samples/vendor-master.xlsx` | A vendor master with names and addresses. Drop it on box 2. |
| `samples/reference-example.csv` | The same thing as CSV. |
| `samples/gstr2b-sample.json` | A GSTR-2B file shaped exactly as the GST portal exports it. |
| `samples/tally-style-export.csv` | An export with a company name, report title and date range above the header — the shape Tally and Busy actually produce. |

Business names in the sample files are invented placeholders marked
`(SAMPLE DATA)` on structurally valid GSTINs. They exercise the tool; they do not
describe any real business.

---

## Checking it still works

There is no build step and no test runner to install. Instead the page carries
its own checks: open it with **`#selftest`** on the end of the address
(`.../gstin-lookup.html#selftest`) and it runs 29 assertions against the real
code and reports pass/fail.

They cover the check-digit algorithm (anchored to GSTINs published in GST
documentation, not to itself), validation and decoding, CSV quoting and
delimiter detection, header detection under title rows, every accepted
reference format, same-PAN inference, the guarantee that a typo in a reference
file can never answer a lookup, CSV formula-injection escaping, and an
`.xlsx` written and then read back with its non-ASCII text intact.

Run it after any edit to the file.

## Notes

- **Browser support:** current Chrome, Edge, Firefox or Safari. Reading `.xlsx`
  uses the browser's built-in decompression; if yours is too old the tool says so
  and asks for CSV instead.
- **Size:** comfortable with a few thousand GSTINs — 2,000 resolve in well under
  a second. There is no batch limit.
- **Verify before you act.** Registration status changes. For anything with legal
  or financial consequence, confirm against
  <https://services.gst.gov.in/services/searchtp>.
- **Earlier version.** This replaced a Node + React two-service build. If you
  ever want that — a real server, guaranteed API access, a test suite — it is in
  this repository's history at commit `77f1674`.

## Licence

MIT.
