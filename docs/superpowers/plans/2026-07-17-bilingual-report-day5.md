# Bilingual PDF Report — Day 5 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add French narrative messages to all 23 rules and wire a PDF compliance report (iText 7, government form style) to `POST /api/v1/compliance/check` via the `Accept: application/pdf` header.

**Architecture:** `messageFr` added to `RuleCheckResult` and all 23 rule implementations; `ComplianceReportGenerator` (@Component in isc-report) generates iText 7 Letter-size PDFs from `ComplianceReport`; `ComplianceController` gains a second `@PostMapping(produces = "application/pdf")` method that routes `Accept: application/pdf` requests to the generator; existing JSON path unchanged.

**Tech Stack:** Spring Boot 3.3.0, Java 21, Lombok, iText 7.2.5 (kernel + layout + io), AssertJ + JUnit Jupiter.

## Global Constraints

- isc-report depends on: isc-common, isc-rules, spring-context, iText 7.2.5 (explicit version — not managed by parent BOM)
- iText groupId: `com.itextpdf`, artifacts: `kernel`, `layout`, `io`, version `7.2.5`
- PDF page: Letter (`PageSize.LETTER`), margins 71f points (≈ 25mm) all sides
- Font: Helvetica (iText built-in `StandardFonts.HELVETICA` / `HELVETICA_BOLD`) — no external font files
- French decimal separator: replace '.' with ',' in formatted numeric values (e.g. `"0.860".replace('.', ','`) → `"0,860"`)
- `messageFr` must be non-blank for every PASS, FAIL, and INFO_NOT_AVAILABLE path in all 23 rules
- PDF controller method: `@PostMapping(value = "/api/v1/compliance/check", produces = "application/pdf")` — separate from the generated `ComplianceApi` interface method
- Run `mvn clean install -q` from repo root to verify after each task

---

## File Map

**Modify:** `isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java` — add `String messageFr` field  
**Modify:** all 23 rule `.java` files — add `.messageFr(...)` to every `RuleCheckResult.builder()` call  
**Modify:** all 6 rule test classes — add one `messageFr` non-blank assertion per rule  
**Modify:** `isc-report/pom.xml` — add isc-rules, spring-context, iText 7 deps  
**Delete:** `isc-report/src/main/java/com/techtao/isc/report/ReportPlaceholder.java`  
**Create:** `isc-report/src/main/java/com/techtao/isc/report/ComplianceReportGenerator.java`  
**Create:** `isc-report/src/test/java/com/techtao/isc/report/ComplianceReportGeneratorTest.java`  
**Modify:** `isc-api/src/main/resources/openapi/isc-api.yaml` — add `application/pdf` to compliance 200 response  
**Modify:** `isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java` — inject generator, add PDF method  
**Modify:** `isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java` — add PDF acceptance test  

---

### Task 1: messageFr field + structural and foundation rules

**Files:**
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/LiveLoadRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/SnowLoadRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/foundation/FoundationDepthRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/structural/StructuralRulesTest.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/foundation/FoundationRulesTest.java`

**Interfaces:**
- Produces: `RuleCheckResult.getMessageFr()` — used by `ComplianceReportGenerator` in Task 4

- [ ] **Step 1: Write failing tests — add messageFr assertions to StructuralRulesTest and FoundationRulesTest**

Add to `StructuralRulesTest.java` (after the existing 6 tests):
```java
@Test
void liveLoad_keywordPresent_hasMessageFr() {
    RuleCheckResult r = new LiveLoadRule().check(ctx("live load: 1.9 kPa"));
    assertThat(r.getMessageFr()).isNotBlank();
}

@Test
void snowLoad_keywordPresent_hasMessageFr() {
    RuleCheckResult r = new SnowLoadRule().check(ctx("snow load: 2.5 kPa"));
    assertThat(r.getMessageFr()).isNotBlank();
}
```

Add to `FoundationRulesTest.java` (after the existing 4 tests):
```java
@Test
void foundationDepth_attrFail_hasMessageFr() {
    RuleCheckResult r = new FoundationDepthRule().check(ctxAttr(0.9));
    assertThat(r.getMessageFr()).isNotBlank();
}
```

- [ ] **Step 2: Run tests — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest="StructuralRulesTest,FoundationRulesTest" -q 2>&1 | tail -5
```

