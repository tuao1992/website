# Sample files

Open `../gstin-lookup.html` and try these.

| File | Drop it on | What it shows |
|---|---|---|
| `vendors.csv` | **1 · GSTINs to look up** | A purchase register. 14 GSTINs including a wrong check digit, a truncated entry and an `N/A` — so you can see how bad rows are reported rather than skipped. |
| `vendor-master.xlsx` | **2 · Reference data** | A vendor master with names and addresses. Reading it needs no plugin — the page unzips the .xlsx itself. |
| `reference-example.csv` | **2 · Reference data** | The same data as CSV, for the simpler path. |
| `gstr2b-sample.json` | **2 · Reference data** | A GSTR-2B file shaped exactly as the GST portal exports it. Gives supplier GSTINs and trade names (a GST return carries no address). |
| `tally-style-export.csv` | **either box** | Company name, report title and date range sitting above the header — the shape Tally and Busy actually produce. The header is found anyway. |

The business names here are invented placeholders marked `(SAMPLE DATA)`,
attached to structurally valid GSTINs. They exist to exercise the tool and do not
describe any real business.
