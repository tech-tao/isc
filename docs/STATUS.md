# ISC MVP — Session Status Note

**Updated:** 2026-07-19  
**Deadline:** 2026-08-04 14:00 ET (16 days remaining)  
**Applicant:** Tech-Tao Solutions Inc. (ran.tao@tech-tao.com)

---

## What We Have Built

### Day 1-2 ✅ (tag: v0.1.0-day1-2)
- Maven multi-module skeleton: `isc-common` → `isc-pdf` / `isc-rules` / `isc-report` → `isc-api`
- Apache PDFBox 3.x PDF text extraction (`PdfExtractionService`)
- `POST /api/v1/pdf/extract` — accepts PDF, returns per-page text (JSON)
- Swagger UI at `/swagger-ui.html`
- OpenAPI-first: `isc-api.yaml` → code-generated `PdfApi` interface

### Day 3-4 ✅ (tag: v0.2.0-day3-4)
- 23 NBC Part 9 compliance rules across 6 packages (structural, foundation, roofing, fire, exit, hvac)
- `BuildingAttributeExtractor` — 19 regex patterns, PDF text → structured attributes
- `RuleEngine` — parallel `CompletableFuture` execution, safeCheck isolation
- `POST /api/v1/compliance/check` — PDF in → `ComplianceReport` JSON out
- 4 result types: PASS / FAIL / INFO_NOT_AVAILABLE / UNCERTAIN with confidence scores + evidence
- `RuleMetadataLoader` — bilingual NBC titles loaded from `rules-metadata.json`

### Day 5 ✅ (tag: v0.3.0-day5)
- `messageFr` added to all 23 rules (French decimal separator: `.replace('.', ',')`)
- `ComplianceReportGenerator` (iText 7.2.5) — Letter-size government-style PDF:
  - Header (company, file name, date)
  - Verdict banner (PASS / FAIL / INCOMPLETE + counts)
  - Summary table (23 rows, bilingual titles from RuleMetadataLoader)
  - Findings section (FAIL + UNCERTAIN only, with actual/required/page/narrative)
  - Footer
- `POST /api/v1/compliance/check` now serves **both** JSON and PDF:
  - `Accept: application/json` → existing JSON response (unchanged)
  - `Accept: application/pdf` → bilingual PDF report
  - Language: `?language=EN` (default) or `?language=FR`
- **EO-8 satisfied:** Bilingual EN/FR output

**Current test count: 131 tests, all green**

---

## What We Still Need (for EO compliance)

### Must-Have for Application
| EO | Requirement | Status | Notes |
|----|------------|--------|-------|
| EO-1 | CAD/IFC file support | ❌ Not started | LibreDWG / IfcOpenShell; complex |
| EO-2/3 | NBC Part 9 rules engine | ✅ Done | 23 rules |
| EO-4 | PASS/FAIL/INA/UNCERTAIN | ✅ Done | With confidence scores |
| EO-5 | Accuracy benchmarking ≥90%/≥80% | ❌ Not started | Need test PDFs + metrics endpoint |
| EO-6 | DWG/RVT/IFC format | ❌ Not started | Linked to EO-1 |
| EO-8 | Bilingual EN/FR | ✅ Done | Day 5 |

### Infrastructure
- [ ] GCP Cloud Run deployment (`northamerica-northeast1` for Canadian data residency)
  - [x] Dockerfile created (Task 1)
  - [x] GitHub Actions workflow created (Task 3) — `scripts/gcp-setup.sh` setup required before push to main
  - [ ] GCP setup pending: execute `scripts/gcp-setup.sh` to provision resources and set GitHub Secrets
- [ ] Public demo URL for the application evaluators

### Application Document
- [ ] Written grant application (the ISC Phase 2 application form)
- [ ] Addresses all 8 EOs explicitly (auto-reject if any EO is not addressed)
- Template/draft is in `documents/ISC_Application_Plan_TechTao.docx`

---

## What To Do Next Session

### Option A — Push for EO-5 (Accuracy Benchmarking) — ~Day 6
Evaluators want to see ≥90% accuracy on simple rules, ≥80% on complex.
- Create a small set of test PDFs (synthetic, with known ground truth)
- Add `GET /api/v1/compliance/benchmark` endpoint that runs the suite and returns accuracy metrics
- This is high-value for the application narrative

### Option B — GCP Cloud Run Deployment — ~Day 6-7
Get a live demo URL before writing the application.
- `Dockerfile` for the Spring Boot fat jar
- `gcloud run deploy` to `northamerica-northeast1`
- Without a live URL, the application is weaker

### Option C — Work on the Application Document — Any Day
The written application is what actually gets submitted. The code is the prototype evidence.
- Open `documents/ISC_Application_Plan_TechTao.docx`
- Write EO-by-EO response using the implemented features as evidence
- Deadline: 2026-08-04 14:00 ET

**Recommended order:** B (deploy) → A (benchmark) → C (write application)
A live URL makes the application much stronger. Benchmarking gives concrete accuracy numbers to cite.

---

## Key Technical Decisions (locked)
- Spring Boot 3.3.0, Java 21, Maven multi-module
- groupId: `com.techtao.isc`, 5 modules
- API-first: `isc-api.yaml` is source of truth, openapi-generator generates interfaces
- `scanBasePackages = "com.techtao.isc"` on `IscApiApplication` (picks up cross-module @Component beans)
- iText 7.2.5 (AGPL — acceptable for demo)
- Deploy target: GCP Cloud Run, `northamerica-northeast1`

## Where to Find Things
| Thing | Location |
|-------|----------|
| OpenAPI spec | `isc-api/src/main/resources/openapi/isc-api.yaml` |
| Rule implementations | `isc-rules/src/main/java/com/techtao/isc/rules/nbc/` |
| PDF generator | `isc-report/src/main/java/com/techtao/isc/report/ComplianceReportGenerator.java` |
| Rule metadata (bilingual) | `isc-rules/src/main/resources/rules-metadata.json` |
| Design specs | `docs/superpowers/specs/` |
| Implementation plans | `docs/superpowers/plans/` |
| Grant instructions | `documents/grant-instructions-and-procedures-call-004.pdf` |
| Application draft | `documents/ISC_Application_Plan_TechTao.docx` |
