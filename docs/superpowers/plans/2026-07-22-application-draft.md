# ISC Phase 2 Application Draft Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Produce `documents/application-draft-EN.md` — a complete, submission-ready English draft of the ISC Phase 2 grant application that explicitly addresses all 8 Essential Outcomes (EOs), within 3,000–4,500 words.

**Architecture:** Single Markdown file built in 3 tasks: (1) skeleton + Executive Summary, (2) all 8 EO sections, (3) remaining sections (Technical Architecture, Competitive Positioning, Team, Budget, Inclusivity, Conclusion) and final EO checklist verification. Each task appends to the same file; Task 3 does a final pass to verify the EO coverage checklist.

**Tech Stack:** Markdown, git. No code. The "test" for each task is verifying that required facts, numbers, and phrases appear in the drafted text.

## Global Constraints

- Output file: `documents/application-draft-EN.md` (single file, English only)
- Total word count: 3,000–4,500 words
- All 8 EOs must appear as explicit `## EO-N:` section headers — evaluator will check each one; missing EO = auto-reject
- Live demo URL to cite: `https://isc-api-kl5gtcpsmq-nn.a.run.app`
- Benchmark endpoint: `GET https://isc-api-kl5gtcpsmq-nn.a.run.app/api/v1/compliance/benchmark`
- Benchmark results (live, verified): `simpleRuleAccuracy = 1.000`, `complexRuleAccuracy = 1.000`, `eo5Compliant = true`, `totalTestCases = 46`
- Applicant: Tech-Tao Solutions Inc., Gatineau, Quebec, Canada
- Founder: Ran Tao
- Requested funding: $320,000 CAD over 18 months
- Reference live demo URL as TRL evidence but ensure all written content is self-contained (do not rely on evaluators clicking links for understanding)
- Do NOT use neural network / LLM language for EO-3 — must emphasise "deterministic", "auditable", "rule-based"
- EO-1/EO-6/EO-2 partial: describe PDF as already implemented (TRL 7); IFC/DWG/Part 3 as Phase 2 deliverables with specific month timelines
- Budget labour rates must be described as "all-inclusive" (salary + statutory benefits + overhead)
- Inclusivity section must list specific concrete actions — generic DEI language scores poorly

---

### Task 1: Document Skeleton + Executive Summary

**Files:**
- Create: `documents/application-draft-EN.md`

**Interfaces:**
- Produces: file with all section headers in place + Executive Summary complete; Tasks 2 and 3 append to this file

- [ ] **Step 1: Create `documents/application-draft-EN.md` with full skeleton**

Create `/Users/rantao/workspace/isc/documents/application-draft-EN.md` with the following content exactly (section headers only, body sections left blank for next tasks):

```markdown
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

[TO BE FILLED IN STEP 2]

---

## 2. Essential Outcomes

### EO-1: Processing of 2D Drawings and BIM/IFC Models

[TO BE FILLED]

### EO-2: Coverage of NBC Part 3 and Part 9 Building Types

[TO BE FILLED]

### EO-3: Deterministic Components

[TO BE FILLED]

### EO-4: Four Compliance Result Types

[TO BE FILLED]

### EO-5: Accuracy Benchmarking

[TO BE FILLED]

### EO-6: Support for Typical Canadian Building Permit Document Formats

[TO BE FILLED]

### EO-7: Canadian Data Residency

[TO BE FILLED]

### EO-8: English/French Bilingual Support

[TO BE FILLED]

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
```

- [ ] **Step 2: Write the Executive Summary (~300 words) replacing `[TO BE FILLED IN STEP 2]`**