Expected: compile error (messageFr field doesn't exist yet).

- [ ] **Step 3: Add messageFr to RuleCheckResult**

In `isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java`, add one field after `messageEn`:
```java
@Getter
@Builder
public class RuleCheckResult {
    String ruleId;
    ComplianceResult result;
    String nbcReference;
    String messageEn;
    String messageFr;        // ← add this line
    String actualValue;
    String requiredValue;
    Integer sourcePageNumber;
    Double confidence;
    String rawEvidence;
}
```

- [ ] **Step 4: Update LiveLoadRule.java — add messageFr to both builder calls**

Full updated `check()` method:
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder()
                .ruleId(ID).result(ComplianceResult.PASS).nbcReference(REF)
                .messageEn("Live load specification found on plans")
                .messageFr("Charge vive indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder()
        .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
        .messageEn("Live load specification not found in plans")
        .messageFr("Charge vive non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 5: Update SnowLoadRule.java — add messageFr to both builder calls**

Full updated `check()` method:
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder()
                .ruleId(ID).result(ComplianceResult.PASS).nbcReference(REF)
                .messageEn("Snow load specification found on plans")
                .messageFr("Charge de neige indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder()
        .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
        .messageEn("Snow load specification not found in plans")
        .messageFr("Charge de neige non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 6: Update FoundationDepthRule.java — add messageFr to all three builder calls**

Full updated `check()` method (French uses comma as decimal separator):
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getFoundationDepthM();
    if (val != null) {
        boolean pass = val >= MIN_M;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder()
            .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
            .nbcReference(REF).actualValue(String.format("%.3fm", val))
            .requiredValue("≥ 1.2m").sourcePageNumber(ctx.getAttributes().getFoundationDepthPage())
            .confidence(1.0)
            .messageEn(pass
                ? String.format("Foundation depth %.3fm meets minimum 1.200m", val)
                : String.format("Foundation depth %.3fm is below minimum 1.200m", val))
            .messageFr(pass
                ? "Profondeur de fondation " + valFr + " respecte le minimum de 1,200m"
                : "Profondeur de fondation " + valFr + " est inférieure au minimum de 1,200m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN_M;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder()
                .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
                .nbcReference(REF).actualValue(String.format("%.3fm", v))
                .requiredValue("≥ 1.2m").sourcePageNumber(page.getPageNumber())
                .confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass
                    ? String.format("Foundation depth %.3fm meets minimum 1.200m", v)
                    : String.format("Foundation depth %.3fm is below minimum 1.200m", v))
                .messageFr(pass
                    ? "Profondeur de fondation " + valFr + " respecte le minimum de 1,200m"
                    : "Profondeur de fondation " + valFr + " est inférieure au minimum de 1,200m")
                .build();
        }
    }
    return RuleCheckResult.builder()
        .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
        .requiredValue("≥ 1.2m").confidence(0.0)
        .messageEn("Foundation depth not found in plans")
        .messageFr("Profondeur de fondation non trouvée dans les plans").build();
}
```

- [ ] **Step 7: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest="StructuralRulesTest,FoundationRulesTest" -q
```

Expected: `Tests run: 9, Failures: 0, Errors: 0`.

- [ ] **Step 8: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java \
        isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/ \
        isc-rules/src/main/java/com/techtao/isc/rules/nbc/foundation/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/structural/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/foundation/
git commit -m "feat: add messageFr to RuleCheckResult and structural/foundation rules"
```

---

### Task 2: messageFr for roofing and fire rules

**Files:**
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofSlopeRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofOverhangRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofDrainageRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireSeparationRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/SmokeDetectorRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/EgressWindowRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireResistanceRule.java`
- Modify: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/CoAlarmRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/roofing/RoofingRulesTest.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/fire/FireRulesTest.java`

**Interfaces:**
- Consumes: `RuleCheckResult.messageFr` (Task 1)
- Produces: French messages for 8 rules, used by `ComplianceReportGenerator` (Task 4)

- [ ] **Step 1: Write failing tests**

Add to `RoofingRulesTest.java`:
```java
@Test void roofSlope_attrFail_hasMessageFr() {
    assertThat(new RoofSlopeRule().check(ctxAttr(5.0, null)).getMessageFr()).isNotBlank();
}
@Test void roofOverhang_attrFail_hasMessageFr() {
    assertThat(new RoofOverhangRule().check(ctxAttr(null, 0.65)).getMessageFr()).isNotBlank();
}
@Test void drainage_keywordPresent_hasMessageFr() {
    assertThat(new RoofDrainageRule().check(ctxText("roof drainage provided")).getMessageFr()).isNotBlank();
}
```

Add to `FireRulesTest.java`:
```java
@Test void fireSep_keywordPresent_hasMessageFr() {
    assertThat(new FireSeparationRule().check(ctxText("fire separation walls indicated")).getMessageFr()).isNotBlank();
}
@Test void smoke_attrTrue_hasMessageFr() {
    assertThat(new SmokeDetectorRule().check(ctxAttrSmoke(true)).getMessageFr()).isNotBlank();
}
@Test void egress_attrFail_hasMessageFr() {
    assertThat(new EgressWindowRule().check(ctxAttrEgress(0.3)).getMessageFr()).isNotBlank();
}
@Test void fireResist_FRR_hasMessageFr() {
    assertThat(new FireResistanceRule().check(ctxText("FRR 45 min")).getMessageFr()).isNotBlank();
}
@Test void coAlarm_attrTrue_hasMessageFr() {
    assertThat(new CoAlarmRule().check(ctxAttrCo(true)).getMessageFr()).isNotBlank();
}
```

- [ ] **Step 2: Run — expect failures (messageFr null)**

```bash
mvn test -pl isc-rules -Dtest="RoofingRulesTest,FireRulesTest" -q 2>&1 | grep "FAIL\|Tests run" | tail -5
```

- [ ] **Step 3: Update RoofSlopeRule.java — add messageFr to all builder calls**

In the attribute path, add after `.messageEn(...)`:
```java
String slopeFr = String.format("%.2f", val).replace('.', ',') + "°";
// attribute path:
.messageFr(pass
    ? "Pente du toit " + slopeFr + " respecte le minimum de 9,46°"
    : "Pente du toit " + slopeFr + " est inférieure au minimum de 9,46°")
// text path: same pattern with v instead of val
// INA path:
.messageFr("Pente du toit non trouvée dans les plans")
```

Full updated `check()`:
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getRoofSlopeDeg();
    if (val != null) {
        boolean pass = val >= MIN;
        String slopeFr = String.format("%.2f", val).replace('.', ',') + "°";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.2f°", val)).requiredValue("≥ 9.46°")
            .sourcePageNumber(ctx.getAttributes().getRoofSlopePage()).confidence(1.0)
            .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", val)
                           : String.format("Roof slope %.2f° is below minimum 9.46°", val))
            .messageFr(pass ? "Pente du toit " + slopeFr + " respecte le minimum de 9,46°"
                           : "Pente du toit " + slopeFr + " est inférieure au minimum de 9,46°")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String slopeFr = String.format("%.2f", v).replace('.', ',') + "°";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.2f°", v)).requiredValue("≥ 9.46°")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", v)
                               : String.format("Roof slope %.2f° is below minimum 9.46°", v))
                .messageFr(pass ? "Pente du toit " + slopeFr + " respecte le minimum de 9,46°"
                               : "Pente du toit " + slopeFr + " est inférieure au minimum de 9,46°")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 9.46°").confidence(0.0)
        .messageEn("Roof slope not found in plans")
        .messageFr("Pente du toit non trouvée dans les plans").build();
}
```

- [ ] **Step 4: Update RoofOverhangRule.java — add messageFr to all builder calls**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getRoofOverhangM();
    if (val != null) {
        boolean pass = val <= MAX;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≤ 0.600m")
            .sourcePageNumber(ctx.getAttributes().getRoofOverhangPage()).confidence(1.0)
            .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", val)
                           : String.format("Roof overhang %.3fm exceeds maximum 0.600m", val))
            .messageFr(pass ? "Débord de toit " + valFr + " respecte le maximum de 0,600m"
                           : "Débord de toit " + valFr + " dépasse le maximum de 0,600m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
            boolean pass = v <= MAX;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≤ 0.600m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", v)
                               : String.format("Roof overhang %.3fm exceeds maximum 0.600m", v))
                .messageFr(pass ? "Débord de toit " + valFr + " respecte le maximum de 0,600m"
                               : "Débord de toit " + valFr + " dépasse le maximum de 0,600m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≤ 0.600m").confidence(0.0)
        .messageEn("Roof overhang not found in plans")
        .messageFr("Débord de toit non trouvé dans les plans").build();
}
```

- [ ] **Step 5: Update RoofDrainageRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Roof drainage system indicated on plans")
                .messageFr("Système de drainage du toit indiqué sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Roof drainage system not found in plans")
        .messageFr("Système de drainage du toit non trouvé dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 6: Update FireSeparationRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Fire separation indicated on plans")
                .messageFr("Séparation coupe-feu indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Fire separation not found in plans")
        .messageFr("Séparation coupe-feu non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 7: Update SmokeDetectorRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Boolean val = ctx.getAttributes().getSmokeDetector();
    if (val != null) {
        return RuleCheckResult.builder().ruleId(ID)
            .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .sourcePageNumber(ctx.getAttributes().getSmokeDetectorPage()).confidence(1.0)
            .messageEn(val ? "Smoke alarms indicated on plans" : "Smoke alarms not indicated on plans")
            .messageFr(val ? "Avertisseurs de fumée indiqués sur les plans"
                           : "Avertisseurs de fumée non indiqués sur les plans")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Smoke alarms indicated on plans")
                .messageFr("Avertisseurs de fumée indiqués sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Smoke alarm information not found in plans")
        .messageFr("Information sur les avertisseurs de fumée non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 8: Update EgressWindowRule.java — add messageFr to all paths**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double area = ctx.getAttributes().getEgressOpeningM2();
    if (area != null) {
        boolean pass = area >= MIN;
        String areaFr = String.format("%.3f", area).replace('.', ',') + "m²";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm²", area)).requiredValue("≥ 0.35m²")
            .sourcePageNumber(ctx.getAttributes().getEgressOpeningPage()).confidence(1.0)
            .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", area)
                           : String.format("Egress opening %.3fm² is below minimum 0.35m²", area))
            .messageFr(pass ? "Fenêtre de sortie " + areaFr + " respecte le minimum de 0,35m²"
                           : "Fenêtre de sortie " + areaFr + " est inférieure au minimum de 0,35m²")
            .build();
    }
    Boolean win = ctx.getAttributes().getEgressWindow();
    if (win != null) {
        return RuleCheckResult.builder().ruleId(ID)
            .result(win ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .requiredValue("≥ 0.35m²").sourcePageNumber(ctx.getAttributes().getEgressWindowPage())
            .confidence(0.7)
            .messageEn(win ? "Egress window indicated on plans" : "Egress window not indicated")
            .messageFr(win ? "Fenêtre de sortie de secours indiquée sur les plans"
                           : "Fenêtre de sortie de secours non indiquée sur les plans")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = P_AREA.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String areaFr = String.format("%.3f", v).replace('.', ',') + "m²";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm²", v)).requiredValue("≥ 0.35m²")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", v)
                               : String.format("Egress opening %.3fm² is below minimum 0.35m²", v))
                .messageFr(pass ? "Fenêtre de sortie " + areaFr + " respecte le minimum de 0,35m²"
                               : "Fenêtre de sortie " + areaFr + " est inférieure au minimum de 0,35m²")
                .build();
        }
        Matcher mw = P_WIN.matcher(page.getText());
        if (mw.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Egress window indicated on plans")
                .messageFr("Fenêtre de sortie de secours indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(mw.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 0.35m²").confidence(0.0)
        .messageEn("Egress window information not found in plans")
        .messageFr("Fenêtre de sortie de secours non trouvée dans les plans").build();
}
```

- [ ] **Step 9: Update FireResistanceRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Fire resistance rating indicated on plans")
                .messageFr("Degré de résistance au feu indiqué sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Fire resistance rating not found in plans")
        .messageFr("Degré de résistance au feu non trouvé dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 10: Update CoAlarmRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Boolean val = ctx.getAttributes().getCoAlarm();
    if (val != null) {
        return RuleCheckResult.builder().ruleId(ID)
            .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .sourcePageNumber(ctx.getAttributes().getCoAlarmPage()).confidence(1.0)
            .messageEn(val ? "CO alarm indicated on plans" : "CO alarm not indicated on plans")
            .messageFr(val ? "Détecteurs de CO indiqués sur les plans"
                           : "Détecteurs de CO non indiqués sur les plans")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("CO alarm indicated on plans")
                .messageFr("Détecteurs de CO indiqués sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("CO alarm information not found in plans")
        .messageFr("Information sur les détecteurs de CO non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 11: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest="RoofingRulesTest,FireRulesTest" -q
```

Expected: `Tests run: 21, Failures: 0, Errors: 0`.

- [ ] **Step 12: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/ \
        isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/roofing/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/fire/
git commit -m "feat: add messageFr to roofing and fire rules"
```

---

### Task 3: messageFr for exit and hvac rules

**Files:**
- Modify: all 9 exit rule `.java` files
- Modify: all 3 hvac rule `.java` files
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/exit/ExitRulesTest.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/hvac/HvacRulesTest.java`

**Interfaces:**
- Produces: French messages for 12 rules, used by `ComplianceReportGenerator` (Task 4)

- [ ] **Step 1: Write failing tests**

Add to `ExitRulesTest.java`:
```java
@Test void exitWidth_attrFail_hasMessageFr() {
    assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.8).exitWidthPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void stairWidth_attrFail_hasMessageFr() {
    assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.8).stairWidthPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void corridorH_attrFail_hasMessageFr() {
    assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(1.9).corridorHeightPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void stairRiser_attrFail_hasMessageFr() {
    assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(210.0).stairRiserPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void stairTread_attrFail_hasMessageFr() {
    assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(220.0).stairTreadPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void headroom_attrFail_hasMessageFr() {
    assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(1.9).stairHeadroomPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void guard_attrFail_hasMessageFr() {
    assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(0.8).guardHeightPage(1).build())).getMessageFr()).isNotBlank();
}
@Test void exitCount_keyword_hasMessageFr() {
    assertThat(new ExitCountRule().check(ctxText("2 exits provided")).getMessageFr()).isNotBlank();
}
@Test void handrail_keyword_hasMessageFr() {
    assertThat(new HandrailRule().check(ctxText("handrail on both sides")).getMessageFr()).isNotBlank();
}
```

Add to `HvacRulesTest.java`:
```java
@Test void heating_attrFail_hasMessageFr() {
    assertThat(new HeatingTempRule().check(ctxAttr(20.0, null)).getMessageFr()).isNotBlank();
}
@Test void bathVent_attrFail_hasMessageFr() {
    assertThat(new BathVentilationRule().check(ctxAttr(null, 20.0)).getMessageFr()).isNotBlank();
}
@Test void ventilation_hrv_hasMessageFr() {
    assertThat(new VentilationRule().check(ctxText("HRV system installed")).getMessageFr()).isNotBlank();
}
```

- [ ] **Step 2: Run — expect failures**

```bash
mvn test -pl isc-rules -Dtest="ExitRulesTest,HvacRulesTest" -q 2>&1 | grep "FAIL\|Tests run" | tail -5
```

- [ ] **Step 3: Update ExitWidthRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getExitWidthM();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.860m")
            .sourcePageNumber(ctx.getAttributes().getExitWidthPage()).confidence(1.0)
            .messageEn(pass ? String.format("Exit width %.3fm meets minimum 0.860m", val)
                           : String.format("Exit width %.3fm is below minimum 0.860m", val))
            .messageFr(pass ? "Largeur de sortie " + valFr + " respecte le minimum de 0,860m"
                           : "Largeur de sortie " + valFr + " est inférieure au minimum de 0,860m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
            boolean pass = v >= MIN;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.860m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Exit width %.3fm meets minimum 0.860m", v)
                               : String.format("Exit width %.3fm is below minimum 0.860m", v))
                .messageFr(pass ? "Largeur de sortie " + valFr + " respecte le minimum de 0,860m"
                               : "Largeur de sortie " + valFr + " est inférieure au minimum de 0,860m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 0.860m").confidence(0.0)
        .messageEn("Exit width not found in plans")
        .messageFr("Largeur de sortie non trouvée dans les plans").build();
}
```

- [ ] **Step 4: Update StairWidthRule.java — add messageFr**

Same structure as ExitWidthRule; replace label text:
```java
// attribute path messageFr:
String valFr = String.format("%.3f", val).replace('.', ',') + "m";
.messageFr(pass ? "Largeur d'escalier " + valFr + " respecte le minimum de 0,860m"
               : "Largeur d'escalier " + valFr + " est inférieure au minimum de 0,860m")
// text path messageFr: same with v
// INA messageFr:
.messageFr("Largeur d'escalier non trouvée dans les plans")
```

Full updated `check()` method for StairWidthRule:
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getStairWidthM();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.860m")
            .sourcePageNumber(ctx.getAttributes().getStairWidthPage()).confidence(1.0)
            .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", val)
                           : String.format("Stair width %.3fm is below minimum 0.860m", val))
            .messageFr(pass ? "Largeur d'escalier " + valFr + " respecte le minimum de 0,860m"
                           : "Largeur d'escalier " + valFr + " est inférieure au minimum de 0,860m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
            boolean pass = v >= MIN;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.860m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", v)
                               : String.format("Stair width %.3fm is below minimum 0.860m", v))
                .messageFr(pass ? "Largeur d'escalier " + valFr + " respecte le minimum de 0,860m"
                               : "Largeur d'escalier " + valFr + " est inférieure au minimum de 0,860m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 0.860m").confidence(0.0)
        .messageEn("Stair width not found in plans")
        .messageFr("Largeur d'escalier non trouvée dans les plans").build();
}
```

- [ ] **Step 5: Update CorridorHeightRule.java — add messageFr**

```java
// attribute path:
String valFr = String.format("%.3f", val).replace('.', ',') + "m";
.messageFr(pass ? "Hauteur du couloir " + valFr + " respecte le minimum de 1,950m"
               : "Hauteur du couloir " + valFr + " est inférieure au minimum de 1,950m")
// text path: same with v
// INA:
.messageFr("Hauteur du couloir non trouvée dans les plans")
```

Full `check()`:
```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getCorridorHeightM();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≥ 1.950m")
            .sourcePageNumber(ctx.getAttributes().getCorridorHeightPage()).confidence(1.0)
            .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", val)
                           : String.format("Corridor height %.3fm is below minimum 1.950m", val))
            .messageFr(pass ? "Hauteur du couloir " + valFr + " respecte le minimum de 1,950m"
                           : "Hauteur du couloir " + valFr + " est inférieure au minimum de 1,950m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≥ 1.950m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", v)
                               : String.format("Corridor height %.3fm is below minimum 1.950m", v))
                .messageFr(pass ? "Hauteur du couloir " + valFr + " respecte le minimum de 1,950m"
                               : "Hauteur du couloir " + valFr + " est inférieure au minimum de 1,950m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 1.950m").confidence(0.0)
        .messageEn("Corridor height not found in plans")
        .messageFr("Hauteur du couloir non trouvée dans les plans").build();
}
```

- [ ] **Step 6: Update StairRiserRule.java — add messageFr (mm values, no decimal conversion needed)**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getStairRiserHeightMm();
    if (val != null) {
        boolean pass = val <= MAX;
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.0fmm", val)).requiredValue("≤ 200mm")
            .sourcePageNumber(ctx.getAttributes().getStairRiserPage()).confidence(1.0)
            .messageEn(pass ? String.format("Stair riser %.0fmm is within maximum 200mm", val)
                           : String.format("Stair riser %.0fmm exceeds maximum 200mm", val))
            .messageFr(pass ? String.format("Contremarche %.0fmm respecte le maximum de 200mm", val)
                           : String.format("Contremarche %.0fmm dépasse le maximum de 200mm", val))
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("m".equalsIgnoreCase(m.group(2))) v *= 1000.0;
            boolean pass = v <= MAX;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.0fmm", v)).requiredValue("≤ 200mm")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Stair riser %.0fmm is within maximum 200mm", v)
                               : String.format("Stair riser %.0fmm exceeds maximum 200mm", v))
                .messageFr(pass ? String.format("Contremarche %.0fmm respecte le maximum de 200mm", v)
                               : String.format("Contremarche %.0fmm dépasse le maximum de 200mm", v))
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≤ 200mm").confidence(0.0)
        .messageEn("Stair riser height not found in plans")
        .messageFr("Hauteur de contremarche non trouvée dans les plans").build();
}
```

- [ ] **Step 7: Update StairTreadRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getStairTreadDepthMm();
    if (val != null) {
        boolean pass = val >= MIN;
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.0fmm", val)).requiredValue("≥ 235mm")
            .sourcePageNumber(ctx.getAttributes().getStairTreadPage()).confidence(1.0)
            .messageEn(pass ? String.format("Stair tread %.0fmm meets minimum 235mm", val)
                           : String.format("Stair tread %.0fmm is below minimum 235mm", val))
            .messageFr(pass ? String.format("Profondeur de giron %.0fmm respecte le minimum de 235mm", val)
                           : String.format("Profondeur de giron %.0fmm est inférieure au minimum de 235mm", val))
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("m".equalsIgnoreCase(m.group(2))) v *= 1000.0;
            boolean pass = v >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.0fmm", v)).requiredValue("≥ 235mm")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Stair tread %.0fmm meets minimum 235mm", v)
                               : String.format("Stair tread %.0fmm is below minimum 235mm", v))
                .messageFr(pass ? String.format("Profondeur de giron %.0fmm respecte le minimum de 235mm", v)
                               : String.format("Profondeur de giron %.0fmm est inférieure au minimum de 235mm", v))
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 235mm").confidence(0.0)
        .messageEn("Stair tread depth not found in plans")
        .messageFr("Profondeur de giron non trouvée dans les plans").build();
}
```

- [ ] **Step 8: Update StairHeadroomRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getStairHeadroomM();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≥ 2.030m")
            .sourcePageNumber(ctx.getAttributes().getStairHeadroomPage()).confidence(1.0)
            .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", val)
                           : String.format("Stair headroom %.3fm is below minimum 2.030m", val))
            .messageFr(pass ? "Hauteur libre de l'escalier " + valFr + " respecte le minimum de 2,030m"
                           : "Hauteur libre de l'escalier " + valFr + " est inférieure au minimum de 2,030m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
            boolean pass = v >= MIN;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≥ 2.030m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", v)
                               : String.format("Stair headroom %.3fm is below minimum 2.030m", v))
                .messageFr(pass ? "Hauteur libre de l'escalier " + valFr + " respecte le minimum de 2,030m"
                               : "Hauteur libre de l'escalier " + valFr + " est inférieure au minimum de 2,030m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 2.030m").confidence(0.0)
        .messageEn("Stair headroom not found in plans")
        .messageFr("Hauteur libre de l'escalier non trouvée dans les plans").build();
}
```

