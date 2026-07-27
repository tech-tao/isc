# ISC Phase 2 Grant Application
## Deterministic AI-Assisted Building Permit Compliance Checking

**Applicant:** Tech-Tao Solutions Inc.  
**Location:** Gatineau, Quebec, Canada  
**Contact:** Ran Tao — ran.tao@tech-tao.com  
**Funding Requested:** $320,000 CAD  
**Project Duration:** 18 months  
**Submission Date:** 2026-08-05 (Deadline: August 5, 2026 14:00 ET)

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

### EO-1: Processing of 2D Drawing Files and BIM/IFC Models

The prototype already delivers TRL 7 PDF processing. Apache PDFBox 3.x extracts full per-page text from uploaded building plans via the `POST /api/v1/pdf/extract` endpoint; this pipeline is publicly accessible at `https://isc-api-kl5gtcpsmq-nn.a.run.app` and underpins every compliance check in the current system. PDF is the appropriate first target because it remains the primary submission format for Canadian municipal building permits — the vast majority of applicants submit scanned or digitally-produced PDFs, not native BIM files.

Phase 2 will extend document ingestion to the full range of typical Canadian permit submission formats in two stages:

- **Month 1–6:** Integrate Apache Tika (metadata and text extraction) together with IfcOpenShell via a JNI wrapper to parse IFC 2x3 and IFC 4 files. Spatial geometry and element attributes (wall assemblies, door dimensions, floor areas) will be extracted and mapped to the same building-attribute model that drives the existing rule engine.
- **Month 7–12:** Integrate LibreDWG (open-source) for DWG/DXF parsing (Month 9 target). The Open Design Alliance SDK will be evaluated for Revit RVT format support, with a build/buy decision made at Month 6.

This prototype demonstrates TRL 7 capability for PDF-based processing. IFC, DWG, and RVT support will be delivered in Phase 2 as described above.

### EO-2: Coverage of NBC Part 3 and Part 9 Building Types

The prototype encodes 23 NBC Part 9 compliance rules distributed across six rule packages: structural (live load, snow load), foundation (soil depth), roofing (slope, overhang, drainage), fire safety (fire resistance, spatial separation, smoke/CO detection, egress windows), exits (corridor height, exit count, exit width, guard height, handrail requirements, stair riser and tread dimensions), and HVAC (principal room ventilation, minimum heating temperature, bathroom exhaust ventilation). Each rule is mapped to its specific NBC 2020 clause, with references included in every compliance finding.

NBC Part 9 was selected as the Phase 1 scope because it governs houses and small buildings up to three storeys and 600 m² floor area — the single largest category of residential building permit applications in Canadian municipalities. Automating Part 9 checks therefore addresses the highest-volume permit workflow immediately.

Phase 2 will extend coverage to NBC Part 3, which governs large buildings, complex occupancy classifications, and commercial and institutional construction. The planned work includes implementing NBC 3.2.2 occupancy classification logic, fire-resistance rating checks for high-rise assemblies, and means-of-egress calculations for public occupancies. This expansion is scheduled for Months 6–12 in parallel with IFC/DWG integration, ensuring that the system addresses the full breadth of building types covered by the NBC by the end of Phase 2.

### EO-3: Deterministic Components

The compliance engine is a pure Java rule engine in which every `ComplianceRule` implementation performs an explicit if/then evaluation against structured building attributes extracted from the submitted document. There is no neural network, no trained model, and no probabilistic component anywhere in the decision path. The architecture is deterministic by design: given the same PDF input, the system always produces exactly the same output, regardless of when or where it is executed. This is implemented using machine-executable compliance rules encoded directly in Java, with each rule referencing the specific NBC 2020 clause it enforces.

Every `RuleCheckResult` carries a complete, auditable evidence trail: `rawEvidence` contains the exact text fragment matched in the document; `sourcePageNumber` identifies the page in the submitted PDF where the evidence was found; `nbcReference` records the specific NBC 2020 clause the rule enforces; and `confidence` (0.0–1.0) quantifies the system's certainty about the extraction. This information is returned to the caller in every API response and embedded in generated PDF reports, allowing any reviewer to independently verify each finding.