The Executive Summary must contain:
- Opening: position the project as a deterministic, auditable AI-assisted building permit compliance checking system for Canadian municipalities
- TRL statement: PDF-based prototype at TRL 7, live and publicly accessible at `https://isc-api-kl5gtcpsmq-nn.a.run.app`; IFC/DWG components at TRL 4, targeted for Phase 2 delivery
- Key numbers: 23 NBC Part 9 compliance rules, 4 result types (PASS/FAIL/INFO_NOT_AVAILABLE/UNCERTAIN), accuracy benchmark 100% on both simple and complex rules (46 labeled test cases)
- Differentiators: (1) deterministic rule engine — every decision is auditable and traceable to a specific NBC clause; (2) native English/French bilingual output including bilingual PDF compliance reports; (3) deployed on GCP `northamerica-northeast1` (Canadian data residency)
- Ask: $320,000 CAD over 18 months to deliver full IFC/DWG format support, NBC Part 3 coverage, and a municipal pilot

Example opening sentences (adapt, do not copy verbatim):
> "Tech-Tao Solutions Inc. has built a working prototype of a deterministic, bilingual building permit compliance checking system targeting the National Building Code of Canada (NBC). Unlike machine-learning black boxes, our rule engine provides a fully auditable decision trail — every compliance finding is linked to the specific NBC clause and page reference in the submitted document."

- [ ] **Step 3: Verify Executive Summary quality**

Count words in the Executive Summary section. Must be 250–350 words.
Check: does it mention all of the following?
- "deterministic" ✓
- "bilingual" or "English/French" ✓
- "northamerica-northeast1" or "Canadian data residency" ✓  
- "TRL" ✓
- "$320,000" ✓
- At least one specific number (23 rules, 46 test cases, or 100% accuracy) ✓

- [ ] **Step 4: Commit**

```bash
git add documents/application-draft-EN.md
git commit -m "docs: create application draft skeleton with Executive Summary"
```

---

### Task 2: All 8 EO Sections

**Files:**
- Modify: `documents/application-draft-EN.md` (replace all `[TO BE FILLED]` placeholders in Section 2)

**Interfaces:**
- Consumes: skeleton from Task 1
- Produces: all 8 EO sections complete; Task 3 adds remaining sections

- [ ] **Step 1: Write EO-1 (2D Drawings and BIM/IFC Models)**

Replace `[TO BE FILLED]` under `### EO-1` with (~200 words):

Must include:
- What is already implemented: Apache PDFBox 3.x extracts text from PDF building plans; `POST /api/v1/pdf/extract` endpoint accepts PDF, returns per-page text; this pipeline is at TRL 7 and publicly accessible
- Phase 2 delivery timeline:
  - Month 1–6: Integrate Apache Tika + IfcOpenShell (via JNI wrapper) to parse IFC 2x3 and IFC4 files, extract spatial and attribute data
  - Month 7–12: Integrate LibreDWG (open-source) for DWG parsing; evaluate Open Design Alliance SDK for RVT format
- Why PDF-first is appropriate: PDF is the primary format for current Canadian municipal permit submissions; IFC/BIM adoption is growing but not yet universal
- Sentence explicitly stating: "This prototype demonstrates TRL 7 capability for PDF-based processing. IFC and DWG support will be delivered in Phase 2 as described above."

- [ ] **Step 2: Write EO-2 (NBC Coverage)**

Replace `[TO BE FILLED]` under `### EO-2` with (~200 words):

Must include:
- What is already implemented: 23 NBC Part 9 rules across 6 rule packages — structural (live load, snow load), foundation (depth), roofing (slope, overhang, drainage), fire safety (resistance, separation, smoke/CO detection, egress windows), exits (corridor height, exit count/width, guard height, handrail, stair dimensions), HVAC (ventilation, heating temperature, bathroom ventilation)
- Building type coverage: Part 9 covers houses and small buildings (up to 3 storeys, 600 m² floor area) — the most common residential permit type
- Phase 2 delivery: Month 6–12 extend rule coverage to NBC Part 3 (large buildings, occupancy classifications, structural/fire requirements for commercial and institutional buildings); implement NBC 3.2.2 occupancy classification logic
- Sentence: "Each rule is mapped to its specific NBC 2020 clause, with references included in every compliance finding."

- [ ] **Step 3: Write EO-3 (Deterministic Components)**

Replace `[TO BE FILLED]` under `### EO-3` with (~200 words):

Must include the word "deterministic" at least twice and "auditable" at least once.