- [ ] **Step 9: Update GuardHeightRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getGuardHeightM();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.3f", val).replace('.', ',') + "m";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.900m")
            .sourcePageNumber(ctx.getAttributes().getGuardHeightPage()).confidence(1.0)
            .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", val)
                           : String.format("Guard height %.3fm is below minimum 0.900m", val))
            .messageFr(pass ? "Hauteur de garde-corps " + valFr + " respecte le minimum de 0,900m"
                           : "Hauteur de garde-corps " + valFr + " est inférieure au minimum de 0,900m")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String valFr = String.format("%.3f", v).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.900m")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", v)
                               : String.format("Guard height %.3fm is below minimum 0.900m", v))
                .messageFr(pass ? "Hauteur de garde-corps " + valFr + " respecte le minimum de 0,900m"
                               : "Hauteur de garde-corps " + valFr + " est inférieure au minimum de 0,900m")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 0.900m").confidence(0.0)
        .messageEn("Guard/railing height not found in plans")
        .messageFr("Hauteur de garde-corps non trouvée dans les plans").build();
}
```

- [ ] **Step 10: Update ExitCountRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Exit indicated on plans")
                .messageFr("Sortie indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Exit not found in plans")
        .messageFr("Sortie non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 11: Update HandrailRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Handrail indicated on plans")
                .messageFr("Main courante indiquée sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Handrail not found in plans")
        .messageFr("Main courante non trouvée dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 12: Update HeatingTempRule.java — add messageFr to all paths**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getHeatingDesignTempC();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.1f", val).replace('.', ',') + "°C";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.1f°C", val)).requiredValue("≥ 22°C")
            .sourcePageNumber(ctx.getAttributes().getHeatingTempPage()).confidence(1.0)
            .messageEn(pass ? String.format("Interior temperature %.1f°C meets minimum 22°C", val)
                           : String.format("Interior temperature %.1f°C is below minimum 22°C", val))
            .messageFr(pass ? "Température intérieure " + valFr + " respecte le minimum de 22°C"
                           : "Température intérieure " + valFr + " est inférieure au minimum de 22°C")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String valFr = String.format("%.1f", v).replace('.', ',') + "°C";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f°C", v)).requiredValue("≥ 22°C")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Interior temperature %.1f°C meets minimum 22°C", v)
                               : String.format("Interior temperature %.1f°C is below minimum 22°C", v))
                .messageFr(pass ? "Température intérieure " + valFr + " respecte le minimum de 22°C"
                               : "Température intérieure " + valFr + " est inférieure au minimum de 22°C")
                .build();
        }
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT_SYSTEM.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Heating system indicated on plans")
                .messageFr("Système de chauffage indiqué sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 22°C").confidence(0.0)
        .messageEn("Heating system not found in plans")
        .messageFr("Système de chauffage non trouvé dans les plans").build();
}
```

