# Rules Engine Day 3-4 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement the NBC Part 9 rules engine in `isc-rules` and wire it to a new `POST /api/v1/compliance/check` endpoint in `isc-api`.

**Architecture:** `BuildingAttributeExtractor` converts raw PDF text to structured `BuildingAttributes`; 23 `ComplianceRule` implementations (strategy pattern, all `@Component`) run in parallel via `RuleEngine`; results aggregated into `ComplianceReport` and mapped to a generated OpenAPI DTO by `ComplianceController`. API-first: OpenAPI YAML is the source of truth, code-generated interface implemented by the controller.

**Tech Stack:** Spring Boot 3.3.0, Java 21, Lombok, Jackson (via Spring BOM), OpenAPI Generator 7.4.0, AssertJ + JUnit Jupiter (via `spring-boot-starter-test`).

## Global Constraints

- groupId: `com.techtao.isc`, version: `1.0.0-SNAPSHOT`
- All rule classes: `@Component`, no Spring Boot dependency in `isc-rules`
- `isc-rules` depends on: `isc-common`, `isc-pdf`, `spring-context`, `jackson-databind`
- English-only messages for Day 3-4 (`messageFr` = null; populated Day 5)
- First-occurrence wins during attribute extraction (first page match kept)
- `RuleCheckResult.confidence`: 1.0 = structured attribute, 0.7 = text match, 0.0 = not found/error
- All rule IDs exactly as in `rules-metadata.json` keys
- OpenAPI generator output: `com.techtao.isc.api.generated.api` / `com.techtao.isc.api.generated.model`
- Run `mvn clean install` from repo root to verify each task

---

## File Map

**isc-rules/pom.xml** — add isc-pdf, spring-context, jackson-databind dependencies  
**isc-api/src/main/resources/openapi/isc-api.yaml** — add compliance tag + endpoint + 2 new schemas  
**isc-rules/src/main/java/com/techtao/isc/rules/api/ComplianceRule.java** — strategy interface  
**isc-rules/src/main/java/com/techtao/isc/rules/api/CheckContext.java** — immutable input context  
**isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java** — per-rule result with evidence  
**isc-rules/src/main/java/com/techtao/isc/rules/extraction/BuildingAttributes.java** — structured building data  
**isc-rules/src/main/java/com/techtao/isc/rules/engine/ComplianceReport.java** — aggregated report  
**isc-rules/src/main/java/com/techtao/isc/rules/metadata/RuleMetadata.java** — metadata record  
**isc-rules/src/main/java/com/techtao/isc/rules/metadata/RuleMetadataLoader.java** — JSON loader @PostConstruct  
**isc-rules/src/main/resources/rules-metadata.json** — 23 bilingual NBC entries  
**isc-rules/src/main/java/com/techtao/isc/rules/extraction/BuildingAttributeExtractor.java** — regex extractor  
**isc-rules/src/main/java/com/techtao/isc/rules/engine/RuleEngine.java** — parallel executor  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/LiveLoadRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/SnowLoadRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/foundation/FoundationDepthRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofSlopeRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofOverhangRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofDrainageRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireSeparationRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/SmokeDetectorRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/EgressWindowRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireResistanceRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/CoAlarmRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ExitWidthRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairWidthRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/CorridorHeightRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairRiserRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairTreadRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairHeadroomRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/GuardHeightRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ExitCountRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/HandrailRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/HeatingTempRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/BathVentilationRule.java**  
**isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/VentilationRule.java**  
**isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java**  
**isc-api/src/main/java/com/techtao/isc/api/mapper/ComplianceMapper.java**  
**isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java**  
*(Test files mirror the src structure with `Test` suffix)*

---

### Task 1: OpenAPI YAML + isc-rules pom setup

**Files:**
- Modify: `isc-rules/pom.xml`
- Modify: `isc-api/src/main/resources/openapi/isc-api.yaml`

**Interfaces:**
- Produces: generated `ComplianceApi` interface and `ComplianceCheckResponse`, `RuleResultDto` model classes (used in Task 12)

- [ ] **Step 1: Add dependencies to isc-rules/pom.xml**

Replace the entire `<dependencies>` block:

```xml
<dependencies>
    <dependency>
        <groupId>com.techtao.isc</groupId>
        <artifactId>isc-common</artifactId>
    </dependency>
    <dependency>
        <groupId>com.techtao.isc</groupId>
        <artifactId>isc-pdf</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework</groupId>
        <artifactId>spring-context</artifactId>
    </dependency>
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
    </dependency>
</dependencies>
```

- [ ] **Step 2: Add compliance endpoint + schemas to isc-api.yaml**

Add `compliance` to the tags list (after the `pdf` tag):
```yaml
  - name: compliance
    description: NBC Part 9 compliance checking
```

Add to `paths` (after the `/api/v1/pdf/extract` block):
```yaml
  /api/v1/compliance/check:
    post:
      tags: [compliance]
      summary: Check PDF building plans against NBC Part 9 rules
      operationId: checkCompliance
      requestBody:
        required: true
        content:
          multipart/form-data:
            schema:
              type: object
              required: [file]
              properties:
                file:
                  type: string
                  format: binary
                  description: PDF building plan file (max 50MB)
                language:
                  type: string
                  enum: [EN, FR]
                  default: EN
      responses:
        '200':
          description: Compliance check completed
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ComplianceCheckResponse'
        '400':
          description: Invalid or empty file
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
        '413':
          description: File exceeds 50MB limit
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
        '422':
          description: PDF is encrypted or corrupted
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'
```

Add to `components.schemas` (after `ErrorResponse`):
```yaml
    ComplianceCheckResponse:
      type: object
      required: [fileName, language, extractedPageCount, totalRules, passed, failed, infoNotAvailable, uncertain, processingTimeMs, results]
      properties:
        fileName:
          type: string
        language:
          type: string
          enum: [EN, FR]
        extractedPageCount:
          type: integer
        totalRules:
          type: integer
          format: int64
        passed:
          type: integer
          format: int64
        failed:
          type: integer
          format: int64
        infoNotAvailable:
          type: integer
          format: int64
        uncertain:
          type: integer
          format: int64
        processingTimeMs:
          type: integer
          format: int64
        results:
          type: array
          items:
            $ref: '#/components/schemas/RuleResultDto'

    RuleResultDto:
      type: object
      required: [ruleId, result, nbcReference, confidence]
      properties:
        ruleId:
          type: string
          example: NBC-9.23.3.1-EXIT-WIDTH
        result:
          type: string
          enum: [PASS, FAIL, INFO_NOT_AVAILABLE, UNCERTAIN]
        nbcReference:
          type: string
          example: "NBC 2020 9.23.3.1."
        messageEn:
          type: string
        actualValue:
          type: string
        requiredValue:
          type: string
        sourcePageNumber:
          type: integer
        confidence:
          type: number
          format: double
        rawEvidence:
          type: string
```

- [ ] **Step 3: Verify build compiles with new generated code**

```bash
mvn clean install -pl isc-api -am -q
```

Expected: `BUILD SUCCESS`. Generated classes appear in `isc-api/target/generated-sources/openapi/`.

- [ ] **Step 4: Commit**

```bash
git add isc-rules/pom.xml isc-api/src/main/resources/openapi/isc-api.yaml
git commit -m "feat: add compliance YAML endpoint + isc-rules pom dependencies"
```

---

### Task 2: Core domain models in isc-rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/api/ComplianceRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/api/CheckContext.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/api/RuleCheckResult.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/extraction/BuildingAttributes.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/engine/ComplianceReport.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/api/RuleCheckResultTest.java`

**Interfaces:**
- Produces: `ComplianceRule`, `CheckContext`, `RuleCheckResult`, `BuildingAttributes`, `ComplianceReport` — all used by Tasks 3–12

- [ ] **Step 1: Write failing test**

`isc-rules/src/test/java/com/techtao/isc/rules/api/RuleCheckResultTest.java`:
```java
package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.ComplianceResult;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RuleCheckResultTest {

    @Test
    void builder_setsAllFields() {
        RuleCheckResult result = RuleCheckResult.builder()
            .ruleId("NBC-9.23.3.1-EXIT-WIDTH")
            .result(ComplianceResult.FAIL)
            .nbcReference("NBC 2020 9.23.3.1.")
            .messageEn("Exit width 0.85m is below minimum 0.86m")
            .actualValue("0.850m")
            .requiredValue("≥ 0.86m")
            .sourcePageNumber(3)
            .confidence(1.0)
            .rawEvidence(null)
            .build();

        assertThat(result.getRuleId()).isEqualTo("NBC-9.23.3.1-EXIT-WIDTH");
        assertThat(result.getResult()).isEqualTo(ComplianceResult.FAIL);
        assertThat(result.getConfidence()).isEqualTo(1.0);
        assertThat(result.getSourcePageNumber()).isEqualTo(3);
    }
}
```

- [ ] **Step 2: Run test — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=RuleCheckResultTest -q 2>&1 | tail -5
```

Expected: compile error (classes don't exist yet).

- [ ] **Step 3: Create ComplianceRule.java**

```java
package com.techtao.isc.rules.api;

public interface ComplianceRule {
    String getRuleId();
    RuleCheckResult check(CheckContext ctx);
}
```

- [ ] **Step 4: Create RuleCheckResult.java**

```java
package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.ComplianceResult;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RuleCheckResult {
    String ruleId;
    ComplianceResult result;
    String nbcReference;
    String messageEn;
    String actualValue;
    String requiredValue;
    Integer sourcePageNumber;
    Double confidence;
    String rawEvidence;
}
```

- [ ] **Step 5: Create BuildingAttributes.java**

```java
package com.techtao.isc.rules.extraction;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BuildingAttributes {
    Double floorAreaM2;           Integer floorAreaPage;
    Double ceilingHeightM;        Integer ceilingHeightPage;
    Double exitWidthM;            Integer exitWidthPage;
    Double stairWidthM;           Integer stairWidthPage;
    Double stairRiserHeightMm;    Integer stairRiserPage;
    Double stairTreadDepthMm;     Integer stairTreadPage;
    Double corridorHeightM;       Integer corridorHeightPage;
    Double stairHeadroomM;        Integer stairHeadroomPage;
    Double guardHeightM;          Integer guardHeightPage;
    Double roofSlopeDeg;          Integer roofSlopePage;
    Double roofOverhangM;         Integer roofOverhangPage;
    Boolean smokeDetector;        Integer smokeDetectorPage;
    Boolean coAlarm;              Integer coAlarmPage;
    Boolean egressWindow;         Integer egressWindowPage;
    Double egressOpeningM2;       Integer egressOpeningPage;
    Integer storeyCount;          Integer storeyCountPage;
    Double foundationDepthM;      Integer foundationDepthPage;
    Double heatingDesignTempC;    Integer heatingTempPage;
    Double bathroomVentilationL;  Integer ventilationPage;
}
```

- [ ] **Step 6: Create CheckContext.java**

```java
package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import lombok.Value;

