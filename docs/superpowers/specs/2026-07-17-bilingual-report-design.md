# ISC Compliance Report — Day 5 Design Spec
# Bilingual PDF Report Generation (isc-report module)

**日期 / Date:** 2026-07-17  
**阶段 / Phase:** Day 5 of 26-day ISC application MVP  
**前置 / Depends on:** Day 3-4 完成（rules engine, `POST /api/v1/compliance/check` JSON endpoint live）

---

## 1. 范围 / Scope

在现有 `POST /api/v1/compliance/check` 端点基础上，通过 `Accept` 请求头扩展支持 PDF 输出：

- `Accept: application/json`（默认）→ 现有 JSON 响应，**不变**
- `Accept: application/pdf` → iText 7 生成的 PDF 合规报告，语言由现有 `language` 参数控制（`EN`/`FR`）

同时为 `isc-rules` 模块补全法语消息：`RuleCheckResult` 新增 `messageFr` 字段，全部 23 条规则实现添加对应法语叙述。

---

## 2. 模块变更 / Module Changes

### 2.1 `isc-rules`（补全法语消息）

**`RuleCheckResult.java`**：新增 `String messageFr` 字段（Lombok `@Builder` 自动支持）。

**23 条规则实现**：每条规则的 `check()` 方法在返回 `RuleCheckResult` 时填充 `messageFr`，遵循如下模板：

| 结果类型 | 模板示例（以 ExitWidthRule 为例） |
|---------|-------------------------------|
| 属性 PASS | `"Largeur de sortie 0,900m respecte le minimum de 0,860m"` |
| 属性 FAIL | `"Largeur de sortie 0,850m est inférieure au minimum de 0,860m"` |
| 文本匹配 PASS | `"Largeur de sortie indiquée sur les plans"` |
| INFO_NOT_AVAILABLE | `"Largeur de sortie non trouvée dans les plans"` |

### 2.2 `isc-report`（新实现）

**依赖新增**（`isc-report/pom.xml`）：
```xml
<dependency>
    <groupId>com.techtao.isc</groupId>
    <artifactId>isc-rules</artifactId>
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
```

**新增 Spring 依赖**（用于 `@Component`）：
```xml
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-context</artifactId>
</dependency>
```

**`ComplianceReportGenerator`**：
```
isc-report/src/main/java/com/techtao/isc/report/
└── ComplianceReportGenerator.java   ← @Component，生成 PDF byte[]
```

接口：
```java
@Component
@RequiredArgsConstructor
public class ComplianceReportGenerator {
    private final RuleMetadataLoader metadataLoader;
    public byte[] generate(ComplianceReport report);
}
```

删除 `ReportPlaceholder.java`。

### 2.3 `isc-api`（控制器 + OpenAPI YAML）

**`isc-api.yaml`**：在 `/api/v1/compliance/check` 的 `200` 响应中新增 `application/pdf` 内容类型：
```yaml
responses:
  '200':
    content:
      application/json:
        schema:
          $ref: '#/components/schemas/ComplianceCheckResponse'
      application/pdf:
        schema:
          type: string
          format: binary
```

OpenAPI Generator 生成的 `ComplianceApi` 接口返回类型将变为 `ResponseEntity<?>` 或 `ResponseEntity<Object>`。

**`ComplianceController`**：新增对 `Accept` 请求头的检查：
```java
@Override
public ResponseEntity<?> checkCompliance(MultipartFile file, String language) {
    // ... 现有 pipeline 不变 ...
    ComplianceReport report = ruleEngine.check(ctx, file.getOriginalFilename());

    String accept = request.getHeader(HttpHeaders.ACCEPT);
    if ("application/pdf".equalsIgnoreCase(accept)) {
        byte[] pdf = reportGenerator.generate(report);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, "application/pdf")
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"compliance-report.pdf\"")
            .body(pdf);
    }
    return ResponseEntity.ok(mapper.toResponse(report));
}
```

注入新增 `ComplianceReportGenerator reportGenerator` 和 `HttpServletRequest request`（`@RequiredArgsConstructor` 自动处理）。

---

## 3. PDF 报告布局 / Report Layout

**页面规格：** Letter（215.9 × 279.4 mm），边距 25 mm 四周。

**字体：** Helvetica（iText 内置 Type 1 字体，无外部字体文件依赖）。

### 3.1 页面头部（Header）

```
Tech-Tao Solutions Inc.               Building Permit Compliance Report
ISC Phase 2 — NBC Part 9 (2020)                                    EN
─────────────────────────────────────────────────────────────────────
File: building-plan-A.pdf                  Generated: 2026-07-17 14:32
─────────────────────────────────────────────────────────────────────
```

- 左列：公司名（粗体 11pt）、副标题（9pt）
- 右列：报告标题（粗体 11pt）、语言标识（9pt）
- 第二行：文件名 + 生成时间（9pt，灰色）
- 横线：1pt 黑色水平分隔线

### 3.2 总体结果框（Verdict Banner）

带边框的矩形块（1pt 黑色边框，4mm 内边距）：

```
┌─────────────────────────────────────────────────────────────────┐
│  OVERALL RESULT: FAIL                                           │
│  3 failed · 18 passed · 2 info not available · 0 uncertain     │
└─────────────────────────────────────────────────────────────────┘
```