Must include:
- Architecture: pure Java rule engine — each `ComplianceRule` is an explicit if/then evaluation against extracted building attributes; no neural network, no probabilistic model in the decision path
- Evidence trail: every `RuleCheckResult` includes `rawEvidence` (the exact text matched), `sourcePageNumber` (the page in the submitted PDF), `nbcReference` (the NBC clause), and `confidence` score
- Reproducibility: given the same PDF input, the system always produces the same output; results can be independently verified by any reviewer
- Parallel execution: rules run concurrently via `CompletableFuture` for performance, but each rule evaluation is independent and deterministic
- Contrast with ML: "Unlike machine-learning approaches that cannot explain individual decisions, our deterministic rule engine provides a complete audit trail for every compliance finding — a requirement for regulatory use where decisions must be defensible."

- [ ] **Step 4: Write EO-4 (Four Compliance Result Types)**

Replace `[TO BE FILLED]` under `### EO-4` with (~150 words):

Must list all four result types by exact name and explain each:
- **PASS**: the submitted document contains information meeting the NBC requirement (with extracted value and required threshold)
- **FAIL**: the submitted document contains information that does not meet the NBC requirement (with actual vs. required value)
- **INFO_NOT_AVAILABLE (INA)**: the relevant information is not present in the submitted document; the system cannot make a determination
- **UNCERTAIN**: information is present but the system's confidence is below threshold (e.g., ambiguous text, partial match)

Must also state: "Each result includes a confidence score (0.0–1.0), the NBC clause reference, the source page number, and the raw evidence text. The four-type classification is fully implemented and verifiable via the live benchmark endpoint."

- [ ] **Step 5: Write EO-5 (Accuracy Benchmarking)**

Replace `[TO BE FILLED]` under `### EO-5` with (~200 words):

Must include:
- Live benchmark endpoint: `GET /api/v1/compliance/benchmark` (accessible publicly)
- Test dataset: 46 labeled synthetic test cases across all 6 rule packages, 2 scenarios per rule (compliant and non-compliant)
- Current results (live, verified 2026-07-22): `simpleRuleAccuracy = 1.000` (100%), `complexRuleAccuracy = 1.000` (100%), `eo5Compliant = true`
- Rule classification: 10 "simple" rules (keyword detection → PASS or INFO_NOT_AVAILABLE), 13 "complex" rules (numeric value extraction + threshold comparison → can FAIL)
- Phase 2 expansion: grow test dataset to 200+ cases using real (anonymized) permit application PDFs sourced through municipal pilot partnerships; maintain live benchmark endpoint as continuous accuracy monitor

- [ ] **Step 6: Write EO-6 (Document Formats)**

Replace `[TO BE FILLED]` under `### EO-6` with (~150 words):

Must include:
- Already supported: PDF (most common format in Canadian municipal building permit submissions — estimated 85%+ of submissions are PDF)
- Phase 2 roadmap (same as EO-1 timeline): IFC (Month 6), DWG (Month 9), RVT/Revit (Month 12)
- Rationale: "PDF support addresses the immediate majority of Canadian permit submissions. CAD/BIM format support will be added in Phase 2 as municipal adoption of digital workflows grows, aligning with NRC's Building Smart Canada initiative."

- [ ] **Step 7: Write EO-7 (Canadian Data Residency)**

Replace `[TO BE FILLED]` under `### EO-7` with (~150 words):

Must include:
- Current deployment: GCP Cloud Run, region `northamerica-northeast1` (Montréal, Canada)
- CI/CD: GitHub Actions with Workload Identity Federation (no stored credentials), auto-deploy on push to main
- Data handling: submitted PDF documents are processed in-memory only — no persistent storage of permit documents in the current prototype
- Phase 2 additions: explicit data retention policy (30-day auto-deletion for processed documents), audit logging for all API calls, PIPEDA compliance documentation
- Option for on-premise: the Spring Boot fat-jar deployment model can also run on-premise within a municipality's own infrastructure if required by local policy
- Statement: "All data processing occurs within Canadian borders. No permit document data crosses international boundaries."