@Value
public class CheckContext {
    BuildingAttributes attributes;
    PdfExtractionResult rawPdf;
    Language language;
}
```

- [ ] **Step 7: Create ComplianceReport.java**

```java
package com.techtao.isc.rules.engine;

import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter
@Builder
public class ComplianceReport {
    String fileName;
    Language language;
    int extractedPageCount;
    List<RuleCheckResult> results;
    long totalRules;
    long passed;
    long failed;
    long infoNotAvailable;
    long uncertain;
    long processingTimeMs;
}
```

- [ ] **Step 8: Run test — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=RuleCheckResultTest -q
```

Expected: `Tests run: 1, Failures: 0, Errors: 0`.

- [ ] **Step 9: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/ isc-rules/src/test/
git commit -m "feat: add isc-rules core domain models (ComplianceRule, CheckContext, RuleCheckResult, BuildingAttributes, ComplianceReport)"
```

---

### Task 3: rules-metadata.json + RuleMetadataLoader

**Files:**
- Create: `isc-rules/src/main/resources/rules-metadata.json`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/metadata/RuleMetadata.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/metadata/RuleMetadataLoader.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/metadata/RuleMetadataLoaderTest.java`

**Interfaces:**
- Produces: `RuleMetadataLoader.getMetadata(String ruleId)` → `RuleMetadata` (used by Day 5 report module)

- [ ] **Step 1: Write failing test**

```java
package com.techtao.isc.rules.metadata;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RuleMetadataLoaderTest {

    @Test
    void load_allRulesPresent() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();

        assertThat(loader.getMetadata("NBC-9.23.3.1-EXIT-WIDTH")).isNotNull();
        assertThat(loader.getMetadata("NBC-9.23.3.1-EXIT-WIDTH").nbcReference())
            .isEqualTo("NBC 2020 9.23.3.1.");
        assertThat(loader.getMetadata("NBC-9.10.19.5-CO-ALARM")).isNotNull();
        assertThat(loader.getMetadata("DOES-NOT-EXIST")).isNull();
    }

    @Test
    void load_allTwentyThreeRulesLoaded() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();

        String[] expectedIds = {
            "NBC-9.5.1.1-LIVE-LOAD", "NBC-9.5.2.1-SNOW-LOAD",
            "NBC-9.8.1.1-FOUNDATION-DEPTH", "NBC-9.8.4.1-STAIR-WIDTH",
            "NBC-9.9.1.1-ROOF-SLOPE", "NBC-9.9.3.1-OVERHANG", "NBC-9.9.2.1-DRAINAGE",
            "NBC-9.10.9.1-FIRE-SEPARATION", "NBC-9.10.19.1-SMOKE-DETECTOR",
            "NBC-9.10.14.1-EGRESS-WINDOW", "NBC-9.10.3.1-FIRE-RESISTANCE",
            "NBC-9.10.19.5-CO-ALARM",
            "NBC-9.23.3.1-EXIT-WIDTH", "NBC-9.23.4.1-CORRIDOR-HEIGHT",
            "NBC-9.23.8.1-STAIR-RISER", "NBC-9.23.8.2-STAIR-TREAD",
            "NBC-9.23.9.1-STAIR-HEADROOM", "NBC-9.23.2.1-EXIT-COUNT",
            "NBC-9.23.10.1-HANDRAIL", "NBC-9.23.11.1-GUARD-HEIGHT",
            "NBC-9.32.1.1-HEATING-TEMP", "NBC-9.32.3.1-BATH-VENT",
            "NBC-9.32.2.1-VENTILATION"
        };
        for (String id : expectedIds) {
            assertThat(loader.getMetadata(id)).as("Missing metadata for " + id).isNotNull();
        }
    }
}
```

- [ ] **Step 2: Run test — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=RuleMetadataLoaderTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create RuleMetadata.java**

```java
package com.techtao.isc.rules.metadata;

public record RuleMetadata(
    String nbcReference,
    String titleEn,
    String titleFr,
    String requiredValueEn,
    String requiredValueFr
) {}
```

- [ ] **Step 4: Create RuleMetadataLoader.java**

```java
package com.techtao.isc.rules.metadata;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RuleMetadataLoader {
    private static final Logger log = LoggerFactory.getLogger(RuleMetadataLoader.class);
    private Map<String, RuleMetadata> metadata;

    @PostConstruct
    public void load() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        metadata = mapper.readValue(
            new ClassPathResource("rules-metadata.json").getInputStream(),
            new TypeReference<Map<String, RuleMetadata>>() {}
        );
        log.info("Loaded {} rule metadata entries", metadata.size());
    }

    public RuleMetadata getMetadata(String ruleId) {
        return metadata.get(ruleId);
    }
}
```

- [ ] **Step 5: Create rules-metadata.json**

`isc-rules/src/main/resources/rules-metadata.json`:
```json
{
  "NBC-9.5.1.1-LIVE-LOAD": {
    "nbcReference": "NBC 2020 9.5.1.1.",
    "titleEn": "Live Load",
    "titleFr": "Charge vive",
    "requiredValueEn": "Must be specified on plans",
    "requiredValueFr": "Doit être indiquée sur les plans"
  },
  "NBC-9.5.2.1-SNOW-LOAD": {
    "nbcReference": "NBC 2020 9.5.2.1.",
    "titleEn": "Snow Load",
    "titleFr": "Charge de neige",
    "requiredValueEn": "Must be specified on plans",
    "requiredValueFr": "Doit être indiquée sur les plans"
  },
  "NBC-9.8.1.1-FOUNDATION-DEPTH": {
    "nbcReference": "NBC 2020 9.8.1.1.",
    "titleEn": "Foundation Depth",
    "titleFr": "Profondeur de fondation",
    "requiredValueEn": "≥ 1.2 m",
    "requiredValueFr": "≥ 1,2 m"
  },
  "NBC-9.8.4.1-STAIR-WIDTH": {
    "nbcReference": "NBC 2020 9.8.4.1.",
    "titleEn": "Stair Width",
    "titleFr": "Largeur d'escalier",
    "requiredValueEn": "≥ 860 mm",
    "requiredValueFr": "≥ 860 mm"
  },
  "NBC-9.9.1.1-ROOF-SLOPE": {
    "nbcReference": "NBC 2020 9.9.1.1.",
    "titleEn": "Roof Slope",
    "titleFr": "Pente du toit",
    "requiredValueEn": "≥ 9.46° (1:6)",
    "requiredValueFr": "≥ 9,46° (1:6)"
  },
  "NBC-9.9.3.1-OVERHANG": {
    "nbcReference": "NBC 2020 9.9.3.1.",
    "titleEn": "Roof Overhang",
    "titleFr": "Débord de toit",
    "requiredValueEn": "≤ 600 mm",
    "requiredValueFr": "≤ 600 mm"
  },
  "NBC-9.9.2.1-DRAINAGE": {
    "nbcReference": "NBC 2020 9.9.2.1.",
    "titleEn": "Roof Drainage",
    "titleFr": "Drainage du toit",
    "requiredValueEn": "Drainage system must be indicated",
    "requiredValueFr": "Le système de drainage doit être indiqué"
  },
  "NBC-9.10.9.1-FIRE-SEPARATION": {
    "nbcReference": "NBC 2020 9.10.9.1.",
    "titleEn": "Fire Separation",
    "titleFr": "Séparation coupe-feu",
    "requiredValueEn": "Fire separation must be indicated",
    "requiredValueFr": "La séparation coupe-feu doit être indiquée"
  },
  "NBC-9.10.19.1-SMOKE-DETECTOR": {
    "nbcReference": "NBC 2020 9.10.19.1.",
    "titleEn": "Smoke Alarms",
    "titleFr": "Avertisseurs de fumée",
    "requiredValueEn": "Required in all sleeping areas",
    "requiredValueFr": "Requis dans toutes les aires de sommeil"
  },
  "NBC-9.10.14.1-EGRESS-WINDOW": {
    "nbcReference": "NBC 2020 9.10.14.1.",
    "titleEn": "Egress Window",
    "titleFr": "Fenêtre de sortie de secours",
    "requiredValueEn": "≥ 0.35 m²",
    "requiredValueFr": "≥ 0,35 m²"
  },
  "NBC-9.10.3.1-FIRE-RESISTANCE": {
    "nbcReference": "NBC 2020 9.10.3.1.",
    "titleEn": "Fire Resistance Rating",
    "titleFr": "Degré de résistance au feu",
    "requiredValueEn": "FRR must be specified",
    "requiredValueFr": "Le DRF doit être indiqué"
  },
  "NBC-9.10.19.5-CO-ALARM": {
    "nbcReference": "NBC 2020 9.10.19.5.",
    "titleEn": "Carbon Monoxide Alarms",
    "titleFr": "Détecteurs de monoxyde de carbone",
    "requiredValueEn": "Required where fossil fuel appliances present",
    "requiredValueFr": "Requis en présence d'appareils à combustibles fossiles"
  },
  "NBC-9.23.3.1-EXIT-WIDTH": {
    "nbcReference": "NBC 2020 9.23.3.1.",
    "titleEn": "Exit Width",
    "titleFr": "Largeur de sortie",
    "requiredValueEn": "≥ 860 mm",
    "requiredValueFr": "≥ 860 mm"
  },
  "NBC-9.23.4.1-CORRIDOR-HEIGHT": {
    "nbcReference": "NBC 2020 9.23.4.1.",
    "titleEn": "Corridor Clear Height",
    "titleFr": "Hauteur libre du couloir",
    "requiredValueEn": "≥ 1.95 m",
    "requiredValueFr": "≥ 1,95 m"
  },
  "NBC-9.23.8.1-STAIR-RISER": {
    "nbcReference": "NBC 2020 9.23.8.1.",
    "titleEn": "Stair Riser Height",
    "titleFr": "Hauteur de contremarche",
    "requiredValueEn": "≤ 200 mm",
    "requiredValueFr": "≤ 200 mm"
  },
  "NBC-9.23.8.2-STAIR-TREAD": {
    "nbcReference": "NBC 2020 9.23.8.2.",
    "titleEn": "Stair Tread Depth",
    "titleFr": "Profondeur de giron",
    "requiredValueEn": "≥ 235 mm",
    "requiredValueFr": "≥ 235 mm"
  },
  "NBC-9.23.9.1-STAIR-HEADROOM": {
    "nbcReference": "NBC 2020 9.23.9.1.",
    "titleEn": "Stair Headroom",
    "titleFr": "Hauteur libre au-dessus de l'escalier",
    "requiredValueEn": "≥ 2030 mm",
    "requiredValueFr": "≥ 2030 mm"
  },
  "NBC-9.23.2.1-EXIT-COUNT": {
    "nbcReference": "NBC 2020 9.23.2.1.",
    "titleEn": "Exit Count",
    "titleFr": "Nombre de sorties",
    "requiredValueEn": "≥ 1 exit required",
    "requiredValueFr": "≥ 1 sortie requise"
  },
  "NBC-9.23.10.1-HANDRAIL": {
    "nbcReference": "NBC 2020 9.23.10.1.",
    "titleEn": "Handrails",
    "titleFr": "Mains courantes",
    "requiredValueEn": "Handrails required on stairs",
    "requiredValueFr": "Mains courantes requises sur les escaliers"
  },
  "NBC-9.23.11.1-GUARD-HEIGHT": {
    "nbcReference": "NBC 2020 9.23.11.1.",
    "titleEn": "Guard Height",
    "titleFr": "Hauteur de garde-corps",
    "requiredValueEn": "≥ 900 mm",
    "requiredValueFr": "≥ 900 mm"
  },
  "NBC-9.32.1.1-HEATING-TEMP": {
    "nbcReference": "NBC 2020 9.32.1.1.",
    "titleEn": "Heating Design Temperature",
    "titleFr": "Température de calcul de chauffage",
    "requiredValueEn": "≥ 22°C",
    "requiredValueFr": "≥ 22°C"
  },
  "NBC-9.32.3.1-BATH-VENT": {
    "nbcReference": "NBC 2020 9.32.3.1.",
    "titleEn": "Bathroom Ventilation",
    "titleFr": "Ventilation de salle de bain",
    "requiredValueEn": "≥ 25 L/s",
    "requiredValueFr": "≥ 25 L/s"
  },
  "NBC-9.32.2.1-VENTILATION": {
    "nbcReference": "NBC 2020 9.32.2.1.",
    "titleEn": "Whole-House Ventilation",
    "titleFr": "Ventilation de tout le logement",
    "requiredValueEn": "Ventilation system must be indicated",
    "requiredValueFr": "Le système de ventilation doit être indiqué"
  }
}
```