Rules execute concurrently via `CompletableFuture` for performance, but each rule evaluation is fully independent — parallel execution introduces no non-determinism. Unlike machine-learning approaches that cannot explain individual decisions, our deterministic rule engine provides a complete audit trail for every compliance finding — a requirement for regulatory use where decisions must be defensible.

### EO-4: Human-in-the-Loop Workflows and Traceability

Human oversight is embedded at every layer of the system. The UNCERTAIN result type is specifically designed to escalate ambiguous findings to a human reviewer rather than rendering a definitive pass or fail: when extracted information is present but below the confidence threshold, the system flags the finding with its raw evidence and source page, leaving the determination to the permit officer. The INFO_NOT_AVAILABLE result similarly signals that a human must request additional documentation — the system does not attempt a determination where evidence is absent.

Every compliance finding provides a complete, traceable record for human review: the `nbcReference` field identifies the exact NBC 2020 clause being checked; `sourcePageNumber` pinpoints the location in the submitted document; `rawEvidence` shows the precise text that was extracted; and `confidence` communicates the system's certainty. Permit officers can read this evidence directly and independently verify any finding — the system is designed as a tool that informs human judgment, not one that replaces it.

Phase 2 will add a dedicated web UI for AHJ (Authority Having Jurisdiction) reviewers, providing an explicit workflow for accepting, overriding, or escalating system findings. UNCERTAIN and INFO_NOT_AVAILABLE results will be surfaced in a review queue; officer decisions will be logged against the finding record for auditability. This human-in-the-loop design ensures that final compliance determinations remain the responsibility of the qualified permit officer, with the system serving as a consistent, documentable first-pass analysis tool.

### EO-5: Compatibility with Digitalized Code Formats

The current prototype already uses JSON as its primary data interchange format. Rule metadata — including NBC clause references, bilingual rule titles, and rule identifiers — is stored in `rules-metadata.json`, a structured JSON file that can serve as the basis for JSON-LD semantic enrichment. All API responses are JSON-formatted, following the OpenAPI 3.0 specification published at `/v3/api-docs`. The compliance result schema is machine-readable and includes explicit NBC references, result types, and evidence fields that can be mapped to standard code ontology terms.

Phase 2 will advance digitalized code compatibility in two stages:

- **Month 3–9:** Extend the rule metadata schema to JSON-LD, enabling semantic interoperability with standards-compliant code databases. This will allow the rule engine to consume NBC rules from external JSON-LD or ontology sources in addition to its current internal rule implementations.
- **Month 9–15:** Evaluate alignment with OWL/RDF-based building code ontologies (such as those developed by the W3C Linked Building Data community) and with DITA-based digitalized code formats where NRC publishes NBC content in such formats.

This roadmap positions the system to become a standards-aligned consumer of NRC's digitalized NBC content as that content becomes available, without requiring a wholesale rewrite of the current working rule engine.

### EO-6: Itemized Compliance Verification Results with Four Categories

The system classifies every rule evaluation into one of four result categories, all of which are fully implemented in the current prototype and accessible via the live API:

- **Meets (PASS):** The submitted document contains information that satisfies the NBC requirement. The finding includes the extracted value and the required threshold so the reviewer can confirm the conclusion directly.
- **Does Not Meet (FAIL):** The submitted document contains information that does not satisfy the NBC requirement. The finding includes the actual value found versus the required value, giving the applicant a precise corrective target.
- **Information Not Available (INFO_NOT_AVAILABLE):** The information required to evaluate the rule is not present in the submitted document. The system makes no determination and flags the gap so the permit officer knows additional documentation is needed.
- **Uncertain (UNCERTAIN):** Relevant information is present but the system's confidence falls below the acceptance threshold — for example, where text is ambiguous or only partially matches the expected pattern. The finding is escalated for human review.