- [ ] **Step 8: Write EO-8 (Bilingual Support)**

Replace `[TO BE FILLED]` under `### EO-8` with (~200 words):

Must include the fact that bilingual support is already fully implemented:
- Rule messages: all 23 rules have `messageEn` (English) and `messageFr` (French) fields — rule findings are returned in the requested language
- API: `?language=EN` (default) or `?language=FR` query parameter controls response language
- PDF reports: iText 7 generates bilingual compliance reports in government style — Header, Verdict Banner, Summary Table (23 rows with bilingual NBC titles), Findings Section (FAIL + UNCERTAIN only), Footer
- French locale compliance: numeric values use French decimal separator (comma) in French-language output — e.g., `1,5 m` not `1.5 m`
- NBC rule titles: bilingual titles loaded from `rules-metadata.json`, sourced from the NBC 2020 bilingual edition
- Statement: "This prototype already delivers fully bilingual output as required. English and French language support is not a planned feature — it is implemented and verifiable via the live demo endpoint."

- [ ] **Step 9: Verify all 8 EO sections are complete**

Check that `documents/application-draft-EN.md` contains exactly these 8 section headers (no `[TO BE FILLED]` placeholders remaining in Section 2):
```
### EO-1:
### EO-2:
### EO-3:
### EO-4:
### EO-5:
### EO-6:
### EO-7:
### EO-8:
```

Run:
```bash
grep -c "\[TO BE FILLED\]" /Users/rantao/workspace/isc/documents/application-draft-EN.md
```
Expected output: `6` (the 6 remaining placeholders in Sections 3–8, which will be filled in Task 3). If output is higher, some EO sections are still missing content — fix before committing.

- [ ] **Step 10: Commit**

```bash
git add documents/application-draft-EN.md
git commit -m "docs: write all 8 EO responses in application draft"
```

---

### Task 3: Technical Architecture, Competitive Positioning, Team, Budget, Inclusivity, Conclusion + Final Verification

**Files:**
- Modify: `documents/application-draft-EN.md` (fill remaining 6 `[TO BE FILLED]` placeholders)

**Interfaces:**
- Consumes: file with all 8 EO sections complete from Task 2

- [ ] **Step 1: Write Technical Architecture (~350 words)**

Replace `[TO BE FILLED]` under `## 3. Technical Architecture`:

Must cover these components with one sentence each explaining responsibility:
- **PDF Ingestion Layer** — Apache PDFBox 3.x; accepts multipart PDF upload (max 50MB); extracts per-page text via `PdfExtractionService`; returns `PdfExtractionResult` with page-by-page text
- **Attribute Extraction** — `BuildingAttributeExtractor`; 19 regex patterns map raw text to typed `BuildingAttributes` (e.g., `exitWidthM`, `roofSlopeDeg`, `smokeDetector`); unit-per-attribute extraction with page tracking
- **Rule Engine** — `RuleEngine`; 23 `ComplianceRule` implementations run in parallel via `CompletableFuture`; `safeCheck` isolation prevents one rule failure from affecting others
- **Report Generator** — `ComplianceReportGenerator` (iText 7.2.5); produces bilingual Letter-size PDF with verdict banner, summary table, and detailed findings
- **API Layer** — Spring Boot 3.3.0, Java 21; OpenAPI 3.0 spec-first design; two endpoints: `POST /api/v1/pdf/extract` and `POST /api/v1/compliance/check` (JSON or PDF response via `Accept` header)
- **Accuracy Benchmark** — `GET /api/v1/compliance/benchmark`; loads 46 labeled test cases, evaluates all rules per-page, returns `simpleRuleAccuracy`, `complexRuleAccuracy`, `eo5Compliant`
- **Deployment** — GCP Cloud Run, `northamerica-northeast1`; Docker multi-stage build (Maven builder + JRE Alpine runner, ~200MB image); GitHub Actions CI/CD with Workload Identity Federation; auto-deploy on `git push`

