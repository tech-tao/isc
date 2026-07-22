# ISC Phase 2 Grant Application — Content Design Spec

**Date:** 2026-07-22  
**Author:** Ran Tao (Tech-Tao Solutions Inc.)  
**Status:** Approved  
**Deadline:** 2026-08-04 14:00 ET

---

## Goal

Produce `documents/application-draft-EN.md` — a complete English-language draft of the ISC Phase 2 grant application that explicitly addresses all 8 Essential Outcomes (EOs), ready to be copied into the ISC portal submission form.

---

## Output File

`documents/application-draft-EN.md`

Format: Markdown (portal-format-agnostic; will be adapted to the ISC online form once the user reviews the form structure).

---

## Document Structure

### 1. Executive Summary (~300 words)
- Project name: "Deterministic AI-Assisted Building Permit Compliance Checking"
- Applicant: Tech-Tao Solutions Inc., Gatineau, Quebec
- TRL claim: TRL 7 for PDF/rule engine/bilingual output; TRL 4-5 for IFC/CAD components
- Core differentiator: deterministic, auditable, bilingual (EN/FR), NBC-specific, GCP Canada deployed
- Requested funding: $320,000 CAD over 18 months

### 2. Essential Outcomes Response (one subsection per EO — auto-reject if any missing)

**EO-1: 2D Drawing and BIM/IFC Model Processing**
- Already implemented: Apache PDFBox 3.x PDF parsing, text extraction, rule evaluation (TRL 7, live at demo URL)
- Phase 2 delivery: Month 1-6 — Apache Tika + IfcOpenShell JNI for IFC parsing; Month 7-12 — LibreDWG/Open Design Alliance SDK for DWG/RVT
- Evidence: working PDF pipeline, `POST /api/v1/pdf/extract` endpoint

**EO-2: NBC Part 3 and Part 9 Coverage + 3.2.2 Classification**
- Already implemented: 23 NBC Part 9 rules across 6 packages (structural, foundation, roofing, fire, exit, hvac)
- Phase 2 delivery: Month 6-12 — extend to NBC Part 3 (large/commercial buildings); building type classifier per NBC 3.2.2
- Evidence: `POST /api/v1/compliance/check`, rule implementations in isc-rules module

**EO-3: Deterministic Components (Non-Black-Box, Reproducible)**
- Already implemented: pure Java rule engine with `CompletableFuture` parallel execution; every result includes `rawEvidence`, `sourcePageNumber`, `nbcReference`; no neural network in decision path
- Architecture: rules are explicit if/then logic against extracted attributes; fully auditable
- Evidence: source code, Swagger UI at demo URL

**EO-4: Four Compliance Result Types**
- Already implemented: `PASS`, `FAIL`, `INFO_NOT_AVAILABLE`, `UNCERTAIN` with confidence scores (0.0–1.0) and NBC reference citations
- Evidence: live `GET /api/v1/compliance/benchmark` returning per-rule results with all four categories

**EO-5: Accuracy ≥90% Simple Rules, ≥80% Complex Rules**
- Already implemented: `GET /api/v1/compliance/benchmark` — 46 labeled synthetic test cases across 6 rule packages; returns `simpleRuleAccuracy`, `complexRuleAccuracy`, `eo5Compliant`
- Results (live): simpleRuleAccuracy = 1.000, complexRuleAccuracy = 1.000, eo5Compliant = true
- Phase 2: expand to 200+ test cases from real permit application PDFs (with AHJ partnership)
- Evidence: live demo URL + benchmark endpoint

**EO-6: Typical Canadian Building Permit Document Formats**
- Already implemented: PDF (the most common format in Canadian permit submissions)
- Phase 2: same timeline as EO-1 — IFC (Month 6), DWG/RVT (Month 12)
- Strategy: PDF-first reflects current municipal practice; CAD/BIM formats added as adoption grows

**EO-7: Canadian Data Residency**
- Already implemented: deployed on GCP Cloud Run, region `northamerica-northeast1` (Montreal)
- All data processed and stored in Canada; no cross-border data transfer
- Phase 2: add data retention policy, audit logging, PIPEDA compliance documentation
- Evidence: live URL on `nn.a.run.app` (northamerica-northeast1)

**EO-8: English/French Bilingual Support**
- Already implemented: full bilingual output in compliance rules (23 rules with `messageEn` + `messageFr`), bilingual PDF reports (iText 7, government-style layout), bilingual API responses (`?language=EN` / `?language=FR`)
- French decimal separator compliance: values formatted per French locale (`,` instead of `.`)
- Evidence: `POST /api/v1/compliance/check?language=FR` with `Accept: application/pdf`

### 3. Technical Architecture (~400 words)
Components:
- PDF Ingestion: Apache PDFBox 3.x → per-page text extraction
- Attribute Extraction: 19 regex patterns → BuildingAttributes (typed, structured)
- Rule Engine: 23 ComplianceRule implementations, parallel CompletableFuture, safeCheck isolation
- Report Generator: iText 7.2.5, bilingual PDF, government-style layout
- API Layer: Spring Boot 3.3.0, Java 21, OpenAPI 3.0 spec-first
- Deployment: GCP Cloud Run, `northamerica-northeast1`, CI/CD via GitHub Actions + Workload Identity Federation