Each result includes a confidence score (0.0–1.0), the NBC clause reference (`nbcReference`), the source page number (`sourcePageNumber`), and the raw evidence text (`rawEvidence`). The four-category classification is fully implemented and verifiable via the live benchmark endpoint.

### EO-7: Intuitive User Interface and Open APIs

The current prototype exposes an open REST API documented via an OpenAPI 3.0 specification, with an interactive Swagger UI accessible at `https://isc-api-kl5gtcpsmq-nn.a.run.app/swagger-ui.html`. Any AEC practitioner or building official with a web browser can navigate the Swagger UI to inspect available endpoints, review input/output schemas, and execute live compliance checks directly — no coding required. The API itself is publicly accessible and requires no authentication, making it straightforward for municipalities to integrate with existing permit management systems.

Two endpoints are currently available:
- `POST /api/v1/compliance/check` — submits a PDF building plan and returns a full compliance report (JSON or PDF, via `Accept` header)
- `GET /api/v1/compliance/benchmark` — returns current accuracy metrics across 46 labeled test cases

Phase 2 will deliver a dedicated web UI purpose-built for AHJ permit reviewers: a React application with a WCAG 2.1 Level AA accessible interface, a structured review queue for UNCERTAIN and INFO_NOT_AVAILABLE findings, and a workflow for permit officers to accept, override, or request additional documentation on each finding. The existing REST API will remain open and publicly documented, supporting integration with municipal software systems.

### EO-8: Canadian Data Residency

The prototype is currently deployed on Google Cloud Platform Cloud Run in region `northamerica-northeast1` (Montréal, Canada). All compute, temporary storage, and API traffic remain within this region. All data processing occurs within Canadian borders. No permit document data crosses international boundaries.

Submitted PDF documents are processed entirely in-memory — no permit document is written to persistent storage in the current prototype. The CI/CD pipeline uses GitHub Actions with Workload Identity Federation, eliminating stored service-account credentials; deployments trigger automatically on push to the main branch.

Phase 2 will add formal data governance features required for municipal production deployments:

- **Explicit data retention policy:** processed documents auto-deleted after 30 days if optional caching is enabled
- **Audit logging:** all API calls (submission ID, timestamp, user identifier, result summary) logged to a Canadian-resident logging service
- **PIPEDA compliance documentation:** privacy impact assessment and data handling procedures documented for municipal procurement processes
- **On-premise deployment option:** the Spring Boot fat-jar deployment model can run on-premise within a municipality's own infrastructure if local policy prohibits cloud hosting — no code changes required

These additions will be documented and validated with at least one pilot municipality during Phase 2.

---

## 2b. Additional Outcomes (Non-Mandatory)

### Accuracy Benchmarking (≥90% Simple, ≥80% Complex)

Accuracy is measured and publicly verifiable through a live benchmark endpoint: `GET /api/v1/compliance/benchmark`. Any evaluator can invoke this endpoint at any time to confirm current performance.

The benchmark dataset comprises 46 labeled synthetic test cases covering all six rule packages, with two scenarios per rule — one compliant and one non-compliant. Rules are classified into two tiers: 10 "simple" rules that operate on keyword detection, and 13 "complex" rules that extract numeric values and compare against NBC thresholds. Verified results as of 2026-07-22: `simpleRuleAccuracy = 1.000` (100%), `complexRuleAccuracy = 1.000` (100%). Both figures exceed the benchmark targets.

In Phase 2, the test dataset will grow to 200+ cases using real (anonymized) permit application PDFs sourced through municipal pilot partnerships.

### Compliance Verification Against French and English Building Codes

This prototype already delivers fully bilingual output. English and French language support is implemented and verifiable via the live demo endpoint — it is not a planned feature.

All 23 compliance rules carry both a `messageEn` (English) and a `messageFr` (French) field. The response language is controlled by the `?language=EN` (default) or `?language=FR` query parameter. PDF compliance reports are generated bilingually using iText 7.2.5, following Canadian government report conventions. French-locale numeric formatting is implemented throughout (e.g., `1,5 m` not `1.5 m`). Bilingual NBC rule titles are loaded from `rules-metadata.json`, sourced directly from the NBC 2020 bilingual edition.