Phase 2 additions (brief):
- IFC/DWG parsing modules (Apache Tika, IfcOpenShell JNI, LibreDWG)
- NBC Part 3 rule packages (additional `ComplianceRule` implementations)
- WCAG 2.1 AA React web UI for municipal reviewers
- Data retention and audit logging

- [ ] **Step 2: Write Competitive Positioning (~250 words)**

Replace `[TO BE FILLED]` under `## 4. Competitive Positioning`:

Must include a named competitor table and at least 3 quantified or specific differentiators:

Opening sentence: "The Canadian building permit compliance market is currently served by a combination of general-purpose platforms, US/Australian-market tools, and manual review processes — none of which fully address the bilingual, NBC-specific, and Canadian data residency requirements."

Table format:
```
| Competitor | Key Limitation | Tech-Tao Differentiator |
|---|---|---|
| Archistar AI PreCheck (Australia) | Australian/US codes only; no French language support; neural network — non-auditable decisions | NBC-specific rule library; native EN/FR bilingual output; deterministic and auditable per decision |
| KOVA (USA) | Closed rule library; no IFC/BIM support; no Canadian data residency | Open API; IFC integration (Phase 2); GCP northamerica-northeast1 |
| Autodesk Construction Cloud | Generic construction platform; no NBC rule library; enterprise pricing ($50k+/year) | Lightweight, NBC-specific; integrates with existing ACC workflows via REST API |
| Manual AHJ Review | 4–8 week review cycle; consistency depends on individual reviewer; French-speaking municipalities require dedicated bilingual staff | Automated pre-check in <60 seconds; consistent rule application; bilingual by design |
```

Closing: "Tech-Tao's key defensible advantages are: (1) the only solution purpose-built for NBC bilingual compliance checking, (2) deterministic auditability required for regulatory acceptance, and (3) Canadian data residency by design."

- [ ] **Step 3: Write Team and Recruitment Plan (~200 words)**

Replace `[TO BE FILLED]` under `## 5. Team and Recruitment Plan`:

Must include:
- **Ran Tao — Founder & Lead Developer**: based in Gatineau, Quebec; 10+ years software engineering experience; Java/Spring Boot specialist; delivered the current TRL 7 prototype including the compliance rule engine, bilingual PDF report generator, and GCP Cloud Run deployment
- **Phase 2 Recruitment plan** (3 hires):
  - Month 2: Bilingual QA/Test Engineer (EN/FR) — responsible for expanding the benchmark test suite to 200+ real-permit test cases and maintaining French-language quality
  - Month 4: Building Code Subject Matter Expert (NBC Part 3 specialist) — consulting role; responsible for validating Part 3 rule implementations against NBC 2020
  - Month 3: Co-op Student (DEI commitment) — junior developer or QA role, recruited through uOttawa or Université Laval co-op programs with preference for underrepresented groups (women in engineering, newcomers to Canada, Indigenous students)
- "The founder's direct experience as an immigrant working in a bilingual Canadian environment informs the product's emphasis on accessibility and language equity."

- [ ] **Step 4: Write Budget Section (~200 words)**

Replace `[TO BE FILLED]` under `## 6. Budget`:

Must include the table and milestone schedule:

```markdown
All labour rates are all-inclusive (base salary + statutory benefits + overhead).

| Category | Amount (CAD) | % | Notes |
|---|---|---|---|
| Internal R&D Labour | $195,000 | 61% | Ran Tao: $85/h × 1,500h; QA engineer: $65/h × 500h; NBC SME: $90/h × 200h |
| Subcontracting | $55,000 | 17% | French professional translation; IFC/BIM specialist consultant; legal/compliance review. Note: subcontracting ≤ 1/3 of total R&D budget as required. |
| GCP Canada Infrastructure | $28,000 | 9% | Cloud Run, Artifact Registry, Cloud Build, Cloud Storage (18 months) |
| Software Licences & Tools | $18,000 | 6% | iText commercial licence (production use); BIM parsing libraries; test tooling |
| Training & Professional Development | $12,000 | 4% | NBC Part 3 training; WCAG 2.1 accessibility certification |
| Equipment | $12,000 | 4% | Development workstations; CAD format testing hardware |
| **Total** | **$320,000** | **100%** | |
```

