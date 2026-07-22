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