### Export in Multiple Formats

Compliance results can currently be exported as:
- **JSON** — machine-readable structured response via REST API
- **PDF** — bilingual, government-style compliance report (iText 7.2.5)

Phase 2 will add Excel (XLSX) export for permit administrators who manage results in spreadsheet workflows, and evaluate BIM Collaboration Format (BCF) export for IFC-based review pipelines once IFC ingestion is operational.

---

## 3. Technical Architecture

*See the attached architecture diagram for a visual overview of the system components and data flow described in this section.*

The Phase 1 prototype is a Spring Boot 3.3.0 / Java 21 microservice composed of seven integrated components. Each component has a clearly defined responsibility and a clean interface to the next, enabling Phase 2 to extend individual layers without disrupting the rest of the pipeline.

**PDF Ingestion Layer.** Apache PDFBox 3.x accepts multipart PDF uploads (maximum 50 MB) via `POST /api/v1/pdf/extract`; `PdfExtractionService` extracts per-page text and returns a `PdfExtractionResult` containing the full text of each page alongside page-count metadata.

**Attribute Extraction.** `BuildingAttributeExtractor` applies 19 regex patterns to the raw extracted text, mapping matched strings to a typed `BuildingAttributes` object whose fields cover all attributes checked by the rule engine (for example, `exitWidthM`, `roofSlopeDeg`, `smokeDetector`); each attribute carries the source page number so findings can be traced back to the original document.

**Rule Engine.** `RuleEngine` orchestrates 23 `ComplianceRule` implementations, dispatching each rule evaluation as a `CompletableFuture` for parallel execution; a `safeCheck` wrapper isolates rule failures so that a bug or missing attribute in one rule cannot cascade into other rules or abort the overall check.

**Report Generator.** `ComplianceReportGenerator` uses iText 7.2.5 to produce a bilingual Letter-size PDF containing a colour-coded verdict banner, a 23-row summary table with rule titles in both English and French, and a detailed findings section listing all FAIL and UNCERTAIN results with remediation guidance.

**API Layer.** Two OpenAPI 3.0 endpoints are exposed: `POST /api/v1/pdf/extract` for raw text extraction and `POST /api/v1/compliance/check` for a full compliance assessment; the second endpoint returns either a JSON response or a PDF report depending on the `Accept` header supplied by the caller, with no change to the underlying logic.

**Accuracy Benchmark.** `GET /api/v1/compliance/benchmark` loads 46 labeled synthetic test cases, runs the full rule engine against each, and returns a JSON report containing `simpleRuleAccuracy`, `complexRuleAccuracy`, and the boolean `eo5Compliant` flag — providing a live, publicly accessible performance baseline.

**Deployment.** The service runs on GCP Cloud Run in `northamerica-northeast1` (Montréal); a Docker multi-stage build (Maven builder image followed by a JRE Alpine runner) produces an approximately 200 MB container image; GitHub Actions CI/CD with Workload Identity Federation triggers an automatic deploy on every push to the main branch, eliminating stored service-account credentials.

**Phase 2 additions** will extend the ingestion layer with IFC/BIM parsing (Apache Tika for metadata, IfcOpenShell via JNI for geometry) and DWG/DXF parsing (LibreDWG); add NBC Part 3 rule packages as additional `ComplianceRule` implementations within the existing rule engine; deliver a WCAG 2.1 Level AA React web UI for municipal reviewers; and introduce structured audit logging and data retention controls required for production municipal deployments.

---

## 4. Competitive Positioning

The Canadian building permit compliance market is currently served by a combination of general-purpose platforms, US/Australian-market tools, and manual review processes — none of which fully address the bilingual, NBC-specific, and Canadian data residency requirements.