Payment milestones:
- **Milestone 1 (Month 6)** — IFC parser operational + NBC Part 3 rule framework (first 10 rules) → $110,000
- **Milestone 2 (Month 12)** — DWG/RVT support + expanded benchmark (200+ test cases) + bilingual web UI prototype → $130,000
- **Milestone 3 (Month 18)** — Full prototype + municipal pilot demonstration (minimum 1 municipality) + final accuracy report → $80,000

- [ ] **Step 5: Write Inclusivity Statement (~200 words)**

Replace `[TO BE FILLED]` under `## 7. Inclusivity Statement`:

Must list 4 specific, concrete actions (not generic statements). Open with:

"Tech-Tao Solutions is committed to building an inclusive product and an inclusive team. The following measures are specific commitments, not aspirations:"

Then list:

1. **DEI Co-op Recruitment**: Partner with the University of Ottawa and Université Laval co-op programs to recruit at least one co-op student per year from an underrepresented group (women in engineering, newcomers to Canada, Indigenous students). This commitment is built into the Phase 2 budget (Month 3, $8,000 co-op term budget).

2. **Accessibility by Design**: The Phase 2 web UI for municipal reviewers will be built to WCAG 2.1 Level AA from the start — screen reader compatibility, sufficient colour contrast (4.5:1 minimum), keyboard-navigable interface. Accessibility will be verified by an external auditor before Milestone 3.

3. **Bilingual Inclusion**: Native French support is not an afterthought — it is already fully implemented in the current prototype (bilingual PDF reports, French-locale number formatting, bilingual NBC rule references). This directly reduces barriers for French-speaking municipal staff in Quebec and across Canada's francophone communities.

4. **Location and Founder Background**: Tech-Tao Solutions is headquartered in Gatineau, Quebec — a bilingual community at the heart of Canada's public sector. The founder is an immigrant with firsthand experience of language and cultural barriers in Canadian professional settings, which motivates the product's emphasis on language equity.

- [ ] **Step 6: Write Conclusion (~100 words)**

Replace `[TO BE FILLED]` under `## 8. Conclusion`:

Must restate the three strongest points concisely:
- Working prototype at TRL 7, publicly accessible, with 100% accuracy benchmark
- Already bilingual and already deployed in Canada
- $320,000 requested to complete IFC/DWG support and NBC Part 3 coverage, enabling a municipal pilot

Closing sentence: "Tech-Tao Solutions is asking for the opportunity to complete what it has already started — turning a working, bilingual, deterministic building permit compliance prototype into a production-ready tool that Canadian municipalities can use today."

- [ ] **Step 7: Final EO Coverage Verification**

Run these checks and confirm all pass:

```bash
# No [TO BE FILLED] placeholders remain
grep -c "\[TO BE FILLED" /Users/rantao/workspace/isc/documents/application-draft-EN.md
```
Expected: `0`

```bash
# All 8 EO headers present
grep "### EO-" /Users/rantao/workspace/isc/documents/application-draft-EN.md
```
Expected: 8 lines, EO-1 through EO-8

```bash
# Key required words/phrases present
for phrase in "deterministic" "auditable" "northamerica-northeast1" "bilingual" "simpleRuleAccuracy" "INFO_NOT_AVAILABLE" "320,000" "WCAG"; do
  count=$(grep -ic "$phrase" /Users/rantao/workspace/isc/documents/application-draft-EN.md)
  echo "$phrase: $count occurrences"
done
```
Expected: each phrase appears at least once.

```bash
# Word count
wc -w /Users/rantao/workspace/isc/documents/application-draft-EN.md
```
Expected: 3,000–4,500 words.

If any check fails, fix the issue before committing.

- [ ] **Step 8: Commit**

```bash
git add documents/application-draft-EN.md
git commit -m "docs: complete ISC Phase 2 application draft — all 8 EOs addressed"
```
