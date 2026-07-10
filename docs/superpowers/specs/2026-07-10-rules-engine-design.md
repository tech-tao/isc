# ISC Rules Engine — Day 3-4 Design Spec
# NBC Part 9 Deterministic Compliance Rule Engine

**日期 / Date:** 2026-07-10  
**阶段 / Phase:** Day 3-4 of 26-day ISC application MVP  
**前置 / Depends on:** Day 1-2 完成（`v0.1.0-day1-2` tag）

---

## 1. 范围 / Scope

在 `isc-rules` 模块实现基于策略模式的 NBC Part 9 合规规则引擎：

- **25-35 条 NBC Part 9 规则**，覆盖高频审查项（9.5、9.8、9.9、9.10、9.23、9.32）+ 安全关键项（防火、烟雾报警、逃生窗）
- **混合输入**：结构化属性优先，降级到文本匹配，无法确定则 `INFO_NOT_AVAILABLE`
- **完整证据链**：每条结果携带 NBC 条文引用（EN/FR）、实测值、标准值、来源页码、原文片段、置信度
- **JSON 元数据**：双语 NBC 条文引用与规则逻辑解耦，便于维护

---

## 2. 模块结构 / Module Structure

```
isc-rules/src/main/java/com/techtao/isc/rules/
├── api/
│   ├── ComplianceRule.java              ← 策略接口
│   ├── CheckContext.java                ← 输入上下文
│   └── RuleCheckResult.java            ← 单条规则结果（完整证据链）
├── engine/
│   ├── RuleEngine.java                  ← 并行执行所有规则，汇总报告
│   └── ComplianceReport.java           ← 全部规则结果汇总
├── extraction/
│   ├── BuildingAttributeExtractor.java  ← PDF文本 → BuildingAttributes
│   └── BuildingAttributes.java         ← 结构化建筑属性 + 来源页码
├── metadata/
│   └── RuleMetadataLoader.java         ← 启动时加载 rules-metadata.json
└── nbc/
    ├── structural/
    │   ├── README.md                    ← 9.5 结构荷载规则说明
    │   └── *Rule.java
    ├── foundation/
    │   ├── README.md                    ← 9.8 地基/楼梯规则说明
    │   └── *Rule.java
    ├── roofing/
    │   ├── README.md                    ← 9.9 屋顶规则说明
    │   └── *Rule.java
    ├── fire/
    │   ├── README.md                    ← 9.10 防火+烟雾报警规则说明
    │   └── *Rule.java
    ├── exit/
    │   ├── README.md                    ← 9.23 出口/楼梯规则说明
    │   └── *Rule.java
    └── hvac/
        ├── README.md                    ← 9.32 采暖通风规则说明
        └── *Rule.java

isc-rules/src/main/resources/
└── rules-metadata.json                  ← 双语 NBC 条文引用，按 ruleId 键控
```

**依赖方向：**
```
isc-rules → isc-common（ComplianceResult、Language）
isc-rules → isc-pdf（PdfExtractionResult、ExtractedPage）
isc-rules → spring-context（仅注解层：@Component、@PostConstruct，非 Spring Boot）
```

规则类使用 `@Component`，组件扫描由 `isc-api` 的 `@SpringBootApplication` 驱动（自动扫描 `com.techtao.isc` 包）。`IscBeanConfig` 无需逐一声明规则 @Bean。

---

## 3. 核心接口与数据模型 / Core Interfaces & Models

### 3.1 `ComplianceRule`（策略接口）

```java
public interface ComplianceRule {
    String getRuleId();                      // e.g. "NBC-9.23.3.1-EXIT-WIDTH"
    RuleCheckResult check(CheckContext ctx);
}
```

### 3.2 `CheckContext`（输入上下文）

```java
@Value  // Lombok 不可变
public class CheckContext {
    BuildingAttributes attributes;   // 结构化提取结果（字段可为 null）
    PdfExtractionResult rawPdf;      // 原始逐页文本（文本匹配兜底）
    Language language;               // EN / FR，影响消息语言
}
```

### 3.3 `BuildingAttributes`（结构化建筑属性）

每个属性携带值 + 来源页码，提取失败则为 `null`：