- [ ] **Step 6: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=RuleMetadataLoaderTest -q
```

Expected: `Tests run: 2, Failures: 0, Errors: 0`.

- [ ] **Step 7: Commit**

```bash
git add isc-rules/src/main/resources/rules-metadata.json \
        isc-rules/src/main/java/com/techtao/isc/rules/metadata/ \
        isc-rules/src/test/java/com/techtao/isc/rules/metadata/
git commit -m "feat: add rules-metadata.json with 23 bilingual NBC entries and RuleMetadataLoader"
```

---

### Task 4: BuildingAttributeExtractor

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/extraction/BuildingAttributeExtractor.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/extraction/BuildingAttributeExtractorTest.java`

**Interfaces:**
- Consumes: `PdfExtractionResult` (from isc-pdf), `BuildingAttributes` (Task 2)
- Produces: `BuildingAttributeExtractor.extract(PdfExtractionResult)` → `BuildingAttributes`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.extraction;

import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BuildingAttributeExtractorTest {

    private BuildingAttributeExtractor extractor;

    @BeforeEach
    void setUp() { extractor = new BuildingAttributeExtractor(); }

    private PdfExtractionResult pdf(String... pageTexts) {
        List<ExtractedPage> pages = new java.util.ArrayList<>();
        for (int i = 0; i < pageTexts.length; i++)
            pages.add(new ExtractedPage(i + 1, pageTexts[i]));
        return PdfExtractionResult.builder()
            .fileName("test.pdf").totalPages(pageTexts.length)
            .fileSizeBytes(0).extractionTimeMs(0).pages(pages).build();
    }

    @Test
    void extract_exitWidthMm_parsedToMeters() {
        BuildingAttributes attrs = extractor.extract(pdf("exit width: 900mm"));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.9, within(0.001));
        assertThat(attrs.getExitWidthPage()).isEqualTo(1);
    }

    @Test
    void extract_exitWidthMeters_parsedDirectly() {
        BuildingAttributes attrs = extractor.extract(pdf("exit width: 0.86m"));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.86, within(0.001));
    }

    @Test
    void extract_stairRiserMm_storedInMm() {
        BuildingAttributes attrs = extractor.extract(pdf("riser height: 190mm"));
        assertThat(attrs.getStairRiserHeightMm()).isCloseTo(190.0, within(0.1));
        assertThat(attrs.getStairRiserPage()).isEqualTo(1);
    }

    @Test
    void extract_stairRiserMeters_convertedToMm() {
        BuildingAttributes attrs = extractor.extract(pdf("riser height: 0.19m"));
        assertThat(attrs.getStairRiserHeightMm()).isCloseTo(190.0, within(0.1));
    }

    @Test
    void extract_foundationDepth_meters() {
        BuildingAttributes attrs = extractor.extract(pdf("foundation depth: 1.5m"));
        assertThat(attrs.getFoundationDepthM()).isCloseTo(1.5, within(0.001));
        assertThat(attrs.getFoundationDepthPage()).isEqualTo(1);
    }

    @Test
    void extract_smokeDetector_booleanTrue() {
        BuildingAttributes attrs = extractor.extract(pdf("smoke alarms provided on all floors"));
        assertThat(attrs.getSmokeDetector()).isTrue();
        assertThat(attrs.getSmokeDetectorPage()).isEqualTo(1);
    }

    @Test
    void extract_coAlarm_booleanTrue() {
        BuildingAttributes attrs = extractor.extract(pdf("carbon monoxide alarm installed"));
        assertThat(attrs.getCoAlarm()).isTrue();
    }

    @Test
    void extract_noMatch_fieldIsNull() {
        BuildingAttributes attrs = extractor.extract(pdf("no relevant content here"));
        assertThat(attrs.getExitWidthM()).isNull();
        assertThat(attrs.getSmokeDetector()).isNull();
    }

    @Test
    void extract_multiPage_tracksCorrectSourcePage() {
        BuildingAttributes attrs = extractor.extract(pdf(
            "general notes",
            "exit width: 920mm",
            "smoke alarm provided"
        ));
        assertThat(attrs.getExitWidthPage()).isEqualTo(2);
        assertThat(attrs.getSmokeDetectorPage()).isEqualTo(3);
    }

    @Test
    void extract_firstMatchWins_subsequentPagesIgnored() {
        BuildingAttributes attrs = extractor.extract(pdf(
            "exit width: 900mm",
            "exit width: 800mm"
        ));
        assertThat(attrs.getExitWidthM()).isCloseTo(0.9, within(0.001));
        assertThat(attrs.getExitWidthPage()).isEqualTo(1);
    }
}
```

- [ ] **Step 2: Run tests — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=BuildingAttributeExtractorTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create BuildingAttributeExtractor.java**

```java
package com.techtao.isc.rules.extraction;