Phase 2 additions:
- IFC Parser: IfcOpenShell via JNI wrapper
- DWG Parser: LibreDWG or Open Design Alliance SDK
- NBC Part 3 rules: additional rule packages
- WCAG 2.1 AA compliant web UI (React)

### 4. Competitive Positioning
Competitors: Archistar AI PreCheck, KOVA, Autodesk Construction Cloud, manual review
Differentiators: NBC-specific, bilingual EN/FR, deterministic (auditable), GCP Canada, open API

| Competitor | Limitation | Tech-Tao Advantage |
|---|---|---|
| Archistar AI PreCheck | Australian/US codes; no French; black-box AI | NBC-specific; native EN/FR; deterministic (auditable) |
| KOVA | Closed rule library; no IFC; no Canadian deployment | Open API; IFC (Phase 2); GCP Canada |
| Autodesk Construction Cloud | Generic platform; no NBC rules; expensive | Lightweight; NBC-specific; integrates with ACC |
| Manual review | 4–8 weeks; inconsistent; French municipalities need dedicated staff | <24h automated pre-check; bilingual; API-integrable |

### 5. Team & Recruitment Plan
- **Ran Tao** — Founder & Lead Developer, Tech-Tao Solutions Inc., Gatineau QC. Java/Spring Boot expert, 10+ years software development. Delivered TRL 7 prototype (current codebase).
- **Phase 2 Recruitment:**
  - Bilingual QA/Test Engineer (EN/FR), target Month 2
  - Building Code Subject Matter Expert (NBC Part 3 specialist), target Month 4
  - Co-op student (DEI — from underrepresented group), target Month 3 via uOttawa or Université Laval partnership

### 6. Budget — $320,000 CAD / 18 months

| Category | Amount | Notes |
|---|---|---|
| Internal R&D Labour | $195,000 (61%) | Ran Tao $85/h all-inclusive × 1,500h; QA engineer $65/h × 500h; SME $90/h × 200h |
| Subcontracting (≤1/3 R&D) | $55,000 (17%) | French professional translation; IFC/BIM specialist; legal/compliance review |
| GCP Canada Infrastructure | $28,000 (9%) | Cloud Run, Artifact Registry, Cloud Build, Storage (18 months) |
| Software Licences & Tools | $18,000 (6%) | iText commercial licence, BIM parsing libraries, test tooling |
| Training & Professional Development | $12,000 (4%) | NBC Part 3 training, WCAG accessibility certification |
| Equipment | $12,000 (3.75%) | Development workstations, CAD format testing hardware |
| **Total** | **$320,000** | |

Payment milestones:
- M1 (Month 6): IFC parser + NBC Part 3 rule framework → $110,000
- M2 (Month 12): DWG/RVT support + expanded benchmark (200+ cases) → $130,000
- M3 (Month 18): Full prototype + municipal pilot demonstration → $80,000

### 7. Inclusivity Statement
Specific measures (not generic statements):
1. **DEI Recruitment**: recruit ≥1 co-op student from underrepresented group (women in STEM, newcomers to Canada, Indigenous persons) via uOttawa/Université Laval co-op programs
2. **Accessibility**: product UI will meet WCAG 2.1 AA (screen reader support, colour contrast compliance)
3. **Bilingual as Inclusion**: native French support reduces barriers for French-speaking municipal staff in Quebec and other francophone regions — this is inclusion by design
4. **Location**: Tech-Tao is in Gatineau, a bilingual community; founder is an immigrant with direct experience of language and cultural barriers in professional settings

### 8. Conclusion (~100 words)
- Restate: working prototype at TRL 7, live demo, measurable accuracy, bilingual, GCP Canada
- Ask: $320,000 CAD to complete full-format support (IFC/DWG) and NBC Part 3 coverage
- Vision: help Canadian municipalities reduce permit review backlogs while maintaining code compliance accuracy

---

## Writing Constraints

- English only (highlight bilingual implementation as a feature, not bilingual document)
- All EOs must appear as explicit section headers — evaluator will check each one
- Use exact numbers where available: 23 rules, 46 test cases, simpleAccuracy ≥ 0.95
- Reference live demo URL: `https://isc-api-kl5gtcpsmq-nn.a.run.app`
- Reference Swagger UI: `https://isc-api-kl5gtcpsmq-nn.a.run.app/swagger-ui.html`
- Reference benchmark endpoint: `GET /api/v1/compliance/benchmark`
- Budget must use "all-inclusive" labour rates (salary + benefits + overhead)
- Do not reference external URLs in the body (ISC evaluators read self-contained documents)
- Inclusivity section must be specific — generic DEI statements score poorly
- Word count target: 3,000–4,500 words total

---

## EO Coverage Checklist (for self-review after drafting)

- [ ] EO-1: mentions PDF (implemented) + IFC/DWG (Phase 2 with timeline)
- [ ] EO-2: mentions Part 9 (implemented) + Part 3 (Phase 2)
- [ ] EO-3: explicitly uses word "deterministic" and "auditable"; mentions rule evidence chain
- [ ] EO-4: lists all four result types by name
- [ ] EO-5: states specific accuracy numbers and references benchmark endpoint
- [ ] EO-6: mentions PDF + planned IFC/DWG/RVT formats
- [ ] EO-7: names `northamerica-northeast1` and Canadian data residency
- [ ] EO-8: mentions EN/FR bilingual, bilingual PDF reports, French locale formatting