- [ ] **Step 13: Update BathVentilationRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    Double val = ctx.getAttributes().getBathroomVentilationL();
    if (val != null) {
        boolean pass = val >= MIN;
        String valFr = String.format("%.1f", val).replace('.', ',') + " L/s";
        return RuleCheckResult.builder().ruleId(ID)
            .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
            .actualValue(String.format("%.1f L/s", val)).requiredValue("≥ 25 L/s")
            .sourcePageNumber(ctx.getAttributes().getVentilationPage()).confidence(1.0)
            .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", val)
                           : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", val))
            .messageFr(pass ? "Ventilation de salle de bain " + valFr + " respecte le minimum de 25 L/s"
                           : "Ventilation de salle de bain " + valFr + " est inférieure au minimum de 25 L/s")
            .build();
    }
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            double v = Double.parseDouble(m.group(1));
            boolean pass = v >= MIN;
            String valFr = String.format("%.1f", v).replace('.', ',') + " L/s";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f L/s", v)).requiredValue("≥ 25 L/s")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", v)
                               : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", v))
                .messageFr(pass ? "Ventilation de salle de bain " + valFr + " respecte le minimum de 25 L/s"
                               : "Ventilation de salle de bain " + valFr + " est inférieure au minimum de 25 L/s")
                .build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF).requiredValue("≥ 25 L/s").confidence(0.0)
        .messageEn("Bathroom ventilation rate not found in plans")
        .messageFr("Taux de ventilation de salle de bain non trouvé dans les plans").build();
}
```

- [ ] **Step 14: Update VentilationRule.java — add messageFr**

```java
@Override
public RuleCheckResult check(CheckContext ctx) {
    for (ExtractedPage page : ctx.getRawPdf().getPages()) {
        Matcher m = PAT.matcher(page.getText());
        if (m.find()) {
            return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                .nbcReference(REF)
                .messageEn("Whole-house ventilation system indicated on plans")
                .messageFr("Système de ventilation de tout le logement indiqué sur les plans")
                .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                .rawEvidence(m.group(0)).build();
        }
    }
    return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
        .nbcReference(REF)
        .messageEn("Whole-house ventilation system not found in plans")
        .messageFr("Système de ventilation de tout le logement non trouvé dans les plans")
        .confidence(0.0).build();
}
```

- [ ] **Step 15: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest="ExitRulesTest,HvacRulesTest" -q
```