- 标题行：**OVERALL RESULT: [PASS / FAIL / INCOMPLETE]** （粗体 13pt）
- 统计行：具体计数（10pt 普通字体）

**总体结果判定逻辑：**
- `PASS` — `failed == 0` 且 `uncertain == 0`
- `FAIL` — `failed > 0`
- `INCOMPLETE` — `failed == 0` 且 `uncertain > 0`

### 3.3 合规汇总表（Summary Table）

表头加粗，4 列，等宽：

| NBC 条文 | 检查项 | 结果 | 证据页码 |
|---------|------|------|--------|

- **NBC 条文**：如 `9.23.3.1.`（来自 `result.getNbcReference()`，去掉 `NBC 2020 ` 前缀）
- **检查项**：来自 `RuleMetadataLoader.getMetadata(ruleId).titleEn()` 或 `.titleFr()`（按语言）
- **结果**：`PASS`（普通）/ `FAIL`（**粗体**）/ `UNCERTAIN`（**粗体**）/ `INFO N/A`（斜体灰色）
- **证据页码**：`sourcePageNumber` 或空白（`—`）

行顺序：按规则 ID 排列（与 `ComplianceReport.results` 顺序一致）。

### 3.4 问题详情区（Findings Section）

**仅当存在 FAIL 或 UNCERTAIN 结果时显示。**

章节标题：`FINDINGS — FAILED AND UNCERTAIN RULES`（粗体 10pt，下方 1pt 分隔线）

每条问题规则的格式：
```
[9.23.8.1.]  Stair Riser Height                                FAIL
  Required: ≤ 200mm   |   Actual: 210mm   |   Page: 4
  Stair riser 210mm exceeds maximum 200mm.
```

- 第一行：`[条文]  规则标题（EN/FR）` + 右对齐结果（粗体）
- 第二行：Required / Actual / Page（灰色 9pt）
- 第三行：`messageEn` 或 `messageFr`（按语言，普通 9pt）
- 各问题条目之间留 4mm 间距

### 3.5 页脚（Footer）

```
Page 1 of 1  │  Tech-Tao Solutions Inc.  │  ran.tao@tech-tao.com
```

---

## 4. 数据流 / Data Flow

```
POST /api/v1/compliance/check
  multipart: file, language
  header: Accept

        ↓ 现有 pipeline（不变）
  PdfExtractionResult → BuildingAttributes → ComplianceReport

        ↓ Accept 头分支
  ┌─────────────────────┬────────────────────────────┐
  │ application/json    │ application/pdf             │
  │ ComplianceMapper    │ ComplianceReportGenerator   │
  │ → JSON 响应（不变）  │ → byte[] → ResponseEntity  │
  └─────────────────────┴────────────────────────────┘
```

`ComplianceReportGenerator.generate(ComplianceReport report)` 内部流程：
1. 创建 iText `PdfDocument`（写入 `ByteArrayOutputStream`）
2. 创建 `Document`（Letter 页面，25mm 边距）
3. 依次添加：Header → Verdict Banner → Summary Table → Findings Section → Footer
4. 关闭 `Document`，返回 `baos.toByteArray()`

---

## 5. 测试策略 / Testing Strategy

### 5.1 `isc-rules` — messageFr 测试

每条规则的现有测试类新增一条断言：
```java
@Test
void exitWidth_attrFail_hasMessageFr() {
    RuleCheckResult r = new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder()
        .exitWidthM(0.8).exitWidthPage(1).build()));
    assertThat(r.getMessageFr()).isNotBlank();
}
```

23 条规则 × 1 个新测试 = 23 个新测试。

### 5.2 `isc-report` — `ComplianceReportGenerator` 单元测试

`ComplianceReportGeneratorTest`：
- 构造一个包含混合结果（PASS / FAIL / INFO_NOT_AVAILABLE）的 `ComplianceReport`
- 调用 `generate(report)`，断言：
  - 返回值非 null、非空
  - `byte[0..3]` 等于 `%PDF`（PDF 魔数）
- 同样测试 `Language.FR` 的输出

### 5.3 `isc-api` — 集成测试扩展

在 `ComplianceControllerIntegrationTest` 新增：
```java
@Test
void checkCompliance_acceptPdf_returns200WithPdfBytes() throws Exception {
    MockMultipartFile file = new MockMultipartFile(...);
    mockMvc.perform(multipart("/api/v1/compliance/check")
        .file(file)
        .header("Accept", "application/pdf"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", "application/pdf"))
        .andExpect(content().bytes(/* starts with %PDF */));
}
```

---

## 6. Day 5 完成标准 / Definition of Done

- [ ] `mvn clean install` 全部通过（含新增测试）
- [ ] `RuleCheckResult.messageFr` 非空，全部 23 条规则 FAIL/PASS/INFO 路径均有法语消息
- [ ] `ComplianceReportGenerator.generate()` 返回有效 PDF（`%PDF` 魔数）
- [ ] `POST /api/v1/compliance/check` + `Accept: application/pdf` 可调用，返回可打开的 PDF 文件
- [ ] PDF 包含：Header、Verdict Banner、Summary Table（23 行）、Findings Section（仅 FAIL/UNCERTAIN）、Footer
- [ ] `language=FR` 时摘要表格标题和问题详情使用法语
- [ ] Swagger UI 显示 `application/pdf` 为有效响应类型