| Competitor | Key Limitation | Tech-Tao Differentiator |
|---|---|---|
| Archistar AI PreCheck (Australia) | Australian/US codes only; no French language support; neural network — non-auditable decisions | NBC-specific rule library; native EN/FR bilingual output; deterministic and auditable per decision |
| KOVA (USA) | Closed rule library; no IFC/BIM support; no Canadian data residency | Open API; IFC integration (Phase 2); GCP northamerica-northeast1 |
| Autodesk Construction Cloud | Generic construction platform; no NBC rule library; enterprise pricing ($50k+/year) | Lightweight, NBC-specific; integrates with existing ACC workflows via REST API |
| Manual AHJ Review | 4–8 week review cycle; consistency depends on individual reviewer; French-speaking municipalities require dedicated bilingual staff | Automated pre-check in <60 seconds; consistent rule application; bilingual by design |

Tech-Tao's key defensible advantages are: (1) the only solution purpose-built for NBC bilingual compliance checking, (2) deterministic auditability required for regulatory acceptance, and (3) Canadian data residency by design.

These advantages compound. Archistar and KOVA can theoretically be extended to support Canadian codes, but doing so would require rebuilding their rule libraries from scratch — an effort that does not benefit from their existing investment in Australian or US regulations. Deterministic auditability is an architectural choice: a neural-network platform cannot be made auditable by adding a layer on top; it requires replacing the inference engine. Canadian data residency is a deployment constraint that international SaaS vendors face additional regulatory and commercial friction in meeting. Each of Tech-Tao's differentiators is therefore durable, not easily replicated by a well-funded competitor. The current prototype provides concrete evidence that the architecture works: 100% benchmark accuracy on 46 labeled test cases, bilingual output already implemented, and deployment already running in Canada.

---

## 5. Team and Recruitment Plan

**Ran Tao — Founder and Lead Developer.** Based in Gatineau, Quebec, Ran Tao brings more than 10 years of software engineering experience with a specialism in Java and Spring Boot systems. He designed and built the entire Phase 1 prototype: the compliance rule engine, the bilingual PDF report generator, the attribute extraction pipeline, the benchmark endpoint, and the GCP Cloud Run deployment with automated CI/CD. He will lead all Phase 2 technical development and municipal engagement.

**Phase 2 recruitment plan:**

- **Month 2 — Bilingual QA/Test Engineer (EN/FR).** This hire will own the benchmark test suite, expanding it from 46 synthetic cases to 200+ real-permit test cases sourced through municipal pilot partners. The bilingual requirement (working proficiency in both English and French) ensures quality of French-language compliance messages and report content, which is a core product differentiator.

- **Month 3 — Co-op Student (DEI commitment).** A junior developer or QA student recruited through the University of Ottawa or Université Laval co-op programs, with stated preference for candidates from underrepresented groups (women in engineering, newcomers to Canada, Indigenous students). The co-op position is budgeted at $8,000 for a four-month term and is fully funded within Phase 2 line items.

- **Month 4 — Building Code Subject Matter Expert (NBC Part 3 specialist).** An independent consulting engagement with a certified building official or licensed engineer with NBC Part 3 expertise. This person will validate every Part 3 rule implementation against the NBC 2020 text before it enters the benchmark test suite, ensuring correctness of the expanded rule library.

The founder's direct experience as an immigrant working in a bilingual Canadian environment informs the product's emphasis on accessibility and language equity.

---

## 6. Budget — $320,000 CAD / 18 Months

All labour rates are all-inclusive (base salary + statutory benefits + overhead).