```java
@Builder
public class BuildingAttributes {
    Double floorAreaM2;          Integer floorAreaPage;
    Double ceilingHeightM;       Integer ceilingHeightPage;
    Double exitWidthM;           Integer exitWidthPage;
    Double stairWidthM;          Integer stairWidthPage;
    Double stairRiserHeightMm;   Integer stairRiserPage;
    Double stairTreadDepthMm;    Integer stairTreadPage;
    Double corridorHeightM;      Integer corridorHeightPage;
    Double roofSlopeDeg;         Integer roofSlopePage;
    Double roofOverhangM;        Integer roofOverhangPage;
    Boolean smokeDetector;       Integer smokeDetectorPage;
    Boolean eggressWindow;       Integer egressWindowPage;
    Double egressOpeningM2;      Integer egressOpeningPage;
    Integer storeyCount;         Integer storeyCountPage;
    Double foundationDepthM;     Integer foundationDepthPage;
    Double heatingDesignTempC;   Integer heatingTempPage;
    Double bathroomVentilationL; Integer ventilationPage;
    // 其余 Part 9 属性按需添加
}
```

### 3.4 `RuleCheckResult`（完整证据链）

```java
@Builder
public class RuleCheckResult {
    String ruleId;                  // 规则唯一标识
    ComplianceResult result;        // PASS / FAIL / INFO_NOT_AVAILABLE / UNCERTAIN
    String nbcReference;            // "NBC 2020 9.23.3.1."
    String messageEn;               // "Exit width 0.85m is below minimum 0.86m"
    String messageFr;               // "Largeur de sortie 0,85 m inférieure au minimum de 0,86 m"
    String actualValue;             // "0.85m"（INFO_NOT_AVAILABLE 时为 null）
    String requiredValue;           // "≥ 0.86m"
    Integer sourcePageNumber;       // 证据所在 PDF 页码（找不到时为 null）
    Double confidence;              // 0.0–1.0：结构化提取=1.0，文本匹配=0.7，UNCERTAIN<0.7
    String rawEvidence;             // 匹配到的原文片段（找不到时为 null）
}
```

### 3.5 `ComplianceReport`（汇总报告）

```java
@Builder
public class ComplianceReport {
    String fileName;
    Language language;
    List<RuleCheckResult> results;
    long totalRules;
    long passed;
    long failed;
    long infoNotAvailable;
    long uncertain;
    long processingTimeMs;
}
```

---

## 4. 数据流 / Data Flow

```
PdfExtractionResult（逐页文本）
        ↓
BuildingAttributeExtractor
  正则 + 关键词从每页文本提取属性
  记录每个属性的来源页码
  提取不到 → 字段保持 null
        ↓
BuildingAttributes
        ↓
CheckContext(attributes, rawPdf, language)
        ↓
RuleEngine.check(context)
  CompletableFuture.supplyAsync() 并行执行所有规则
  每条规则：
    1. 优先读取 attributes 中对应字段（有值 → 比较，confidence=1.0）
    2. 字段为 null → 降级：在 rawPdf 全文搜索关键词+数值（confidence=0.7）
    3. 仍找不到 → result=INFO_NOT_AVAILABLE, confidence=0.0
    4. 解析异常 → result=UNCERTAIN, confidence=0.0
  收集全部 RuleCheckResult
        ↓
ComplianceReport（含统计汇总）
```

**并行执行保证：** 所有规则实现必须无状态（无实例变量存储中间结果）。`RuleEngine` 将每条规则提交到公共 ForkJoinPool，预计 25-35 条规则 < 500ms 完成。

---

## 5. JSON 元数据 / Rule Metadata

`isc-rules/src/main/resources/rules-metadata.json` 结构：

```json
{
  "NBC-9.23.3.1-EXIT-WIDTH": {
    "nbcReference": "NBC 2020 9.23.3.1.",
    "titleEn": "Exit Width",
    "titleFr": "Largeur de sortie",
    "requiredValueEn": "≥ 0.86 m",
    "requiredValueFr": "≥ 0,86 m"
  },
  "NBC-9.10.19.1-SMOKE-DETECTOR": {
    "nbcReference": "NBC 2020 9.10.19.1.",
    "titleEn": "Smoke Alarms",
    "titleFr": "Avertisseurs de fumée",
    "requiredValueEn": "Required in all sleeping areas",
    "requiredValueFr": "Requis dans toutes les aires de sommeil"
  }
}
```

`RuleMetadataLoader` 在 Spring 启动时（`@PostConstruct`）加载，提供 `getMetadata(ruleId)` 方法供规则调用。

---

## 6. NBC Part 9 规则清单 / Rule Inventory