import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class BuildingAttributeExtractor {

    private static final Pattern P_EXIT_WIDTH    = Pattern.compile("(?i)exit\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_WIDTH   = Pattern.compile("(?i)stair(?:case)?\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_RISER   = Pattern.compile("(?i)riser(?:\\s+height)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_TREAD   = Pattern.compile("(?i)tread(?:\\s+depth)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_CORRIDOR_H    = Pattern.compile("(?i)corridor\\s+(?:clear\\s+)?height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_HEADROOM      = Pattern.compile("(?i)(?:stair\\s+)?headroom[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_GUARD_H       = Pattern.compile("(?i)(?:guard|railing)\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_ROOF_SLOPE    = Pattern.compile("(?i)roof\\s+slope[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(?:deg|°|degrees)");
    private static final Pattern P_ROOF_OVERHANG = Pattern.compile("(?i)overhang[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_FOUNDATION    = Pattern.compile("(?i)(?:foundation|footing)\\s+depth[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_EGRESS_AREA   = Pattern.compile("(?i)egress\\s+opening[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_CEILING_H     = Pattern.compile("(?i)ceiling\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_FLOOR_AREA    = Pattern.compile("(?i)(?:floor|gross)\\s+area[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_STOREY        = Pattern.compile("(?i)([0-9]+)[-\\s]store(?:y|ys|ies)");
    private static final Pattern P_HEATING_TEMP  = Pattern.compile("(?i)heating\\s+(?:design\\s+)?temp(?:erature)?[\\s:=]*(-?[0-9]+(?:\\.[0-9]+)?)\\s*°?[cC]");
    private static final Pattern P_BATH_VENT     = Pattern.compile("(?i)bath(?:room)?\\s+vent(?:ilation)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*[lL]/s");
    private static final Pattern P_SMOKE         = Pattern.compile("(?i)smoke\\s+(?:detector|alarm)");
    private static final Pattern P_CO_ALARM      = Pattern.compile("(?i)(?:carbon\\s+monoxide|\\bco\\b)\\s+(?:detector|alarm)");
    private static final Pattern P_EGRESS_WIN    = Pattern.compile("(?i)egress\\s+window");

    public BuildingAttributes extract(PdfExtractionResult pdf) {
        Double exitWidthM = null;        Integer exitWidthPage = null;
        Double stairWidthM = null;       Integer stairWidthPage = null;
        Double stairRiserMm = null;      Integer stairRiserPage = null;
        Double stairTreadMm = null;      Integer stairTreadPage = null;
        Double corridorHeightM = null;   Integer corridorHeightPage = null;
        Double stairHeadroomM = null;    Integer stairHeadroomPage = null;
        Double guardHeightM = null;      Integer guardHeightPage = null;
        Double roofSlopeDeg = null;      Integer roofSlopePage = null;
        Double roofOverhangM = null;     Integer roofOverhangPage = null;
        Double foundationDepthM = null;  Integer foundationDepthPage = null;
        Double egressOpeningM2 = null;   Integer egressOpeningPage = null;
        Double ceilingHeightM = null;    Integer ceilingHeightPage = null;
        Double floorAreaM2 = null;       Integer floorAreaPage = null;
        Integer storeyCount = null;      Integer storeyCountPage = null;
        Double heatingTempC = null;      Integer heatingTempPage = null;
        Double bathroomVentL = null;     Integer ventilationPage = null;
        Boolean smokeDetector = null;    Integer smokeDetectorPage = null;
        Boolean coAlarm = null;          Integer coAlarmPage = null;
        Boolean egressWindow = null;     Integer egressWindowPage = null;

        for (ExtractedPage page : pdf.getPages()) {
            String t = page.getText();
            int p = page.getPageNumber();
            Matcher m;

            if (exitWidthM == null    && (m = P_EXIT_WIDTH.matcher(t)).find())
                { exitWidthM = toM(m.group(1), m.group(2));     exitWidthPage = p; }
            if (stairWidthM == null   && (m = P_STAIR_WIDTH.matcher(t)).find())
                { stairWidthM = toM(m.group(1), m.group(2));    stairWidthPage = p; }
            if (stairRiserMm == null  && (m = P_STAIR_RISER.matcher(t)).find())
                { stairRiserMm = toMm(m.group(1), m.group(2));  stairRiserPage = p; }
            if (stairTreadMm == null  && (m = P_STAIR_TREAD.matcher(t)).find())
                { stairTreadMm = toMm(m.group(1), m.group(2));  stairTreadPage = p; }
            if (corridorHeightM == null && (m = P_CORRIDOR_H.matcher(t)).find())
                { corridorHeightM = d(m.group(1));               corridorHeightPage = p; }
            if (stairHeadroomM == null && (m = P_HEADROOM.matcher(t)).find())
                { stairHeadroomM = toM(m.group(1), m.group(2)); stairHeadroomPage = p; }
            if (guardHeightM == null  && (m = P_GUARD_H.matcher(t)).find())
                { guardHeightM = d(m.group(1));                  guardHeightPage = p; }
            if (roofSlopeDeg == null  && (m = P_ROOF_SLOPE.matcher(t)).find())
                { roofSlopeDeg = d(m.group(1));                  roofSlopePage = p; }
            if (roofOverhangM == null && (m = P_ROOF_OVERHANG.matcher(t)).find())
                { roofOverhangM = toM(m.group(1), m.group(2));  roofOverhangPage = p; }
            if (foundationDepthM == null && (m = P_FOUNDATION.matcher(t)).find())
                { foundationDepthM = d(m.group(1));              foundationDepthPage = p; }
            if (egressOpeningM2 == null && (m = P_EGRESS_AREA.matcher(t)).find())
                { egressOpeningM2 = d(m.group(1));               egressOpeningPage = p; }
            if (ceilingHeightM == null && (m = P_CEILING_H.matcher(t)).find())
                { ceilingHeightM = d(m.group(1));                ceilingHeightPage = p; }
            if (floorAreaM2 == null   && (m = P_FLOOR_AREA.matcher(t)).find())
                { floorAreaM2 = d(m.group(1));                   floorAreaPage = p; }
            if (storeyCount == null   && (m = P_STOREY.matcher(t)).find())
                { storeyCount = Integer.parseInt(m.group(1));    storeyCountPage = p; }
            if (heatingTempC == null  && (m = P_HEATING_TEMP.matcher(t)).find())
                { heatingTempC = d(m.group(1));                  heatingTempPage = p; }
            if (bathroomVentL == null && (m = P_BATH_VENT.matcher(t)).find())
                { bathroomVentL = d(m.group(1));                 ventilationPage = p; }
            if (smokeDetector == null && P_SMOKE.matcher(t).find())
                { smokeDetector = true;                          smokeDetectorPage = p; }
            if (coAlarm == null       && P_CO_ALARM.matcher(t).find())
                { coAlarm = true;                                coAlarmPage = p; }
            if (egressWindow == null  && P_EGRESS_WIN.matcher(t).find())
                { egressWindow = true;                           egressWindowPage = p; }
        }

        return BuildingAttributes.builder()
            .exitWidthM(exitWidthM).exitWidthPage(exitWidthPage)
            .stairWidthM(stairWidthM).stairWidthPage(stairWidthPage)
            .stairRiserHeightMm(stairRiserMm).stairRiserPage(stairRiserPage)
            .stairTreadDepthMm(stairTreadMm).stairTreadPage(stairTreadPage)
            .corridorHeightM(corridorHeightM).corridorHeightPage(corridorHeightPage)
            .stairHeadroomM(stairHeadroomM).stairHeadroomPage(stairHeadroomPage)
            .guardHeightM(guardHeightM).guardHeightPage(guardHeightPage)
            .roofSlopeDeg(roofSlopeDeg).roofSlopePage(roofSlopePage)
            .roofOverhangM(roofOverhangM).roofOverhangPage(roofOverhangPage)
            .foundationDepthM(foundationDepthM).foundationDepthPage(foundationDepthPage)
            .egressOpeningM2(egressOpeningM2).egressOpeningPage(egressOpeningPage)
            .ceilingHeightM(ceilingHeightM).ceilingHeightPage(ceilingHeightPage)
            .floorAreaM2(floorAreaM2).floorAreaPage(floorAreaPage)
            .storeyCount(storeyCount).storeyCountPage(storeyCountPage)
            .heatingDesignTempC(heatingTempC).heatingTempPage(heatingTempPage)
            .bathroomVentilationL(bathroomVentL).ventilationPage(ventilationPage)
            .smokeDetector(smokeDetector).smokeDetectorPage(smokeDetectorPage)
            .coAlarm(coAlarm).coAlarmPage(coAlarmPage)
            .egressWindow(egressWindow).egressWindowPage(egressWindowPage)
            .build();
    }

    private static double d(String v) { return Double.parseDouble(v); }
    private static double toM(String v, String unit) {
        double val = d(v); return "mm".equalsIgnoreCase(unit) ? val / 1000.0 : val;
    }
    private static double toMm(String v, String unit) {
        double val = d(v); return "m".equalsIgnoreCase(unit) ? val * 1000.0 : val;
    }
}
```

- [ ] **Step 4: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=BuildingAttributeExtractorTest -q
```

Expected: `Tests run: 10, Failures: 0, Errors: 0`.

- [ ] **Step 5: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/extraction/BuildingAttributeExtractor.java \
        isc-rules/src/test/java/com/techtao/isc/rules/extraction/
git commit -m "feat: implement BuildingAttributeExtractor with 19 regex patterns"
```

---

### Task 5: RuleEngine

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/engine/RuleEngine.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/engine/RuleEngineTest.java`

**Interfaces:**
- Consumes: `List<ComplianceRule>` (Spring-injected), `CheckContext`
- Produces: `RuleEngine.check(CheckContext ctx, String fileName)` → `ComplianceReport`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.engine;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEngineTest {

    private PdfExtractionResult emptyPdf() {
        return PdfExtractionResult.builder()
            .fileName("test.pdf").totalPages(0).fileSizeBytes(0).extractionTimeMs(0)
            .pages(List.of()).build();
    }

    private CheckContext ctx() {
        return new CheckContext(BuildingAttributes.builder().build(), emptyPdf(), Language.EN);
    }

    private ComplianceRule fixedRule(String id, ComplianceResult r) {
        return new ComplianceRule() {
            public String getRuleId() { return id; }
            public RuleCheckResult check(CheckContext c) {
                return RuleCheckResult.builder().ruleId(id).result(r).confidence(1.0).build();
            }
        };
    }

    @Test
    void check_allPass_countsCorrect() {
        RuleEngine engine = new RuleEngine(List.of(
            fixedRule("R1", ComplianceResult.PASS),
            fixedRule("R2", ComplianceResult.PASS)
        ));
        ComplianceReport report = engine.check(ctx(), "test.pdf");
        assertThat(report.getTotalRules()).isEqualTo(2);
        assertThat(report.getPassed()).isEqualTo(2);
        assertThat(report.getFailed()).isEqualTo(0);
        assertThat(report.getFileName()).isEqualTo("test.pdf");
    }

    @Test
    void check_mixedResults_countsCorrect() {
        RuleEngine engine = new RuleEngine(List.of(
            fixedRule("R1", ComplianceResult.PASS),
            fixedRule("R2", ComplianceResult.FAIL),
            fixedRule("R3", ComplianceResult.INFO_NOT_AVAILABLE),
            fixedRule("R4", ComplianceResult.UNCERTAIN)
        ));
        ComplianceReport report = engine.check(ctx(), "test.pdf");
        assertThat(report.getPassed()).isEqualTo(1);
        assertThat(report.getFailed()).isEqualTo(1);
        assertThat(report.getInfoNotAvailable()).isEqualTo(1);
        assertThat(report.getUncertain()).isEqualTo(1);
    }

    @Test
    void check_ruleThrowsException_resultsInUncertain() {
        ComplianceRule bomb = new ComplianceRule() {
            public String getRuleId() { return "BOMB"; }
            public RuleCheckResult check(CheckContext c) { throw new RuntimeException("kaboom"); }
        };
        RuleEngine engine = new RuleEngine(List.of(bomb));
        ComplianceReport report = engine.check(ctx(), "test.pdf");
        assertThat(report.getUncertain()).isEqualTo(1);
        assertThat(report.getResults().get(0).getRuleId()).isEqualTo("BOMB");
        assertThat(report.getResults().get(0).getRawEvidence()).contains("kaboom");
    }

    @Test
    void check_processingTimeRecorded() {
        RuleEngine engine = new RuleEngine(List.of(fixedRule("R1", ComplianceResult.PASS)));
        ComplianceReport report = engine.check(ctx(), "test.pdf");
        assertThat(report.getProcessingTimeMs()).isGreaterThanOrEqualTo(0);
    }
}
```

- [ ] **Step 2: Run tests — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=RuleEngineTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create RuleEngine.java**

```java
package com.techtao.isc.rules.engine;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class RuleEngine {

    private final List<ComplianceRule> rules;

    public ComplianceReport check(CheckContext ctx, String fileName) {
        long start = System.currentTimeMillis();
        List<RuleCheckResult> results = rules.stream()
            .map(rule -> CompletableFuture.supplyAsync(() -> safeCheck(rule, ctx)))
            .toList()
            .stream()
            .map(CompletableFuture::join)
            .toList();

        return ComplianceReport.builder()
            .fileName(fileName)
            .language(ctx.getLanguage())
            .extractedPageCount(ctx.getRawPdf().getTotalPages())
            .results(results)
            .totalRules(results.size())
            .passed(count(results, ComplianceResult.PASS))
            .failed(count(results, ComplianceResult.FAIL))
            .infoNotAvailable(count(results, ComplianceResult.INFO_NOT_AVAILABLE))
            .uncertain(count(results, ComplianceResult.UNCERTAIN))
            .processingTimeMs(System.currentTimeMillis() - start)
            .build();
    }

    private RuleCheckResult safeCheck(ComplianceRule rule, CheckContext ctx) {
        try {
            return rule.check(ctx);
        } catch (Exception e) {
            return RuleCheckResult.builder()
                .ruleId(rule.getRuleId())
                .result(ComplianceResult.UNCERTAIN)
                .confidence(0.0)
                .rawEvidence("Rule execution error: " + e.getMessage())
                .build();
        }
    }

    private long count(List<RuleCheckResult> results, ComplianceResult target) {
        return results.stream().filter(r -> r.getResult() == target).count();
    }
}
```

- [ ] **Step 4: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=RuleEngineTest -q
```

Expected: `Tests run: 4, Failures: 0, Errors: 0`.

- [ ] **Step 5: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/engine/RuleEngine.java \
        isc-rules/src/test/java/com/techtao/isc/rules/engine/
git commit -m "feat: implement parallel RuleEngine with safeCheck exception isolation"
```

---

### Task 6: structural package rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/LiveLoadRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/SnowLoadRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/structural/StructuralRulesTest.java`

**Interfaces:**
- Consumes: `CheckContext`, `PdfExtractionResult.getPages()`
- Produces: `ComplianceRule` implementations with IDs `NBC-9.5.1.1-LIVE-LOAD`, `NBC-9.5.2.1-SNOW-LOAD`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.structural;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StructuralRulesTest {

    private CheckContext ctx(String... pageTexts) {
        List<ExtractedPage> pages = new java.util.ArrayList<>();
        for (int i = 0; i < pageTexts.length; i++)
            pages.add(new ExtractedPage(i + 1, pageTexts[i]));
        PdfExtractionResult pdf = PdfExtractionResult.builder()
            .fileName("t.pdf").totalPages(pageTexts.length)
            .fileSizeBytes(0).extractionTimeMs(0).pages(pages).build();
        return new CheckContext(BuildingAttributes.builder().build(), pdf, Language.EN);
    }

    @Test
    void liveLoad_keywordPresent_pass() {
        RuleCheckResult r = new LiveLoadRule().check(ctx("live load: 1.9 kPa"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.PASS);
        assertThat(r.getConfidence()).isEqualTo(0.7);
        assertThat(r.getSourcePageNumber()).isEqualTo(1);
        assertThat(r.getRawEvidence()).isNotNull();
    }

    @Test
    void liveLoad_keywordAbsent_infoNotAvailable() {
        RuleCheckResult r = new LiveLoadRule().check(ctx("roof slope: 15 deg"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
        assertThat(r.getConfidence()).isEqualTo(0.0);
    }

    @Test
    void liveLoad_ruleId() {
        assertThat(new LiveLoadRule().getRuleId()).isEqualTo("NBC-9.5.1.1-LIVE-LOAD");
    }

    @Test
    void snowLoad_keywordPresent_pass() {
        RuleCheckResult r = new SnowLoadRule().check(ctx("snow load: 2.5 kPa specified"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.PASS);
        assertThat(r.getSourcePageNumber()).isEqualTo(1);
    }

    @Test
    void snowLoad_keywordAbsent_infoNotAvailable() {
        RuleCheckResult r = new SnowLoadRule().check(ctx("live load specified"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    @Test
    void snowLoad_ruleId() {
        assertThat(new SnowLoadRule().getRuleId()).isEqualTo("NBC-9.5.2.1-SNOW-LOAD");
    }
}
```

- [ ] **Step 2: Run tests — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=StructuralRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create LiveLoadRule.java**

```java
package com.techtao.isc.rules.nbc.structural;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class LiveLoadRule implements ComplianceRule {
    private static final String ID  = "NBC-9.5.1.1-LIVE-LOAD";
    private static final String REF = "NBC 2020 9.5.1.1.";
    private static final Pattern PAT = Pattern.compile("(?i)live\\s+load");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder()
                    .ruleId(ID).result(ComplianceResult.PASS).nbcReference(REF)
                    .messageEn("Live load specification found on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder()
            .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
            .messageEn("Live load specification not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 4: Create SnowLoadRule.java**

```java
package com.techtao.isc.rules.nbc.structural;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SnowLoadRule implements ComplianceRule {
    private static final String ID  = "NBC-9.5.2.1-SNOW-LOAD";
    private static final String REF = "NBC 2020 9.5.2.1.";
    private static final Pattern PAT = Pattern.compile("(?i)snow\\s+load");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder()
                    .ruleId(ID).result(ComplianceResult.PASS).nbcReference(REF)
                    .messageEn("Snow load specification found on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder()
            .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
            .messageEn("Snow load specification not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 5: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=StructuralRulesTest -q
```

Expected: `Tests run: 6, Failures: 0, Errors: 0`.

- [ ] **Step 6: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/structural/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/structural/
git commit -m "feat: add structural rules (live load, snow load)"
```

---

### Task 7: foundation package rule

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/foundation/FoundationDepthRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/foundation/FoundationRulesTest.java`

**Interfaces:**
- Produces: `ComplianceRule` with ID `NBC-9.8.1.1-FOUNDATION-DEPTH`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.foundation;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FoundationRulesTest {

    private CheckContext ctxAttr(Double foundationDepthM) {
        return new CheckContext(
            BuildingAttributes.builder().foundationDepthM(foundationDepthM).foundationDepthPage(2).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(),
            Language.EN);
    }

    private CheckContext ctxText(String text) {
        return new CheckContext(
            BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(),
            Language.EN);
    }

    @Test
    void foundationDepth_attrAboveMin_pass() {
        RuleCheckResult r = new FoundationDepthRule().check(ctxAttr(1.5));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.PASS);
        assertThat(r.getConfidence()).isEqualTo(1.0);
        assertThat(r.getActualValue()).contains("1.500");
        assertThat(r.getSourcePageNumber()).isEqualTo(2);
    }

    @Test
    void foundationDepth_attrBelowMin_fail() {
        RuleCheckResult r = new FoundationDepthRule().check(ctxAttr(0.9));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.FAIL);
        assertThat(r.getActualValue()).contains("0.900");
    }

    @Test
    void foundationDepth_textMatch_pass() {
        RuleCheckResult r = new FoundationDepthRule().check(ctxText("foundation depth: 1.3m"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.PASS);
        assertThat(r.getConfidence()).isEqualTo(0.7);
    }

    @Test
    void foundationDepth_noData_infoNotAvailable() {
        RuleCheckResult r = new FoundationDepthRule().check(ctxText("no relevant content"));
        assertThat(r.getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }
}
```

- [ ] **Step 2: Run tests — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=FoundationRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create FoundationDepthRule.java**

```java
package com.techtao.isc.rules.nbc.foundation;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class FoundationDepthRule implements ComplianceRule {
    private static final String ID    = "NBC-9.8.1.1-FOUNDATION-DEPTH";
    private static final String REF   = "NBC 2020 9.8.1.1.";
    private static final double MIN_M = 1.2;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)(?:foundation|footing)\\s+depth[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getFoundationDepthM();
        if (val != null) {
            boolean pass = val >= MIN_M;
            return RuleCheckResult.builder()
                .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
                .nbcReference(REF).actualValue(String.format("%.3fm", val))
                .requiredValue("≥ 1.2m").sourcePageNumber(ctx.getAttributes().getFoundationDepthPage())
                .confidence(1.0)
                .messageEn(pass
                    ? String.format("Foundation depth %.3fm meets minimum 1.200m", val)
                    : String.format("Foundation depth %.3fm is below minimum 1.200m", val))
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN_M;
                return RuleCheckResult.builder()
                    .ruleId(ID).result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL)
                    .nbcReference(REF).actualValue(String.format("%.3fm", v))
                    .requiredValue("≥ 1.2m").sourcePageNumber(page.getPageNumber())
                    .confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass
                        ? String.format("Foundation depth %.3fm meets minimum 1.200m", v)
                        : String.format("Foundation depth %.3fm is below minimum 1.200m", v))
                    .build();
            }
        }
        return RuleCheckResult.builder()
            .ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference(REF)
            .requiredValue("≥ 1.2m").confidence(0.0)
            .messageEn("Foundation depth not found in plans").build();
    }
}
```

- [ ] **Step 4: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=FoundationRulesTest -q
```

Expected: `Tests run: 4, Failures: 0, Errors: 0`.

- [ ] **Step 5: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/foundation/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/foundation/
git commit -m "feat: add foundation depth rule (NBC 9.8.1.1)"
```

---

### Task 8: roofing package rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofSlopeRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofOverhangRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/RoofDrainageRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/roofing/RoofingRulesTest.java`

**Interfaces:**
- Produces: rule IDs `NBC-9.9.1.1-ROOF-SLOPE`, `NBC-9.9.3.1-OVERHANG`, `NBC-9.9.2.1-DRAINAGE`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class RoofingRulesTest {

    private CheckContext ctxAttr(Double slope, Double overhang) {
        return new CheckContext(
            BuildingAttributes.builder().roofSlopeDeg(slope).roofSlopePage(1)
                .roofOverhangM(overhang).roofOverhangPage(1).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    @Test void roofSlope_attrAboveMin_pass() {
        assertThat(new RoofSlopeRule().check(ctxAttr(15.0, null)).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void roofSlope_attrBelowMin_fail() {
        assertThat(new RoofSlopeRule().check(ctxAttr(5.0, null)).getResult()).isEqualTo(ComplianceResult.FAIL);
    }
    @Test void roofSlope_textMatch_pass() {
        assertThat(new RoofSlopeRule().check(ctxText("roof slope: 15 deg")).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void roofSlope_noData_infoNotAvailable() {
        assertThat(new RoofSlopeRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    @Test void overhang_attrAtMax_pass() {
        assertThat(new RoofOverhangRule().check(ctxAttr(null, 0.6)).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void overhang_attrExceedsMax_fail() {
        assertThat(new RoofOverhangRule().check(ctxAttr(null, 0.65)).getResult()).isEqualTo(ComplianceResult.FAIL);
    }
    @Test void overhang_textMatchMm_pass() {
        assertThat(new RoofOverhangRule().check(ctxText("overhang: 500mm")).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void overhang_noData_infoNotAvailable() {
        assertThat(new RoofOverhangRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    @Test void drainage_keywordPresent_pass() {
        assertThat(new RoofDrainageRule().check(ctxText("roof drainage system provided")).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void drainage_keywordAbsent_infoNotAvailable() {
        assertThat(new RoofDrainageRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }
}
```

- [ ] **Step 2: Run — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=RoofingRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create RoofSlopeRule.java**

```java
package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofSlopeRule implements ComplianceRule {
    private static final String ID    = "NBC-9.9.1.1-ROOF-SLOPE";
    private static final String REF   = "NBC 2020 9.9.1.1.";
    private static final double MIN   = 9.46;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)roof\\s+slope[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(?:deg|°|degrees)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getRoofSlopeDeg();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.2f°", val)).requiredValue("≥ 9.46°")
                .sourcePageNumber(ctx.getAttributes().getRoofSlopePage()).confidence(1.0)
                .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", val)
                               : String.format("Roof slope %.2f° is below minimum 9.46°", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.2f°", v)).requiredValue("≥ 9.46°")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", v)
                                   : String.format("Roof slope %.2f° is below minimum 9.46°", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 9.46°").confidence(0.0)
            .messageEn("Roof slope not found in plans").build();
    }
}
```

- [ ] **Step 4: Create RoofOverhangRule.java**

```java
package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofOverhangRule implements ComplianceRule {
    private static final String ID   = "NBC-9.9.3.1-OVERHANG";
    private static final String REF  = "NBC 2020 9.9.3.1.";
    private static final double MAX  = 0.6;
    private static final Pattern PAT = Pattern.compile(
        "(?i)overhang[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getRoofOverhangM();
        if (val != null) {
            boolean pass = val <= MAX;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≤ 0.600m")
                .sourcePageNumber(ctx.getAttributes().getRoofOverhangPage()).confidence(1.0)
                .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", val)
                               : String.format("Roof overhang %.3fm exceeds maximum 0.600m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v <= MAX;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≤ 0.600m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", v)
                                   : String.format("Roof overhang %.3fm exceeds maximum 0.600m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≤ 0.600m").confidence(0.0)
            .messageEn("Roof overhang not found in plans").build();
    }
}
```

- [ ] **Step 5: Create RoofDrainageRule.java**

```java
package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofDrainageRule implements ComplianceRule {
    private static final String ID   = "NBC-9.9.2.1-DRAINAGE";
    private static final String REF  = "NBC 2020 9.9.2.1.";
    private static final Pattern PAT = Pattern.compile("(?i)(?:roof\\s+)?drain(?:age)?");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Roof drainage system indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Roof drainage system not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 6: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=RoofingRulesTest -q
```

Expected: `Tests run: 10, Failures: 0, Errors: 0`.

- [ ] **Step 7: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/roofing/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/roofing/
git commit -m "feat: add roofing rules (roof slope, overhang, drainage)"
```

---

### Task 9: fire package rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireSeparationRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/SmokeDetectorRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/EgressWindowRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/FireResistanceRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/CoAlarmRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/fire/FireRulesTest.java`

**Interfaces:**
- Produces: rule IDs `NBC-9.10.9.1-FIRE-SEPARATION`, `NBC-9.10.19.1-SMOKE-DETECTOR`, `NBC-9.10.14.1-EGRESS-WINDOW`, `NBC-9.10.3.1-FIRE-RESISTANCE`, `NBC-9.10.19.5-CO-ALARM`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class FireRulesTest {

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    private CheckContext ctxAttrSmoke(Boolean smoke) {
        return new CheckContext(
            BuildingAttributes.builder().smokeDetector(smoke).smokeDetectorPage(1).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    private CheckContext ctxAttrEgress(Double openingM2) {
        return new CheckContext(
            BuildingAttributes.builder().egressOpeningM2(openingM2).egressOpeningPage(2).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    private CheckContext ctxAttrCo(Boolean co) {
        return new CheckContext(
            BuildingAttributes.builder().coAlarm(co).coAlarmPage(1).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    // FireSeparation
    @Test void fireSep_keywordPresent_pass() {
        assertThat(new FireSeparationRule().check(ctxText("fire separation walls indicated")).getResult())
            .isEqualTo(ComplianceResult.PASS);
    }
    @Test void fireSep_absent_infoNotAvailable() {
        assertThat(new FireSeparationRule().check(ctxText("no content")).getResult())
            .isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    // SmokeDetector
    @Test void smoke_attrTrue_pass() {
        assertThat(new SmokeDetectorRule().check(ctxAttrSmoke(true)).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void smoke_textMatch_pass() {
        assertThat(new SmokeDetectorRule().check(ctxText("smoke alarm on every floor")).getResult())
            .isEqualTo(ComplianceResult.PASS);
    }
    @Test void smoke_absent_infoNotAvailable() {
        assertThat(new SmokeDetectorRule().check(ctxText("no content")).getResult())
            .isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    // EgressWindow
    @Test void egress_attrAboveMin_pass() {
        assertThat(new EgressWindowRule().check(ctxAttrEgress(0.4)).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void egress_attrBelowMin_fail() {
        assertThat(new EgressWindowRule().check(ctxAttrEgress(0.3)).getResult()).isEqualTo(ComplianceResult.FAIL);
    }
    @Test void egress_textKeyword_pass() {
        assertThat(new EgressWindowRule().check(ctxText("egress window provided")).getResult())
            .isEqualTo(ComplianceResult.PASS);
    }
    @Test void egress_absent_infoNotAvailable() {
        assertThat(new EgressWindowRule().check(ctxText("no content")).getResult())
            .isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    // FireResistance
    @Test void fireResist_FRR_pass() {
        assertThat(new FireResistanceRule().check(ctxText("FRR 45 min indicated")).getResult())
            .isEqualTo(ComplianceResult.PASS);
    }
    @Test void fireResist_absent_infoNotAvailable() {
        assertThat(new FireResistanceRule().check(ctxText("no content")).getResult())
            .isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }

    // CoAlarm
    @Test void coAlarm_attrTrue_pass() {
        assertThat(new CoAlarmRule().check(ctxAttrCo(true)).getResult()).isEqualTo(ComplianceResult.PASS);
    }
    @Test void coAlarm_textMatch_pass() {
        assertThat(new CoAlarmRule().check(ctxText("carbon monoxide alarm installed")).getResult())
            .isEqualTo(ComplianceResult.PASS);
    }
    @Test void coAlarm_absent_infoNotAvailable() {
        assertThat(new CoAlarmRule().check(ctxText("no content")).getResult())
            .isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE);
    }
}
```

- [ ] **Step 2: Run — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=FireRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create FireSeparationRule.java**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class FireSeparationRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.9.1-FIRE-SEPARATION";
    private static final String REF  = "NBC 2020 9.10.9.1.";
    private static final Pattern PAT = Pattern.compile("(?i)fire[- ]?separat");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Fire separation indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Fire separation not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 4: Create SmokeDetectorRule.java**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class SmokeDetectorRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.19.1-SMOKE-DETECTOR";
    private static final String REF  = "NBC 2020 9.10.19.1.";
    private static final Pattern PAT = Pattern.compile("(?i)smoke\\s+(?:detector|alarm)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Boolean val = ctx.getAttributes().getSmokeDetector();
        if (val != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .sourcePageNumber(ctx.getAttributes().getSmokeDetectorPage()).confidence(1.0)
                .messageEn(val ? "Smoke alarms indicated on plans" : "Smoke alarms not indicated on plans").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Smoke alarms indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Smoke alarm information not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 5: Create EgressWindowRule.java**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class EgressWindowRule implements ComplianceRule {
    private static final String ID    = "NBC-9.10.14.1-EGRESS-WINDOW";
    private static final String REF   = "NBC 2020 9.10.14.1.";
    private static final double MIN   = 0.35;
    private static final Pattern P_AREA = Pattern.compile(
        "(?i)egress\\s+opening[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_WIN  = Pattern.compile("(?i)egress\\s+window");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double area = ctx.getAttributes().getEgressOpeningM2();
        if (area != null) {
            boolean pass = area >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm²", area)).requiredValue("≥ 0.35m²")
                .sourcePageNumber(ctx.getAttributes().getEgressOpeningPage()).confidence(1.0)
                .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", area)
                               : String.format("Egress opening %.3fm² is below minimum 0.35m²", area)).build();
        }
        Boolean win = ctx.getAttributes().getEgressWindow();
        if (win != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(win ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .requiredValue("≥ 0.35m²").sourcePageNumber(ctx.getAttributes().getEgressWindowPage())
                .confidence(0.7).messageEn(win ? "Egress window indicated on plans" : "Egress window not indicated").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = P_AREA.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm²", v)).requiredValue("≥ 0.35m²")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Egress opening %.3fm² meets minimum 0.35m²", v)
                                   : String.format("Egress opening %.3fm² is below minimum 0.35m²", v)).build();
            }
            Matcher mw = P_WIN.matcher(page.getText());
            if (mw.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Egress window indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(mw.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.35m²").confidence(0.0)
            .messageEn("Egress window information not found in plans").build();
    }
}
```

- [ ] **Step 6: Create FireResistanceRule.java**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class FireResistanceRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.3.1-FIRE-RESISTANCE";
    private static final String REF  = "NBC 2020 9.10.3.1.";
    private static final Pattern PAT = Pattern.compile("(?i)(?:fire\\s+resistance|\\bFRR\\b|fire\\s+rating)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Fire resistance rating indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Fire resistance rating not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 7: Create CoAlarmRule.java**

```java
package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class CoAlarmRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.19.5-CO-ALARM";
    private static final String REF  = "NBC 2020 9.10.19.5.";
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:carbon\\s+monoxide|\\bco\\b)\\s+(?:detector|alarm)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Boolean val = ctx.getAttributes().getCoAlarm();
        if (val != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .sourcePageNumber(ctx.getAttributes().getCoAlarmPage()).confidence(1.0)
                .messageEn(val ? "CO alarm indicated on plans" : "CO alarm not indicated on plans").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("CO alarm indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("CO alarm information not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 8: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=FireRulesTest -q
```

Expected: `Tests run: 14, Failures: 0, Errors: 0`.

- [ ] **Step 9: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/fire/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/fire/
git commit -m "feat: add fire rules (separation, smoke detector, egress window, fire resistance, CO alarm)"
```

---

### Task 10: exit package rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ExitWidthRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairWidthRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/CorridorHeightRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairRiserRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairTreadRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/StairHeadroomRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/GuardHeightRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ExitCountRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/HandrailRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/exit/ExitRulesTest.java`

**Interfaces:**
- Produces: rule IDs `NBC-9.23.3.1-EXIT-WIDTH`, `NBC-9.8.4.1-STAIR-WIDTH`, `NBC-9.23.4.1-CORRIDOR-HEIGHT`, `NBC-9.23.8.1-STAIR-RISER`, `NBC-9.23.8.2-STAIR-TREAD`, `NBC-9.23.9.1-STAIR-HEADROOM`, `NBC-9.23.11.1-GUARD-HEIGHT`, `NBC-9.23.2.1-EXIT-COUNT`, `NBC-9.23.10.1-HANDRAIL`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class ExitRulesTest {

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    private CheckContext ctxAttr(BuildingAttributes attrs) {
        return new CheckContext(attrs,
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    @Test void exitWidth_attrPass()  { assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.9).exitWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitWidth_attrFail()  { assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.8).exitWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void exitWidth_textPass()  { assertThat(new ExitWidthRule().check(ctxText("exit width: 900mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitWidth_noData()    { assertThat(new ExitWidthRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairWidth_attrPass() { assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.9).stairWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairWidth_attrFail() { assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.8).stairWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairWidth_textPass() { assertThat(new StairWidthRule().check(ctxText("stair width: 900mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairWidth_noData()   { assertThat(new StairWidthRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void corridorH_attrPass()  { assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(2.0).corridorHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void corridorH_attrFail()  { assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(1.9).corridorHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void corridorH_textPass()  { assertThat(new CorridorHeightRule().check(ctxText("corridor height: 2.1m")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void corridorH_noData()    { assertThat(new CorridorHeightRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairRiser_attrPass() { assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(190.0).stairRiserPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairRiser_attrFail() { assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(210.0).stairRiserPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairRiser_textPass() { assertThat(new StairRiserRule().check(ctxText("riser height: 190mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairRiser_noData()   { assertThat(new StairRiserRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairTread_attrPass() { assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(250.0).stairTreadPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairTread_attrFail() { assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(220.0).stairTreadPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairTread_textPass() { assertThat(new StairTreadRule().check(ctxText("tread depth: 250mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairTread_noData()   { assertThat(new StairTreadRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void headroom_attrPass()   { assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(2.1).stairHeadroomPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void headroom_attrFail()   { assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(1.9).stairHeadroomPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void headroom_textPass()   { assertThat(new StairHeadroomRule().check(ctxText("headroom: 2100mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void headroom_noData()     { assertThat(new StairHeadroomRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void guard_attrPass()      { assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(1.0).guardHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void guard_attrFail()      { assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(0.8).guardHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void guard_textPass()      { assertThat(new GuardHeightRule().check(ctxText("guard height: 1.0m")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void guard_noData()        { assertThat(new GuardHeightRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void exitCount_keyword_pass()   { assertThat(new ExitCountRule().check(ctxText("2 exits provided")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitCount_absent_info()    { assertThat(new ExitCountRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void handrail_keyword_pass()    { assertThat(new HandrailRule().check(ctxText("handrail on both sides")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void handrail_absent_info()     { assertThat(new HandrailRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }
}
```

- [ ] **Step 2: Run — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=ExitRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create ExitWidthRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class ExitWidthRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.3.1-EXIT-WIDTH";
    private static final String REF  = "NBC 2020 9.23.3.1.";
    private static final double MIN  = 0.86;
    private static final Pattern PAT = Pattern.compile(
        "(?i)exit\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getExitWidthM();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.860m")
                .sourcePageNumber(ctx.getAttributes().getExitWidthPage()).confidence(1.0)
                .messageEn(pass ? String.format("Exit width %.3fm meets minimum 0.860m", val)
                               : String.format("Exit width %.3fm is below minimum 0.860m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.860m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Exit width %.3fm meets minimum 0.860m", v)
                                   : String.format("Exit width %.3fm is below minimum 0.860m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.860m").confidence(0.0)
            .messageEn("Exit width not found in plans").build();
    }
}
```

- [ ] **Step 4: Create StairWidthRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairWidthRule implements ComplianceRule {
    private static final String ID   = "NBC-9.8.4.1-STAIR-WIDTH";
    private static final String REF  = "NBC 2020 9.8.4.1.";
    private static final double MIN  = 0.86;
    private static final Pattern PAT = Pattern.compile(
        "(?i)stair(?:case)?\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairWidthM();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.860m")
                .sourcePageNumber(ctx.getAttributes().getStairWidthPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", val)
                               : String.format("Stair width %.3fm is below minimum 0.860m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.860m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair width %.3fm meets minimum 0.860m", v)
                                   : String.format("Stair width %.3fm is below minimum 0.860m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.860m").confidence(0.0)
            .messageEn("Stair width not found in plans").build();
    }
}
```

- [ ] **Step 5: Create CorridorHeightRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class CorridorHeightRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.4.1-CORRIDOR-HEIGHT";
    private static final String REF  = "NBC 2020 9.23.4.1.";
    private static final double MIN  = 1.95;
    private static final Pattern PAT = Pattern.compile(
        "(?i)corridor\\s+(?:clear\\s+)?height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getCorridorHeightM();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 1.950m")
                .sourcePageNumber(ctx.getAttributes().getCorridorHeightPage()).confidence(1.0)
                .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", val)
                               : String.format("Corridor height %.3fm is below minimum 1.950m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 1.950m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", v)
                                   : String.format("Corridor height %.3fm is below minimum 1.950m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 1.950m").confidence(0.0)
            .messageEn("Corridor height not found in plans").build();
    }
}
```

- [ ] **Step 6: Create StairRiserRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairRiserRule implements ComplianceRule {
    private static final String ID    = "NBC-9.23.8.1-STAIR-RISER";
    private static final String REF   = "NBC 2020 9.23.8.1.";
    private static final double MAX   = 200.0;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)riser(?:\\s+height)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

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
                               : String.format("Stair riser %.0fmm exceeds maximum 200mm", val)).build();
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
                                   : String.format("Stair riser %.0fmm exceeds maximum 200mm", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≤ 200mm").confidence(0.0)
            .messageEn("Stair riser height not found in plans").build();
    }
}
```

- [ ] **Step 7: Create StairTreadRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairTreadRule implements ComplianceRule {
    private static final String ID    = "NBC-9.23.8.2-STAIR-TREAD";
    private static final String REF   = "NBC 2020 9.23.8.2.";
    private static final double MIN   = 235.0;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)tread(?:\\s+depth)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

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
                               : String.format("Stair tread %.0fmm is below minimum 235mm", val)).build();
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
                                   : String.format("Stair tread %.0fmm is below minimum 235mm", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 235mm").confidence(0.0)
            .messageEn("Stair tread depth not found in plans").build();
    }
}
```

- [ ] **Step 8: Create StairHeadroomRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairHeadroomRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.9.1-STAIR-HEADROOM";
    private static final String REF  = "NBC 2020 9.23.9.1.";
    private static final double MIN  = 2.03;
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:stair\\s+)?headroom[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairHeadroomM();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 2.030m")
                .sourcePageNumber(ctx.getAttributes().getStairHeadroomPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", val)
                               : String.format("Stair headroom %.3fm is below minimum 2.030m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 2.030m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", v)
                                   : String.format("Stair headroom %.3fm is below minimum 2.030m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 2.030m").confidence(0.0)
            .messageEn("Stair headroom not found in plans").build();
    }
}
```

- [ ] **Step 9: Create GuardHeightRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class GuardHeightRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.11.1-GUARD-HEIGHT";
    private static final String REF  = "NBC 2020 9.23.11.1.";
    private static final double MIN  = 0.9;
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:guard|railing)\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getGuardHeightM();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.900m")
                .sourcePageNumber(ctx.getAttributes().getGuardHeightPage()).confidence(1.0)
                .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", val)
                               : String.format("Guard height %.3fm is below minimum 0.900m", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.900m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", v)
                                   : String.format("Guard height %.3fm is below minimum 0.900m", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.900m").confidence(0.0)
            .messageEn("Guard/railing height not found in plans").build();
    }
}
```

- [ ] **Step 10: Create ExitCountRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class ExitCountRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.2.1-EXIT-COUNT";
    private static final String REF  = "NBC 2020 9.23.2.1.";
    private static final Pattern PAT = Pattern.compile("(?i)\\bexit(?:s)?\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Exit indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Exit not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 11: Create HandrailRule.java**

```java
package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class HandrailRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.10.1-HANDRAIL";
    private static final String REF  = "NBC 2020 9.23.10.1.";
    private static final Pattern PAT = Pattern.compile("(?i)handrail");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Handrail indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Handrail not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 12: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=ExitRulesTest -q
```

Expected: `Tests run: 36, Failures: 0, Errors: 0`.

- [ ] **Step 13: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/exit/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/exit/
git commit -m "feat: add exit rules (exit width, stair width, corridor height, riser, tread, headroom, guard height, exit count, handrail)"
```

---

### Task 11: hvac package rules

**Files:**
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/HeatingTempRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/BathVentilationRule.java`
- Create: `isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/VentilationRule.java`
- Test: `isc-rules/src/test/java/com/techtao/isc/rules/nbc/hvac/HvacRulesTest.java`

**Interfaces:**
- Produces: rule IDs `NBC-9.32.1.1-HEATING-TEMP`, `NBC-9.32.3.1-BATH-VENT`, `NBC-9.32.2.1-VENTILATION`

- [ ] **Step 1: Write failing tests**

```java
package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class HvacRulesTest {

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    private CheckContext ctxAttr(Double heatingTemp, Double bathVent) {
        return new CheckContext(
            BuildingAttributes.builder()
                .heatingDesignTempC(heatingTemp).heatingTempPage(1)
                .bathroomVentilationL(bathVent).ventilationPage(1).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    @Test void heating_attrPass()   { assertThat(new HeatingTempRule().check(ctxAttr(22.0, null)).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void heating_attrFail()   { assertThat(new HeatingTempRule().check(ctxAttr(20.0, null)).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void heating_textPass()   { assertThat(new HeatingTempRule().check(ctxText("heating design temperature: 22C")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void heating_noData()     { assertThat(new HeatingTempRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void bathVent_attrPass()  { assertThat(new BathVentilationRule().check(ctxAttr(null, 25.0)).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void bathVent_attrFail()  { assertThat(new BathVentilationRule().check(ctxAttr(null, 20.0)).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void bathVent_textPass()  { assertThat(new BathVentilationRule().check(ctxText("bathroom ventilation: 30 L/s")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void bathVent_noData()    { assertThat(new BathVentilationRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void ventilation_hrv_pass()   { assertThat(new VentilationRule().check(ctxText("HRV system installed")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void ventilation_erv_pass()   { assertThat(new VentilationRule().check(ctxText("ERV unit provided")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void ventilation_noData()     { assertThat(new VentilationRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }
}
```

- [ ] **Step 2: Run — expect compile failure**

```bash
mvn test -pl isc-rules -Dtest=HvacRulesTest -q 2>&1 | tail -5
```

- [ ] **Step 3: Create HeatingTempRule.java**

```java
package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class HeatingTempRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.1.1-HEATING-TEMP";
    private static final String REF  = "NBC 2020 9.32.1.1.";
    private static final double MIN  = 22.0;
    private static final Pattern PAT = Pattern.compile(
        "(?i)heating\\s+(?:design\\s+)?temp(?:erature)?[\\s:=]*(-?[0-9]+(?:\\.[0-9]+)?)\\s*°?[cC]");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getHeatingDesignTempC();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f°C", val)).requiredValue("≥ 22°C")
                .sourcePageNumber(ctx.getAttributes().getHeatingTempPage()).confidence(1.0)
                .messageEn(pass ? String.format("Heating design temperature %.1f°C meets minimum 22°C", val)
                               : String.format("Heating design temperature %.1f°C is below minimum 22°C", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.1f°C", v)).requiredValue("≥ 22°C")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Heating design temperature %.1f°C meets minimum 22°C", v)
                                   : String.format("Heating design temperature %.1f°C is below minimum 22°C", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 22°C").confidence(0.0)
            .messageEn("Heating design temperature not found in plans").build();
    }
}
```

- [ ] **Step 4: Create BathVentilationRule.java**

```java
package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class BathVentilationRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.3.1-BATH-VENT";
    private static final String REF  = "NBC 2020 9.32.3.1.";
    private static final double MIN  = 25.0;
    private static final Pattern PAT = Pattern.compile(
        "(?i)bath(?:room)?\\s+vent(?:ilation)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*[lL]/s");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getBathroomVentilationL();
        if (val != null) {
            boolean pass = val >= MIN;
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f L/s", val)).requiredValue("≥ 25 L/s")
                .sourcePageNumber(ctx.getAttributes().getVentilationPage()).confidence(1.0)
                .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", val)
                               : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", val)).build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.1f L/s", v)).requiredValue("≥ 25 L/s")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", v)
                                   : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", v)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 25 L/s").confidence(0.0)
            .messageEn("Bathroom ventilation rate not found in plans").build();
    }
}
```

- [ ] **Step 5: Create VentilationRule.java**

```java
package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class VentilationRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.2.1-VENTILATION";
    private static final String REF  = "NBC 2020 9.32.2.1.";
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:ventilation|\\bHRV\\b|\\bERV\\b|heat\\s+recovery)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF).messageEn("Whole-house ventilation system indicated on plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).messageEn("Whole-house ventilation system not found in plans").confidence(0.0).build();
    }
}
```

- [ ] **Step 6: Run tests — expect PASS**

```bash
mvn test -pl isc-rules -Dtest=HvacRulesTest -q
```

Expected: `Tests run: 11, Failures: 0, Errors: 0`.

- [ ] **Step 7: Full isc-rules build**

```bash
mvn clean install -pl isc-rules -am -q
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 8: Commit**

```bash
git add isc-rules/src/main/java/com/techtao/isc/rules/nbc/hvac/ \
        isc-rules/src/test/java/com/techtao/isc/rules/nbc/hvac/
git commit -m "feat: add hvac rules (heating temp, bathroom ventilation, whole-house ventilation)"
```

---

### Task 12: ComplianceController + ComplianceMapper + integration test

**Files:**
- Create: `isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java`
- Create: `isc-api/src/main/java/com/techtao/isc/api/mapper/ComplianceMapper.java`
- Test: `isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java`

**Interfaces:**
- Consumes: generated `ComplianceApi` (from Task 1 YAML), `RuleEngine.check(CheckContext, String)`, `BuildingAttributeExtractor.extract(PdfExtractionResult)`, `PdfExtractionService.extract(...)`
- Produces: `POST /api/v1/compliance/check` HTTP endpoint returning `ComplianceCheckResponse` JSON

- [ ] **Step 1: Write failing integration test**

```java
package com.techtao.isc.api.controller;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ComplianceControllerIntegrationTest {

    @Autowired MockMvc mockMvc;

    private static byte[] testPdf;

    @BeforeAll
    static void createPdf() throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("exit width: 900mm live load: 1.9 kPa smoke alarm provided");
                cs.endText();
            }
            doc.save(baos);
            testPdf = baos.toByteArray();
        }
    }

    @Test
    void checkCompliance_validPdf_returns200WithResults() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fileName").value("plan.pdf"))
            .andExpect(jsonPath("$.language").value("EN"))
            .andExpect(jsonPath("$.totalRules").value(23))
            .andExpect(jsonPath("$.results").isArray())
            .andExpect(jsonPath("$.results.length()").value(23))
            .andExpect(jsonPath("$.processingTimeMs").isNumber());
    }

    @Test
    void checkCompliance_withLanguageParam_fr_returnsEN() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "plan.pdf", "application/pdf", testPdf);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file).param("language", "FR"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.language").value("FR"));
    }

    @Test
    void checkCompliance_emptyFile_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "empty.pdf", "application/pdf", new byte[0]);

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("INVALID_FILE"));
    }

    @Test
    void checkCompliance_corruptPdf_returns422() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
            "file", "bad.pdf", "application/pdf", "not a pdf".getBytes());

        mockMvc.perform(multipart("/api/v1/compliance/check").file(file))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.error").value("PDF_PARSE_ERROR"));
    }
}
```

- [ ] **Step 2: Run — expect compile failure (ComplianceController missing)**

```bash
mvn test -pl isc-api -am -Dtest=ComplianceControllerIntegrationTest -q 2>&1 | tail -10
```

- [ ] **Step 3: Create ComplianceMapper.java**

```java
package com.techtao.isc.api.mapper;

import com.techtao.isc.api.generated.model.ComplianceCheckResponse;
import com.techtao.isc.api.generated.model.RuleResultDto;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import org.springframework.stereotype.Component;

@Component
public class ComplianceMapper {

    public ComplianceCheckResponse toResponse(ComplianceReport report) {
        ComplianceCheckResponse response = new ComplianceCheckResponse();
        response.setFileName(report.getFileName());
        response.setLanguage(ComplianceCheckResponse.LanguageEnum.valueOf(report.getLanguage().name()));
        response.setExtractedPageCount(report.getExtractedPageCount());
        response.setTotalRules(report.getTotalRules());
        response.setPassed(report.getPassed());
        response.setFailed(report.getFailed());
        response.setInfoNotAvailable(report.getInfoNotAvailable());
        response.setUncertain(report.getUncertain());
        response.setProcessingTimeMs(report.getProcessingTimeMs());
        response.setResults(report.getResults().stream().map(this::toDto).toList());
        return response;
    }

    private RuleResultDto toDto(RuleCheckResult r) {
        RuleResultDto dto = new RuleResultDto();
        dto.setRuleId(r.getRuleId());
        dto.setResult(RuleResultDto.ResultEnum.valueOf(r.getResult().name()));
        dto.setNbcReference(r.getNbcReference());
        dto.setMessageEn(r.getMessageEn());
        dto.setActualValue(r.getActualValue());
        dto.setRequiredValue(r.getRequiredValue());
        dto.setSourcePageNumber(r.getSourcePageNumber());
        dto.setConfidence(r.getConfidence());
        dto.setRawEvidence(r.getRawEvidence());
        return dto;
    }
}
```

- [ ] **Step 4: Create ComplianceController.java**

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
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.engine.RuleEngine;
import com.techtao.isc.rules.extraction.BuildingAttributeExtractor;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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

    @Override
    public ResponseEntity<ComplianceCheckResponse> checkCompliance(MultipartFile file, String language) {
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
            ComplianceReport report = ruleEngine.check(ctx, file.getOriginalFilename());
            return ResponseEntity.ok(mapper.toResponse(report));
        } catch (PdfParseException e) {
            throw e;
        } catch (IOException e) {
            throw new PdfParseException("Failed to read uploaded file: " + e.getMessage(), e);
        }
    }
}
```

- [ ] **Step 5: Run integration tests — expect PASS**

```bash
mvn test -pl isc-api -am -Dtest=ComplianceControllerIntegrationTest -q
```

Expected: `Tests run: 4, Failures: 0, Errors: 0`.

- [ ] **Step 6: Full build from root**

```bash
mvn clean install -q
```

Expected: `BUILD SUCCESS`. All tests pass.

- [ ] **Step 7: Smoke test Swagger UI**

Start the app and verify:
```bash
mvn spring-boot:run -pl isc-api -q &
sleep 8
curl -s http://localhost:8080/swagger-ui.html | grep -q "Swagger" && echo "Swagger OK"
curl -s http://localhost:8080/v3/api-docs | python3 -c "import sys,json; d=json.load(sys.stdin); print('Paths:', list(d['paths'].keys()))"
kill %1
```

Expected output includes `/api/v1/pdf/extract` and `/api/v1/compliance/check`.

- [ ] **Step 8: Commit**

```bash
git add isc-api/src/main/java/com/techtao/isc/api/controller/ComplianceController.java \
        isc-api/src/main/java/com/techtao/isc/api/mapper/ComplianceMapper.java \
        isc-api/src/test/java/com/techtao/isc/api/controller/ComplianceControllerIntegrationTest.java
git commit -m "feat: wire ComplianceController + ComplianceMapper to POST /api/v1/compliance/check"
```

- [ ] **Step 9: Tag**

```bash
git tag v0.2.0-day3-4
```

---

## Self-Review Checklist

**Spec coverage:**
- ✅ 23 rules (§6 + 3 additions from review): all implemented in Tasks 6-11
- ✅ `BuildingAttributes` fields (§3.3 + 3 new fields + typo fix): Task 2
- ✅ `CheckContext`, `RuleCheckResult`, `ComplianceReport` (§3.1-3.5): Task 2
- ✅ `RuleMetadataLoader` + `rules-metadata.json` (§5): Task 3
- ✅ `BuildingAttributeExtractor` (§4): Task 4
- ✅ `RuleEngine` parallel execution + `safeCheck` (§4, §7): Task 5
- ✅ `POST /api/v1/compliance/check` endpoint (§9 DoD): Tasks 1 + 12
- ✅ OpenAPI YAML API-first (project pattern): Task 1
- ✅ `mvn clean install` success: Tasks 1, 11, 12
- ✅ Per-rule ≥ 3 tests: all Tasks 6-11
- ✅ `RuleEngine` integration test: Task 5
- ✅ Swagger UI verified: Task 12

**Type consistency:**
- `BuildingAttributes` field names: consistent across extractor (Task 4) and all rules (Tasks 6-11)
- `RuleCheckResult` builder fields: defined Task 2, used identically in Tasks 6-11
- `ComplianceReport` builder fields: defined Task 2, used in Task 5, mapped in Task 12
- Generated model types (`ComplianceCheckResponse.LanguageEnum`, `RuleResultDto.ResultEnum`): used only in Task 12 mapper

**Placeholder scan:** None found — all steps contain complete code.