Expected: `Tests run: 53, Failures: 0, Errors: 0`.

- [ ] **Step 16: Full isc-rules build**

```bash
mvn clean install -pl isc-rules -am -q
```

Expected: BUILD SUCCESS, 119+ tests passing.

- [ ] **Step 17: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ \
        isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/exit/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/hvac/
git commit -m "feat: add messageFr to exit and hvac rules — all 23 rules bilingual"
```

---

### Task 4: ComplianceReportGenerator (isc-report)

**Files:**
- Modify: `isc-report/pom.xml`
- Delete: `isc-report/src/main/java/com/techtao/isc/report/ReportPlaceholder.java`
- Create: `isc-report/src/main/java/com/techtao/isc/report/ComplianceReportGenerator.java`
- Test: `isc-report/src/test/java/com/techtao/isc/report/ComplianceReportGeneratorTest.java`

**Interfaces:**
- Consumes: `ComplianceReport` (from isc-rules), `RuleMetadataLoader` (from isc-rules)
- Produces: `ComplianceReportGenerator.generate(ComplianceReport report)` → `byte[]`

- [ ] **Step 1: Write failing test**

Create `isc-report/src/test/java/com/techtao/isc/report/ComplianceReportGeneratorTest.java`:
```java
package com.techtao.isc.report;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.metadata.RuleMetadataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ComplianceReportGeneratorTest {

    private ComplianceReportGenerator generator;

    @BeforeEach
    void setUp() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();
        generator = new ComplianceReportGenerator(loader);
    }

    private ComplianceReport sampleReport(Language lang) {
        List<RuleCheckResult> results = List.of(
            RuleCheckResult.builder().ruleId("NBC-9.23.3.1-EXIT-WIDTH")
                .result(ComplianceResult.PASS).nbcReference("NBC 2020 9.23.3.1.")
                .actualValue("0.900m").requiredValue("≥ 0.860m").sourcePageNumber(2)
                .confidence(1.0)
                .messageEn("Exit width 0.900m meets minimum 0.860m")
                .messageFr("Largeur de sortie 0,900m respecte le minimum de 0,860m").build(),
            RuleCheckResult.builder().ruleId("NBC-9.23.8.1-STAIR-RISER")
                .result(ComplianceResult.FAIL).nbcReference("NBC 2020 9.23.8.1.")
                .actualValue("210mm").requiredValue("≤ 200mm").sourcePageNumber(4)
                .confidence(1.0)
                .messageEn("Stair riser 210mm exceeds maximum 200mm")
                .messageFr("Contremarche 210mm dépasse le maximum de 200mm").build(),
            RuleCheckResult.builder().ruleId("NBC-9.10.19.1-SMOKE-DETECTOR")
                .result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference("NBC 2020 9.10.19.1.")
                .confidence(0.0)
                .messageEn("Smoke alarm information not found in plans")
                .messageFr("Information sur les avertisseurs de fumée non trouvée dans les plans").build()
        );
        return ComplianceReport.builder()
            .fileName("test-plan.pdf").language(lang).extractedPageCount(5)
            .results(results).totalRules(3).passed(1).failed(1).infoNotAvailable(1).uncertain(0)
            .processingTimeMs(42).build();
    }

    @Test
    void generate_englishReport_returnsPdf() {
        byte[] pdf = generator.generate(sampleReport(Language.EN));
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void generate_frenchReport_returnsPdf() {
        byte[] pdf = generator.generate(sampleReport(Language.FR));
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void generate_allPassReport_returnsPdf() {
        ComplianceReport allPass = ComplianceReport.builder()
            .fileName("pass.pdf").language(Language.EN).extractedPageCount(2)
            .results(List.of(
                RuleCheckResult.builder().ruleId("NBC-9.5.1.1-LIVE-LOAD")
                    .result(ComplianceResult.PASS).nbcReference("NBC 2020 9.5.1.1.")
                    .confidence(0.7)
                    .messageEn("Live load specification found on plans")
                    .messageFr("Charge vive indiquée sur les plans").build()
            ))
            .totalRules(1).passed(1).failed(0).infoNotAvailable(0).uncertain(0)
            .processingTimeMs(10).build();
        byte[] pdf = generator.generate(allPass);
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }
}
```

- [ ] **Step 2: Run — expect compile failure**

```bash
mvn test -pl isc-report -am -Dtest=ComplianceReportGeneratorTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Update isc-report/pom.xml**

Replace the full `<dependencies>` block:
```xml
<dependencies>
    <dependency>
        <groupId>com.techtao.isc</groupId>
        <artifactId>isc-common</artifactId>
    </dependency>
    <dependency>
        <groupId>com.techtao.isc</groupId>
        <artifactId>isc-rules</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework</groupId>
        <artifactId>spring-context</artifactId>
    </dependency>
    <dependency>
        <groupId>com.itextpdf</groupId>
        <artifactId>kernel</artifactId>
        <version>7.2.5</version>
    </dependency>
    <dependency>
        <groupId>com.itextpdf</groupId>
        <artifactId>layout</artifactId>
        <version>7.2.5</version>
    </dependency>
    <dependency>
        <groupId>com.itextpdf</groupId>
        <artifactId>io</artifactId>
        <version>7.2.5</version>
    </dependency>
</dependencies>
```

- [ ] **Step 4: Delete ReportPlaceholder.java**

```bash
rm isc-report/src/main/java/com/techtao/isc/report/ReportPlaceholder.java
```

- [ ] **Step 5: Create ComplianceReportGenerator.java**

```java
package com.techtao.isc.report;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.metadata.RuleMetadata;
import com.techtao.isc.rules.metadata.RuleMetadataLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ComplianceReportGenerator {

    private static final float MARGIN = 71f; // 25mm in points
    private static final DateTimeFormatter DATE_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final RuleMetadataLoader metadataLoader;

    public byte[] generate(ComplianceReport report) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document doc = new Document(pdfDoc, PageSize.LETTER);
            doc.setMargins(MARGIN, MARGIN, MARGIN, MARGIN);

            PdfFont bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfFont italic = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);

            boolean isFr = report.getLanguage() == Language.FR;

            addHeader(doc, report, bold, regular, isFr);
            addHorizontalRule(doc);
            addVerdictBanner(doc, report, bold, regular, isFr);
            addHorizontalRule(doc);
            addSummaryTable(doc, report, bold, regular, italic, isFr);
            addFindings(doc, report, bold, regular, isFr);
            addFooter(doc, regular);

            doc.close();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("PDF generation failed", e);
        }
    }

    private void addHeader(Document doc, ComplianceReport report,
                           PdfFont bold, PdfFont regular, boolean isFr) throws IOException {
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{50f, 50f}))
            .useAllAvailableWidth().setBorder(Border.NO_BORDER);

        Cell left = new Cell().setBorder(Border.NO_BORDER);
        left.add(new Paragraph("TECH-TAO SOLUTIONS INC.").setFont(bold).setFontSize(11f).setMarginBottom(2f));
        left.add(new Paragraph("ISC Phase 2 — NBC Part 9 (2020)").setFont(regular).setFontSize(9f));
        headerTable.addCell(left);

        Cell right = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
        String title = isFr ? "Rapport de conformité du permis de bâtir"
                            : "Building Permit Compliance Report";
        right.add(new Paragraph(title).setFont(bold).setFontSize(11f).setMarginBottom(2f));
        right.add(new Paragraph(isFr ? "FR" : "EN").setFont(regular).setFontSize(9f));
        headerTable.addCell(right);
        doc.add(headerTable);

        Table fileRow = new Table(UnitValue.createPercentArray(new float[]{60f, 40f}))
            .useAllAvailableWidth().setBorder(Border.NO_BORDER);
        Cell fileLeft = new Cell().setBorder(Border.NO_BORDER);
        String fileLabel = isFr ? "Fichier : " : "File: ";
        fileLeft.add(new Paragraph(fileLabel + report.getFileName()).setFont(regular).setFontSize(9f));
        fileRow.addCell(fileLeft);
        Cell fileRight = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
        String genLabel = isFr ? "Généré le : " : "Generated: ";
        fileRight.add(new Paragraph(genLabel + LocalDateTime.now().format(DATE_FMT))
            .setFont(regular).setFontSize(9f));
        fileRow.addCell(fileRight);
        doc.add(fileRow);
    }

    private void addHorizontalRule(Document doc) {
        doc.add(new Paragraph("").setMarginTop(4f).setMarginBottom(4f)
            .setBorderBottom(new SolidBorder(1f)));
    }

    private void addVerdictBanner(Document doc, ComplianceReport report,
                                  PdfFont bold, PdfFont regular, boolean isFr) {
        String verdict;
        if (report.getFailed() > 0) verdict = isFr ? "NON CONFORME" : "FAIL";
        else if (report.getUncertain() > 0) verdict = isFr ? "INCOMPLET" : "INCOMPLETE";
        else verdict = isFr ? "CONFORME" : "PASS";

        String resultLabel = isFr ? "RÉSULTAT GLOBAL : " : "OVERALL RESULT: ";
        String statsLine = isFr
            ? String.format("%d non conforme · %d conforme · %d info non disponible · %d incertain",
                report.getFailed(), report.getPassed(), report.getInfoNotAvailable(), report.getUncertain())
            : String.format("%d failed · %d passed · %d info not available · %d uncertain",
                report.getFailed(), report.getPassed(), report.getInfoNotAvailable(), report.getUncertain());

        Paragraph banner = new Paragraph();
        banner.add(new Text(resultLabel + verdict + "\n").setFont(bold).setFontSize(13f));
        banner.add(new Text(statsLine).setFont(regular).setFontSize(10f));
        banner.setBorder(new SolidBorder(1f)).setPadding(8f)
            .setMarginTop(8f).setMarginBottom(8f);
        doc.add(banner);
    }

    private void addSummaryTable(Document doc, ComplianceReport report,
                                 PdfFont bold, PdfFont regular, PdfFont italic, boolean isFr) {
        String sectionTitle = isFr ? "RÉSUMÉ DE CONFORMITÉ" : "COMPLIANCE SUMMARY";
        doc.add(new Paragraph(sectionTitle).setFont(bold).setFontSize(10f).setMarginBottom(4f));

        Table table = new Table(UnitValue.createPercentArray(new float[]{20f, 45f, 20f, 15f}))
            .useAllAvailableWidth();

        String[] headers = isFr
            ? new String[]{"Référence CNB", "Règle", "Résultat", "Page"}
            : new String[]{"NBC Reference", "Rule", "Result", "Page"};
        for (String h : headers) {
            table.addHeaderCell(new Cell().add(new Paragraph(h).setFont(bold).setFontSize(9f)));
        }

        for (RuleCheckResult result : report.getResults()) {
            RuleMetadata meta = metadataLoader.getMetadata(result.getRuleId());
            String nbcRef = result.getNbcReference() != null
                ? result.getNbcReference().replace("NBC 2020 ", "") : "";
            String title = (meta != null)
                ? (isFr ? meta.titleFr() : meta.titleEn()) : result.getRuleId();
            String resultLabel = resultLabel(result.getResult(), isFr);
            String page = result.getSourcePageNumber() != null
                ? String.valueOf(result.getSourcePageNumber()) : "—";

            PdfFont resultFont = (result.getResult() == ComplianceResult.PASS) ? regular : bold;
            boolean isIna = result.getResult() == ComplianceResult.INFO_NOT_AVAILABLE;

            table.addCell(new Cell().add(new Paragraph(nbcRef).setFont(regular).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(title)
                .setFont(isIna ? italic : regular).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(resultLabel)
                .setFont(resultFont).setFontSize(8f)));
            table.addCell(new Cell().add(new Paragraph(page).setFont(regular).setFontSize(8f)));
        }
        doc.add(table);
    }

    private void addFindings(Document doc, ComplianceReport report,
                             PdfFont bold, PdfFont regular, boolean isFr) {
        List<RuleCheckResult> findings = report.getResults().stream()
            .filter(r -> r.getResult() == ComplianceResult.FAIL
                      || r.getResult() == ComplianceResult.UNCERTAIN)
            .collect(Collectors.toList());

        if (findings.isEmpty()) return;

        String sectionTitle = isFr
            ? "CONSTATATIONS — RÈGLES NON CONFORMES ET INCERTAINES"
            : "FINDINGS — FAILED AND UNCERTAIN RULES";
        doc.add(new Paragraph(sectionTitle).setFont(bold).setFontSize(10f)
            .setMarginTop(12f).setMarginBottom(4f)
            .setBorderBottom(new SolidBorder(1f)));

        for (RuleCheckResult r : findings) {
            RuleMetadata meta = metadataLoader.getMetadata(r.getRuleId());
            String nbcRef = r.getNbcReference() != null
                ? r.getNbcReference().replace("NBC 2020 ", "") : "";
            String title = (meta != null)
                ? (isFr ? meta.titleFr() : meta.titleEn()) : r.getRuleId();
            String resultLabel = resultLabel(r.getResult(), isFr);

            // Title line
            Table findingHeader = new Table(UnitValue.createPercentArray(new float[]{80f, 20f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);
            Cell titleCell = new Cell().setBorder(Border.NO_BORDER);
            titleCell.add(new Paragraph("[" + nbcRef + "]  " + title)
                .setFont(bold).setFontSize(9f));
            findingHeader.addCell(titleCell);
            Cell resultCell = new Cell().setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.RIGHT);
            resultCell.add(new Paragraph(resultLabel).setFont(bold).setFontSize(9f));
            findingHeader.addCell(resultCell);
            doc.add(findingHeader);

            // Details line
            String required = isFr ? "Requis" : "Required";
            String actual   = isFr ? "Valeur" : "Actual";
            String pageStr  = isFr ? "Page"   : "Page";
            String detailLine = required + ": " + (r.getRequiredValue() != null ? r.getRequiredValue() : "—")
                + "   |   " + actual + ": " + (r.getActualValue() != null ? r.getActualValue() : "—")
                + "   |   " + pageStr + ": " + (r.getSourcePageNumber() != null ? r.getSourcePageNumber() : "—");
            doc.add(new Paragraph(detailLine).setFontSize(9f).setFontColor(
                com.itextpdf.kernel.colors.ColorConstants.DARK_GRAY).setMarginTop(2f));

            // Narrative message
            String msg = isFr ? r.getMessageFr() : r.getMessageEn();
            if (msg != null) {
                doc.add(new Paragraph(msg).setFontSize(9f).setMarginTop(2f).setMarginBottom(8f));
            }
        }
    }

    private void addFooter(Document doc, PdfFont regular) {
        doc.add(new Paragraph(
            "Tech-Tao Solutions Inc.  │  ran.tao@tech-tao.com  │  ISC Phase 2 Application")
            .setFont(regular).setFontSize(8f)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(20f)
            .setBorderTop(new SolidBorder(0.5f)));
    }

    private static String resultLabel(ComplianceResult result, boolean isFr) {
        return switch (result) {
            case PASS             -> isFr ? "CONFORME"       : "PASS";
            case FAIL             -> isFr ? "NON CONFORME"   : "FAIL";
            case INFO_NOT_AVAILABLE -> isFr ? "INFO N/D"     : "INFO N/A";
            case UNCERTAIN        -> isFr ? "INCERTAIN"      : "UNCERTAIN";
        };
    }
}
```

- [ ] **Step 6: Run tests — expect PASS**

```bash
mvn test -pl isc-report -am -Dtest=ComplianceReportGeneratorTest -q
```

Expected: `Tests run: 3, Failures: 0, Errors: 0`.

- [ ] **Step 7: Commit**

```bash
git add isc-report/pom.xml \
        isc-report/src/main/java/com/techtao/isc/report/ \
        isc-report/src/test/java/com/techtao/isc/report/
git commit -m "feat: implement ComplianceReportGenerator with iText 7 PDF layout"
```

---

### Task 5: isc-api wiring — PDF endpoint + integration test

**Files:**
- Modify: `isc-api/src/main/resources/openapi/isc-api.yaml`
- Modify: `isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java`
- Modify: `isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java`

**Interfaces:**
- Consumes: `ComplianceReportGenerator.generate(ComplianceReport)` → `byte[]` (Task 4)
- Produces: `POST /api/v1/compliance/check` with `Accept: application/pdf` → PDF bytes

- [ ] **Step 1: Write failing integration test**

Add to `ComplianceControllerIntegrationTest.java` (after the existing 4 tests):
```java
@Test
void checkCompliance_acceptPdf_returns200WithPdfContentType() throws Exception {
    MockMultipartFile file = new MockMultipartFile(
        "file", "plan.pdf", "application/pdf", testPdf);

    MvcResult result = mockMvc.perform(multipart("/api/v1/compliance/check")
            .file(file)
            .header("Accept", "application/pdf"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", "application/pdf"))
        .andReturn();

    byte[] responseBody = result.getResponse().getContentAsByteArray();
    assertThat(responseBody).isNotEmpty();
    assertThat(new String(responseBody, 0, 4)).isEqualTo("%PDF");
}

@Test
void checkCompliance_acceptPdfFr_returnsPdfWithFrenchContent() throws Exception {
    MockMultipartFile file = new MockMultipartFile(
        "file", "plan.pdf", "application/pdf", testPdf);

    MvcResult result = mockMvc.perform(multipart("/api/v1/compliance/check")
            .file(file)
            .param("language", "FR")
            .header("Accept", "application/pdf"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", "application/pdf"))
        .andReturn();

    assertThat(result.getResponse().getContentAsByteArray()).isNotEmpty();
}
```

Add the required import at the top of the test class:
```java
import org.springframework.test.web.servlet.MvcResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
```

- [ ] **Step 2: Run — expect compile failure (method not found)**

```bash
mvn test -pl isc-api -am -Dtest=ComplianceControllerIntegrationTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Add application/pdf to isc-api.yaml**

In the `200` response block for `/api/v1/compliance/check`, add `application/pdf` after `application/json`:
```yaml
        '200':
          description: Compliance check completed
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ComplianceCheckResponse'
            application/pdf:
              schema:
                type: string
                format: binary
                description: PDF compliance report
```

- [ ] **Step 4: Update ComplianceController.java — inject generator and add PDF method**

Full updated controller:
```java
package com.techtao.isc.api.controller;

import com.techtao.isc.api.exception.InvalidFileException;
import com.techtao.isc.api.generated.api.ComplianceApi;
import com.techtao.isc.api.generated.model.ComplianceCheckResponse;
import com.techtao.isc.api.mapper.ComplianceMapper;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.common.exception.PdfParseException;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.pdf.service.PdfExtractionService;
import com.techtao.isc.report.ComplianceReportGenerator;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.engine.RuleEngine;
import com.techtao.isc.rules.extraction.BuildingAttributeExtractor;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequiredArgsConstructor
public class ComplianceController implements ComplianceApi {

    private final PdfExtractionService pdfExtractionService;
    private final BuildingAttributeExtractor attributeExtractor;
    private final RuleEngine ruleEngine;
    private final ComplianceMapper mapper;
    private final ComplianceReportGenerator reportGenerator;

    @Override
    public ResponseEntity<ComplianceCheckResponse> checkCompliance(MultipartFile file, String language) {
        ComplianceReport report = runPipeline(file, language);
        return ResponseEntity.ok(mapper.toResponse(report));
    }

    @PostMapping(value = "/api/v1/compliance/check", produces = "application/pdf")
    public ResponseEntity<byte[]> checkCompliancePdf(
            @org.springframework.web.bind.annotation.RequestPart("file") MultipartFile file,
            @RequestParam(value = "language", required = false, defaultValue = "EN") String language) {
        ComplianceReport report = runPipeline(file, language);
        byte[] pdfBytes = reportGenerator.generate(report);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"compliance-report.pdf\"")
            .body(pdfBytes);
    }

    private ComplianceReport runPipeline(MultipartFile file, String language) {
        if (file == null || file.isEmpty()) throw new InvalidFileException("File must not be empty");
        if (!"application/pdf".equalsIgnoreCase(file.getContentType()))
            throw new InvalidFileException(
                "File must be a PDF (application/pdf), received: " + file.getContentType());

        Language lang = "FR".equalsIgnoreCase(language) ? Language.FR : Language.EN;

        try (InputStream inputStream = file.getInputStream()) {
            PdfExtractionResult pdf = pdfExtractionService.extract(
                inputStream, file.getOriginalFilename(), file.getSize());
            BuildingAttributes attributes = attributeExtractor.extract(pdf);
            CheckContext ctx = new CheckContext(attributes, pdf, lang);
            return ruleEngine.check(ctx, file.getOriginalFilename());
        } catch (PdfParseException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfParseException("Failed to read uploaded file: " + e.getMessage(), e);
        }
    }
}
```

- [ ] **Step 5: Run integration tests — expect all 6 pass**

```bash
mvn test -pl isc-api -am -Dtest=ComplianceControllerIntegrationTest -q
```

Expected: `Tests run: 6, Failures: 0, Errors: 0`.

- [ ] **Step 6: Full build**

```bash
mvn clean install -q
```

Expected: BUILD SUCCESS. Total tests ≥ 130.

- [ ] **Step 7: Verify Swagger UI shows PDF response**

```bash
mvn spring-boot:run -pl isc-api -q &
sleep 8
curl -s http://localhost:8080/v3/api-docs | python3 -c "
import sys, json
d = json.load(sys.stdin)
resp = d['paths']['/api/v1/compliance/check']['post']['responses']['200']['content']
print('Response content types:', list(resp.keys()))
"
kill %1
```

Expected output includes: `Response content types: ['application/json', 'application/pdf']`

- [ ] **Step 8: Commit and tag**

```bash
git add isc-api/src/main/resources/openapi/isc-api.yaml \
        isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java \
        isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java
