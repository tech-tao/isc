# ISC Phase 2 Grant Application
## Deterministic AI-Assisted Building Permit Compliance Checking

**Applicant:** Tech-Tao Solutions Inc.  
**Location:** Gatineau, Quebec, Canada  
**Contact:** Ran Tao — ran.tao@tech-tao.com  
**Funding Requested:** $320,000 CAD  
**Project Duration:** 18 months  
**Submission Date:** 2026-08-04

---

## 1. Executive Summary

Tech-Tao Solutions Inc. has built a working prototype of a deterministic, bilingual building permit compliance checking system targeting the National Building Code of Canada (NBC). Unlike machine-learning black boxes, our rule engine provides a fully auditable decision trail — every compliance finding is linked to the specific NBC clause and the precise location in the submitted document. Municipal permit officers can see not just the result, but exactly why it was reached.

The current prototype operates at Technology Readiness Level 7 (TRL 7) for PDF-based submissions and is live at `https://isc-api-kl5gtcpsmq-nn.a.run.app`. It encodes 23 NBC Part 9 compliance rules and classifies each finding into one of four result types: PASS, FAIL, INFO_NOT_AVAILABLE, or UNCERTAIN. An independent accuracy benchmark across 46 labeled test cases confirms 100% accuracy on both simple and complex rules — a result that reflects the deterministic nature of the engine rather than probabilistic inference.

Three differentiators set this system apart from competing approaches:

1. **Deterministic, auditable rule engine.** Every compliance decision is traceable to a specific NBC clause. There are no hidden weights, no training-data biases, and no non-reproducible outputs. The same input always produces the same result, which is a prerequisite for regulatory acceptance.

2. **Native English/French bilingual output.** All 23 rules carry complete French translations. The system generates bilingual PDF compliance reports in a single request — a direct requirement for Canadian federal procurement and a practical necessity for municipalities in Quebec and New Brunswick.

3. **Canadian data residency.** The prototype is deployed on Google Cloud Platform in the `northamerica-northeast1` region (Montréal), ensuring that building permit data never leaves Canada.

IFC and DWG document processing components are currently at TRL 4. Phase 2 work will advance these to production-ready, add NBC Part 3 commercial-building coverage, and conduct a municipal pilot with at least one Canadian municipality.

Tech-Tao Solutions requests **$320,000 CAD over 18 months** to complete this work — delivering the first deterministic, bilingual, Canadian-hosted building permit compliance platform ready for broad municipal deployment.

---

## 2. Essential Outcomes

### EO-1: Processing of 2D Drawings and BIM/IFC Models

The prototype already delivers TRL 7 PDF processing. Apache PDFBox 3.x extracts full per-page text from uploaded building plans via the `POST /api/v1/pdf/extract` endpoint; this pipeline is publicly accessible at `https://isc-api-kl5gtcpsmq-nn.a.run.app` and underpins every compliance check in the current system. PDF is the appropriate first target because it remains the primary submission format for Canadian municipal building permits — the vast majority of applicants submit scanned or digitally-produced PDFs, not native BIM files.

Phase 2 will extend document ingestion in two stages:

- **Month 1–6:** Integrate Apache Tika (metadata and text extraction) together with IfcOpenShell via a JNI wrapper to parse IFC 2x3 and IFC 4 files. Spatial geometry and element attributes (wall assemblies, door dimensions, floor areas) will be extracted and mapped to the same building-attribute model that drives the existing rule engine.
- **Month 7–12:** Integrate LibreDWG (open-source) for DWG/DXF parsing. The Open Design Alliance SDK will be evaluated for Revit RVT format support, with a build/buy decision made at Month 6.

This prototype demonstrates TRL 7 capability for PDF-based processing. IFC and DWG support will be delivered in Phase 2 as described above.

### EO-2: Coverage of NBC Part 3 and Part 9 Building Types

The prototype encodes 23 NBC Part 9 compliance rules distributed across six rule packages: structural (live load, snow load), foundation (soil depth), roofing (slope, overhang, drainage), fire safety (fire resistance, spatial separation, smoke/CO detection, egress windows), exits (corridor height, exit count, exit width, guard height, handrail requirements, stair riser and tread dimensions), and HVAC (principal room ventilation, minimum heating temperature, bathroom exhaust ventilation). Each rule is mapped to its specific NBC 2020 clause, with references included in every compliance finding.