| Category | Amount (CAD) | % | Notes |
|---|---|---|---|
| Internal R&D Labour | $195,000 | 61% | Ran Tao: $85/h all-inclusive × 1,500h; QA/Test Engineer: $65/h × 500h; NBC SME: $90/h × 200h; Co-op student: $8,000 (1 term); Overhead/benefits allocation: $9,000 |
| Subcontracting | $55,000 | 17% | French professional translation; IFC/BIM specialist consultant; legal/compliance review. Note: subcontracting ≤ 1/3 of total R&D budget as required. |
| GCP Canada Infrastructure | $28,000 | 9% | Cloud Run, Artifact Registry, Cloud Build, Cloud Storage (18 months) |
| Software Licences & Tools | $18,000 | 6% | iText commercial licence (production use); BIM parsing libraries; test tooling |
| Training & Professional Development | $12,000 | 4% | NBC Part 3 training; WCAG 2.1 accessibility certification |
| Equipment | $12,000 | 4% | Development workstations; CAD format testing hardware |
| **Total** | **$320,000** | **100%** | |

**Payment milestones:**

- **Milestone 1 (Month 6)** — IFC parser operational + NBC Part 3 rule framework (first 10 rules) → $110,000
- **Milestone 2 (Month 12)** — DWG/RVT support + expanded benchmark (200+ test cases) + bilingual web UI prototype → $130,000
- **Milestone 3 (Month 18)** — Full prototype + municipal pilot demonstration (minimum 1 municipality) + final accuracy report → $80,000

The milestone payment schedule aligns cash receipts with the project's major technical deliverables and municipal engagement activities. The largest payment (Milestone 2, $130,000) reflects the period of highest parallel activity: IFC/DWG integration, rule engine expansion, web UI development, and pilot relationship building occurring simultaneously in months 7–12. The final milestone ($80,000) covers pilot execution, final accuracy validation, and documentation — activities that require completed technical components from Milestones 1 and 2.

The subcontracting budget ($55,000, 17% of total) is below the ISC maximum of one-third of the R&D budget, as required. All subcontracted activities supplement the core development work but do not constitute the primary technical innovation, which is performed by internal labour.

---

## 7. Inclusivity Statement

Tech-Tao Solutions is committed to building an inclusive product and an inclusive team. The following measures are specific commitments, not aspirations:

1. **DEI Co-op Recruitment.** Partner with the University of Ottawa and Université Laval co-op programs to recruit at least one co-op student per year from an underrepresented group (women in engineering, newcomers to Canada, Indigenous students). This commitment is built into the Phase 2 budget (Month 3, $8,000 co-op term budget).

2. **Accessibility by Design.** The Phase 2 web UI for municipal reviewers will be built to WCAG 2.1 Level AA from the start — screen reader compatibility, sufficient colour contrast (4.5:1 minimum), keyboard-navigable interface. Accessibility will be verified by an external auditor before Milestone 3.

3. **Bilingual Inclusion.** Native French support is not an afterthought — it is already fully implemented in the current prototype (bilingual PDF reports, French-locale number formatting, bilingual NBC rule references). This directly reduces barriers for French-speaking municipal staff in Quebec and across Canada's francophone communities.

4. **Location and Founder Background.** Tech-Tao Solutions is headquartered in Gatineau, Quebec — a bilingual community at the heart of Canada's public sector. The founder is an immigrant with firsthand experience of language and cultural barriers in Canadian professional settings, which motivates the product's emphasis on language equity.

---

## 8. Conclusion

Tech-Tao Solutions has built a working, bilingual, deterministic building permit compliance system, deployed on Canadian infrastructure, and publicly accessible today at `https://isc-api-kl5gtcpsmq-nn.a.run.app`. The prototype operates at TRL 7 for PDF-based permit documents, encodes 23 NBC Part 9 compliance rules, and achieves 100% accuracy across 46 labeled benchmark test cases — all verifiable by any evaluator in real time. It is already bilingual, already deployed in Canada, and already producing auditable compliance findings that meet the standard required for regulatory use.

Phase 2 funding of $320,000 over 18 months will extend this foundation to IFC and DWG document formats, expand rule coverage to NBC Part 3 commercial buildings, deliver a WCAG 2.1 Level AA web interface for municipal reviewers, and complete a municipal pilot with at least one Canadian municipality.

Tech-Tao Solutions is asking for the opportunity to complete what it has already started — turning a working, bilingual, deterministic building permit compliance prototype into a production-ready tool that Canadian municipalities can use today.