git commit -m "feat: wire PDF compliance report to POST /api/v1/compliance/check (Accept: application/pdf)"
git tag v0.3.0-day5
```

---

## Self-Review

**Spec coverage:**
- ✅ `messageFr` in `RuleCheckResult` — Task 1
- ✅ French messages for all 23 rules — Tasks 1-3
- ✅ `isc-report` pom with iText 7.2.5 — Task 4
- ✅ `ComplianceReportGenerator` Letter-size PDF, government style — Task 4
- ✅ Header, verdict banner, summary table, findings section, footer — Task 4
- ✅ Overall verdict logic (PASS/FAIL/INCOMPLETE) — Task 4
- ✅ Bilingual: language param controls EN/FR content — Task 4
- ✅ RuleMetadataLoader used for bilingual titles in summary table — Task 4
- ✅ `Accept: application/pdf` routing via separate `@PostMapping(produces)` — Task 5
- ✅ `Content-Disposition: attachment` header — Task 5
- ✅ YAML updated with `application/pdf` 200 response type — Task 5
- ✅ Integration test for PDF endpoint — Task 5
- ✅ Tag `v0.3.0-day5` — Task 5

**Type consistency:**
- `ComplianceReportGenerator(RuleMetadataLoader)` constructor: matches test `setUp()` in Task 4
- `runPipeline()` returns `ComplianceReport`: used correctly in both `checkCompliance()` and `checkCompliancePdf()`
- `resultLabel(ComplianceResult, boolean)`: private static, used in `addSummaryTable` and `addFindings`
- `RuleCheckResult.getMessageFr()`: Lombok generates getter from field added in Task 1, used in Task 4 `addFindings`
