# EO-5 Accuracy Benchmarking — Design Spec

**Date:** 2026-07-21  
**Author:** Ran Tao (Tech-Tao Solutions Inc.)  
**Status:** Approved

---

## Goal

Implement `GET /api/v1/compliance/benchmark` that measures rule engine accuracy against a synthetic labeled dataset, producing EO-5 compliance evidence (≥90% on simple rules, ≥80% on complex rules).

---

## Architecture

```
GET /api/v1/compliance/benchmark
        │
        ▼
BenchmarkController  (isc-api)
        │
        ▼
BenchmarkService  (isc-api)
    ├─ Load 6 synthetic PDFs from classpath: benchmark/pdfs/*.pdf
    ├─ For each PDF page: call PdfExtractionService (single-page context)
    ├─ Run all rules via RuleEngine.check() per page context
    ├─ Load benchmark-ground-truth.json from classpath: benchmark/
    ├─ Compare actual vs expected per test case
    └─ Return BenchmarkResult
            ├─ simpleRuleAccuracy  (target ≥ 0.90)
            ├─ complexRuleAccuracy (target ≥ 0.80)
            ├─ eo5Compliant: true/false
            ├─ packageResults (6 packages)
            └─ ruleResults (23 rules)
```

---

## Rule Classification

| Category | Count | Rules |
|----------|-------|-------|
| **Simple** (keyword detection → PASS or INFO_NOT_AVAILABLE only) | 8 | LiveLoadRule, SnowLoadRule, ExitCountRule, HandrailRule, FireResistanceRule, FireSeparationRule, VentilationRule, RoofDrainageRule |
| **Complex** (value extraction + threshold → can FAIL) | 15 | CorridorHeightRule, ExitWidthRule, GuardHeightRule, StairHeadroomRule, StairRiserRule, StairTreadRule, StairWidthRule, CoAlarmRule, EgressWindowRule, SmokeDetectorRule, FoundationDepthRule, BathVentilationRule, HeatingTempRule, RoofOverhangRule, RoofSlopeRule |

---

## Synthetic PDF Strategy

**6 PDFs, one per rule package. Each PDF has multiple pages; each page is one independent test scenario.**

Benchmark runs each rule against one page at a time (`CheckContext` built from a single `ExtractedPage`). This gives 2 test cases per rule (PASS scenario + FAIL/INA scenario) = **46 total test cases**.

### PDF Contents

**`structural-benchmark.pdf`** (2 pages, 2 rules × 2 scenarios = 4 test cases)
- Page 1: `live load: 1.9 kPa specified` + `snow load: 2.5 kPa` → LiveLoad: PASS, SnowLoad: PASS
- Page 2: `roof drainage system installed` → LiveLoad: INA, SnowLoad: INA

**`foundation-benchmark.pdf`** (2 pages, 1 rule × 2 scenarios)
- Page 1: `foundation depth: 1.350m below grade` → FoundationDepth: PASS
- Page 2: `foundation depth: 0.800m below grade` → FoundationDepth: FAIL

**`roofing-benchmark.pdf`** (6 pages, 3 rules × 2 scenarios)
- Page 1: `roof slope: 15.00 degrees` → RoofSlope: PASS
- Page 2: `roof slope: 5.00 degrees` → RoofSlope: FAIL
- Page 3: `roof overhang: 0.450m` → RoofOverhang: PASS
- Page 4: `roof overhang: 0.750m` → RoofOverhang: FAIL
- Page 5: `roof drainage system installed positive slope` → RoofDrainage: PASS
- Page 6: `roof construction flat membrane` → RoofDrainage: INA

**`fire-benchmark.pdf`** (10 pages, 5 rules × 2 scenarios)
- Page 1: `fire resistance rating 45 min assembly` → FireResistance: PASS
- Page 2: `construction type wood frame` → FireResistance: INA
- Page 3: `fire separation between units` → FireSeparation: PASS
- Page 4: `open plan floor layout` → FireSeparation: INA
- Page 5: `smoke detector installed on each floor` → SmokeDetector: PASS
- Page 6: `ventilation system installed` → SmokeDetector: FAIL (detector keyword absent with CO alarm present only)
- Page 7: `carbon monoxide alarm installed` → CoAlarm: PASS
- Page 8: `smoke detector on every level` → CoAlarm: FAIL (co alarm absent)
- Page 9: `egress window area: 0.420m²` → EgressWindow: PASS
- Page 10: `egress window area: 0.280m²` → EgressWindow: FAIL

**`exit-benchmark.pdf`** (18 pages, 9 rules × 2 scenarios)
- Page 1: `corridor height: 2.100m clear` → CorridorHeight: PASS
- Page 2: `corridor height: 1.800m clear` → CorridorHeight: FAIL
- Page 3: `two exits provided` → ExitCount: PASS
- Page 4: `single exit staircase` → ExitCount: INA
- Page 5: `exit width: 0.950m clear` → ExitWidth: PASS
- Page 6: `exit width: 0.750m clear` → ExitWidth: FAIL
- Page 7: `guard height: 1.070m` → GuardHeight: PASS
- Page 8: `guard height: 0.800m` → GuardHeight: FAIL
- Page 9: `handrail provided both sides` → Handrail: PASS
- Page 10: `staircase without handrail` → Handrail: INA
- Page 11: `stair headroom: 2.050m` → StairHeadroom: PASS
- Page 12: `stair headroom: 1.950m` → StairHeadroom: FAIL
- Page 13: `riser height: 180mm` → StairRiser: PASS
- Page 14: `riser height: 220mm` → StairRiser: FAIL
- Page 15: `tread depth: 250mm` → StairTread: PASS
- Page 16: `tread depth: 210mm` → StairTread: FAIL
- Page 17: `stair width: 0.900m` → StairWidth: PASS
- Page 18: `stair width: 0.800m` → StairWidth: FAIL