| 子包 | Rule ID | 检查项 | NBC 条文 | 检查方式 |
|------|---------|--------|---------|---------|
| structural | NBC-9.5.1.1-LIVE-LOAD | 活荷载标注 | 9.5.1.1 | 文本匹配 |
| structural | NBC-9.5.2.1-SNOW-LOAD | 屋面雪荷载标注 | 9.5.2.1 | 文本匹配 |
| foundation | NBC-9.8.1.1-FOUNDATION-DEPTH | 地基最小埋深 ≥ 1.2m | 9.8.1.1 | 属性比较 |
| foundation | NBC-9.8.4.1-STAIR-WIDTH | 楼梯净宽 ≥ 860mm | 9.8.4.1 | 属性比较 |
| roofing | NBC-9.9.1.1-ROOF-SLOPE | 屋顶坡度 ≥ 1:6（9.46°） | 9.9.1.1 | 属性比较 |
| roofing | NBC-9.9.3.1-OVERHANG | 悬挑最大长度 ≤ 600mm | 9.9.3.1 | 属性比较 |
| roofing | NBC-9.9.2.1-DRAINAGE | 屋顶排水系统标注 | 9.9.2.1 | 文本匹配 |
| fire | NBC-9.10.9.1-FIRE-SEPARATION | 防火分隔完整性标注 | 9.10.9.1 | 文本匹配 |
| fire | NBC-9.10.19.1-SMOKE-DETECTOR | 烟雾报警器安装 | 9.10.19.1 | 属性比较 |
| fire | NBC-9.10.14.1-EGRESS-WINDOW | 逃生窗最小开口 ≥ 0.35m² | 9.10.14.1 | 属性比较 |
| fire | NBC-9.10.3.1-FIRE-RESISTANCE | 防火构件耐火等级标注 | 9.10.3.1 | 文本匹配 |
| exit | NBC-9.23.3.1-EXIT-WIDTH | 出口净宽 ≥ 860mm | 9.23.3.1 | 属性比较 |
| exit | NBC-9.23.4.1-CORRIDOR-HEIGHT | 走廊净高 ≥ 1.95m | 9.23.4.1 | 属性比较 |
| exit | NBC-9.23.8.1-STAIR-RISER | 楼梯踏步高 ≤ 200mm | 9.23.8.1 | 属性比较 |
| exit | NBC-9.23.8.2-STAIR-TREAD | 楼梯踏面深 ≥ 235mm | 9.23.8.2 | 属性比较 |
| exit | NBC-9.23.2.1-EXIT-COUNT | 出口数量标注 ≥ 1 | 9.23.2.1 | 文本匹配 |
| exit | NBC-9.23.10.1-HANDRAIL | 扶手安装标注 | 9.23.10.1 | 文本匹配 |
| hvac | NBC-9.32.1.1-HEATING-TEMP | 采暖设计温度 ≥ 22°C | 9.32.1.1 | 属性比较 |
| hvac | NBC-9.32.3.1-BATH-VENT | 卫生间换气量 ≥ 25 L/s | 9.32.3.1 | 属性比较 |
| hvac | NBC-9.32.2.1-VENTILATION | 全屋换气系统标注 | 9.32.2.1 | 文本匹配 |

*注：实现过程中可按实际 PDF 样本情况调整或补充规则。*

---

## 7. 错误处理 / Error Handling

- **单条规则异常**：`RuleEngine` 捕获，自动降级为 `UNCERTAIN`（confidence=0.0），`rawEvidence` 记录异常信息，不中断整体执行
- **属性提取异常**：`BuildingAttributeExtractor` 捕获解析异常，对应属性保持 `null`，不抛出
- **元数据缺失**：`RuleMetadataLoader` 启动时验证所有 ruleId 均有元数据，缺失则记录 WARNING 日志（不阻止启动）

---

## 8. 测试策略 / Testing Strategy

### 规则单元测试（每条规则 ≥ 3 个 test）
- 属性存在且符合标准 → `PASS`，confidence=1.0
- 属性存在且不符合标准 → `FAIL`，含 actualValue + requiredValue
- 属性为 null，文本中有关键词 → 正确结果，confidence=0.7
- 属性为 null，文本中无关键词 → `INFO_NOT_AVAILABLE`

### 提取器单元测试（`BuildingAttributeExtractor`）
- 用 PDFBox 动态生成含典型文本格式的 PDF
- 验证各属性正确提取及来源页码正确

### 引擎集成测试（`RuleEngine`）
- 构造完整 `CheckContext`，执行全部规则
- 验证 `ComplianceReport` 统计计数正确
- 验证并行执行无竞态条件（规则必须无状态）

---

## 9. Day 3-4 完成标准 / Definition of Done

- [ ] `mvn clean install` 根目录执行成功（含 isc-rules 模块）
- [ ] 所有规则单元测试通过（每条规则 ≥ 3 个 test）
- [ ] `RuleEngine` 集成测试通过
- [ ] `POST /api/v1/compliance/check` 新端点可调用（接收 PDF，返回提取文本 + 全套合规结果）
- [ ] Swagger UI 显示规则检查端点
- [ ] `rules-metadata.json` 包含全部 20 条规则的双语元数据
- [ ] 每个 NBC 章节子包有 `README.md`