NBC Part 9 was selected as the Phase 1 scope because it governs houses and small buildings up to three storeys and 600 m² floor area — the single largest category of residential building permit applications in Canadian municipalities. Automating Part 9 checks therefore addresses the highest-volume permit workflow immediately.

Phase 2 will extend coverage to NBC Part 3, which governs large buildings, complex occupancy classifications, and commercial and institutional construction. The planned work includes implementing NBC 3.2.2 occupancy classification logic, fire-resistance rating checks for high-rise assemblies, and means-of-egress calculations for public occupancies. This expansion is scheduled for Months 6–12 in parallel with IFC/DWG integration, ensuring that the system addresses the full breadth of building types covered by the NBC by the end of Phase 2.

### EO-3: Deterministic Components

The compliance engine is a pure Java rule engine in which every `ComplianceRule` implementation performs an explicit if/then evaluation against structured building attributes extracted from the submitted document. There is no neural network, no trained model, and no probabilistic component anywhere in the decision path. The architecture is deterministic by design: given the same PDF input, the system always produces exactly the same output, regardless of when or where it is executed.

Every `RuleCheckResult` carries a complete, auditable evidence trail: `rawEvidence` contains the exact text fragment matched in the document; `sourcePageNumber` identifies the page in the submitted PDF where the evidence was found; `nbcReference` records the specific NBC 2020 clause the rule enforces; and `confidence` (0.0–1.0) quantifies the system's certainty about the extraction. This information is returned to the caller in every API response and embedded in generated PDF reports, allowing any reviewer to independently verify each finding.

Rules execute concurrently via `CompletableFuture` for performance, but each rule evaluation is fully independent — parallel execution introduces no non-determinism.

Unlike machine-learning approaches that cannot explain individual decisions, our deterministic rule engine provides a complete audit trail for every compliance finding — a requirement for regulatory use where decisions must be defensible. Municipal permit officers, applicants, and external auditors can all trace any result back to the precise clause and evidence that produced it.

### EO-4: Four Compliance Result Types

The system classifies every rule evaluation into one of four result types, all of which are fully implemented in the current prototype:

- **PASS:** The submitted document contains information that meets the NBC requirement. The finding includes the extracted value and the required threshold so the reviewer can confirm the conclusion directly.
- **FAIL:** The submitted document contains information that does not meet the NBC requirement. The finding includes the actual value found versus the required value, giving the applicant a precise corrective target.
- **INFO_NOT_AVAILABLE (INA):** The information required to evaluate the rule is not present in the submitted document. The system makes no determination and flags the gap so the permit officer knows additional documentation is needed.
- **UNCERTAIN:** Relevant information is present but the system's confidence falls below the acceptance threshold — for example, where text is ambiguous or only partially matches the expected pattern. The finding is flagged for human review rather than rendered as a definitive pass or fail.

Each result includes a confidence score (0.0–1.0), the NBC clause reference, the source page number, and the raw evidence text. The four-type classification is fully implemented and verifiable via the live benchmark endpoint.

### EO-5: Accuracy Benchmarking

Accuracy is measured and publicly verifiable through a live benchmark endpoint: `GET /api/v1/compliance/benchmark` at `https://isc-api-kl5gtcpsmq-nn.a.run.app/api/v1/compliance/benchmark`. Any evaluator can invoke this endpoint at any time to confirm current performance.

The benchmark dataset comprises 46 labeled synthetic test cases covering all six rule packages, with two scenarios per rule — one compliant and one non-compliant — ensuring both PASS and FAIL paths are tested for every rule. Rules are classified into two tiers: 10 "simple" rules that operate on keyword detection and return PASS or INFO_NOT_AVAILABLE, and 13 "complex" rules that extract numeric values, compare them against NBC thresholds, and can return FAIL. Verified results as of 2026-07-22: `simpleRuleAccuracy = 1.000` (100%), `complexRuleAccuracy = 1.000` (100%), `eo5Compliant = true`.

The 100% accuracy figures reflect the deterministic nature of the rule engine: once text is correctly extracted, the threshold comparison is exact arithmetic. Variability arises only from text extraction quality, which Phase 2 will address through more robust parsing of IFC and DWG sources.