**`hvac-benchmark.pdf`** (6 pages, 3 rules × 2 scenarios)
- Page 1: `bathroom ventilation rate: 30.0 L/s` → BathVentilation: PASS
- Page 2: `bathroom ventilation rate: 20.0 L/s` → BathVentilation: FAIL
- Page 3: `heating system maintains 22.5°C indoor` → HeatingTemp: PASS
- Page 4: `heating system maintains 18.0°C indoor` → HeatingTemp: FAIL
- Page 5: `mechanical ventilation system installed` → Ventilation: PASS
- Page 6: `natural light through windows` → Ventilation: INA

---

## Ground Truth JSON

Location: `isc-api/src/main/resources/benchmark/benchmark-ground-truth.json`

```json
{
  "testCases": [
    {
      "pdfFile": "structural-benchmark.pdf",
      "pageIndex": 0,
      "ruleId": "NBC-9.5.1.1-LIVE-LOAD",
      "expectedResult": "PASS",
      "category": "simple"
    },
    {
      "pdfFile": "structural-benchmark.pdf",
      "pageIndex": 1,
      "ruleId": "NBC-9.5.1.1-LIVE-LOAD",
      "expectedResult": "INFO_NOT_AVAILABLE",
      "category": "simple"
    }
  ]
}
```

`pageIndex` is 0-based (maps to `ExtractedPage` at that index in the PDF).

---

## PDF Generation

**`BenchmarkPdfGenerator.java`** — standalone class with `public static void main(String[] args)` in `isc-api`. Uses iText 7 (already a dependency). Run once locally; commit generated PDFs to git.

- Output directory: `isc-api/src/main/resources/benchmark/pdfs/`
- One iText `Document` per PDF, one paragraph per page (using `document.add(new AreaBreak())`)
- Font: Helvetica, plain text — no formatting needed, rules parse plain text

---

## New Files

| File | Module | Description |
|------|--------|-------------|
| `BenchmarkPdfGenerator.java` | `isc-api` | One-shot PDF generator (main method) |
| `benchmark/pdfs/structural-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark/pdfs/foundation-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark/pdfs/roofing-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark/pdfs/fire-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark/pdfs/exit-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark/pdfs/hvac-benchmark.pdf` | `isc-api/resources` | Generated, committed to git |
| `benchmark-ground-truth.json` | `isc-api/resources/benchmark` | Ground truth labels |
| `BenchmarkResult.java` | `isc-api` | Response DTO |
| `BenchmarkService.java` | `isc-api` | Core benchmark logic |
| `BenchmarkController.java` | `isc-api` | REST controller |
| OpenAPI spec update | `isc-api/resources/openapi` | Add `GET /api/v1/compliance/benchmark` |

---

## API Response Schema

```json
{
  "totalTestCases": 46,
  "correctPredictions": 43,
  "overallAccuracy": 0.935,
  "simpleRuleAccuracy": 0.952,
  "complexRuleAccuracy": 0.920,
  "eo5Compliant": true,
  "packageResults": [
    { "package": "structural", "testCases": 4,  "correct": 4,  "accuracy": 1.000 },
    { "package": "foundation", "testCases": 2,  "correct": 2,  "accuracy": 1.000 },
    { "package": "roofing",    "testCases": 6,  "correct": 6,  "accuracy": 1.000 },
    { "package": "fire",       "testCases": 10, "correct": 9,  "accuracy": 0.900 },
    { "package": "exit",       "testCases": 18, "correct": 17, "accuracy": 0.944 },
    { "package": "hvac",       "testCases": 6,  "correct": 5,  "accuracy": 0.833 }
  ],
  "ruleResults": [
    {
      "ruleId": "NBC-9.5.1.1-LIVE-LOAD",
      "category": "simple",
      "testCases": 2,
      "correct": 2,
      "accuracy": 1.0
    }
  ]
}
```

**Accuracy formula:**
- `correct` = count of test cases where `actual == expected`
- `simpleRuleAccuracy` = correct(simple) / total(simple)
- `complexRuleAccuracy` = correct(complex) / total(complex)
- `eo5Compliant` = `simpleRuleAccuracy >= 0.90 && complexRuleAccuracy >= 0.80`

---

## Key Technical Decisions

- **Per-page CheckContext**: each page of a benchmark PDF becomes a standalone `CheckContext` with a single-page `PdfExtractionResult`. This isolates test scenarios and prevents one page's content from polluting another rule's result.
- **iText 7 for PDF generation**: already a dependency in `isc-report`; `BenchmarkPdfGenerator` lives in `isc-api` which already depends on `isc-report` transitively via the Spring Boot fat jar classpath — no new pom dependency needed.
- **PDFs committed to git**: static resources, generated once, deterministic. No runtime generation overhead.
- **OpenAPI-first**: add `GET /api/v1/compliance/benchmark` to `isc-api.yaml` before implementing the controller.