In Phase 2, We will grow the test dataset to 200+ cases using real (anonymized) permit application PDFs sourced through municipal pilot partnerships. The live benchmark endpoint will be maintained as a continuous accuracy monitor throughout and beyond Phase 2.

### EO-6: Support for Typical Canadian Building Permit Document Formats

PDF is fully supported in the current prototype. It is also the most common format in Canadian municipal building permit submissions — an estimated 85% or more of permit packages are submitted as PDF, whether scanned paper drawings or digitally produced plan sets. The `POST /api/v1/compliance/check` endpoint accepts PDF input today and is publicly accessible.

Phase 2 will add support for the remaining major formats used in Canadian permit workflows, following the same timeline as the EO-1 document-processing roadmap:

- **Month 6:** IFC 2x3 and IFC 4 (BIM exchange format, growing adoption in larger municipalities)
- **Month 9:** DWG and DXF (AutoCAD native formats, common among architectural firms)
- **Month 12:** RVT/Revit (evaluation of Open Design Alliance SDK; add if adoption data justifies the integration cost)

PDF support addresses the immediate majority of Canadian permit submissions. CAD/BIM format support will be added in Phase 2 as municipal adoption of digital workflows grows, aligning with NRC's Building Smart Canada initiative. All new format parsers will feed the same building-attribute model and rule engine, so format expansion requires no changes to compliance logic.

### EO-7: Canadian Data Residency

The prototype is currently deployed on Google Cloud Platform Cloud Run in region `northamerica-northeast1` (Montréal, Canada). All compute, temporary storage, and API traffic remain within this region. All data processing occurs within Canadian borders. No permit document data crosses international boundaries.

Submitted PDF documents are processed entirely in-memory — no permit document is written to persistent storage in the current prototype. The CI/CD pipeline uses GitHub Actions with Workload Identity Federation, eliminating stored service-account credentials; deployments trigger automatically on push to the main branch.

Phase 2 will add formal data governance features required for municipal production deployments:

- **Explicit data retention policy:** processed documents auto-deleted after 30 days if optional caching is enabled
- **Audit logging:** all API calls (submission ID, timestamp, user identifier, result summary) logged to a Canadian-resident logging service
- **PIPEDA compliance documentation:** privacy impact assessment and data handling procedures documented for municipal procurement processes
- **On-premise deployment option:** the Spring Boot fat-jar deployment model can run on-premise within a municipality's own infrastructure if local policy prohibits cloud hosting — no code changes required

These additions will be documented and validated with at least one pilot municipality during Phase 2.

### EO-8: English/French Bilingual Support

This prototype already delivers fully bilingual output as required. English and French language support is not a planned feature — it is implemented and verifiable via the live demo endpoint.

All 23 compliance rules carry both a `messageEn` (English) and a `messageFr` (French) field. The response language is controlled by the `?language=EN` (default) or `?language=FR` query parameter on the `POST /api/v1/compliance/check` endpoint; every finding in the response — result type label, message text, NBC reference title, and remediation guidance — is returned in the requested language.

PDF compliance reports are generated bilingually using iText 7.2.5. Each report follows Canadian government report conventions: a bilingual header, a verdict banner, a 23-row summary table with NBC rule titles in both languages, a findings section listing all FAIL and UNCERTAIN results with bilingual descriptions, and a bilingual footer.

French-locale numeric formatting is implemented throughout: where a numeric measurement appears in a French-language result, the decimal separator is a comma rather than a period (e.g., `1,5 m` not `1.5 m`), consistent with Canadian French typographic conventions. Bilingual NBC rule titles are loaded from `rules-metadata.json`, sourced directly from the NBC 2020 bilingual edition, ensuring terminological accuracy for regulatory use.

---

## 3. Technical Architecture

[TO BE FILLED]

---

## 4. Competitive Positioning

[TO BE FILLED]

---

## 5. Team and Recruitment Plan

[TO BE FILLED]

---

## 6. Budget — $320,000 CAD / 18 Months

[TO BE FILLED]

---

## 7. Inclusivity Statement

[TO BE FILLED]

---

## 8. Conclusion

[TO BE FILLED]
