# ISC MVP — Day 1-2 设计规范
# NRC Building Permit AI Compliance Check — Project Skeleton + PDF Extraction

**日期 / Date:** 2026-07-09  
**阶段 / Phase:** Day 1-2 of 26-day ISC application MVP  
**申请方 / Applicant:** Tech-Tao Solutions Inc.  
**截止 / Deadline:** 2026-08-04

---

## 1. 范围 / Scope

Day 1-2 交付物：

1. Maven 多模块项目骨架（5 个模块，全部可编译）
2. `isc-api.yaml` OpenAPI 合约 + OpenAPI Generator Maven 插件配置
3. `PdfExtractionService` 实现（Apache PDFBox 3.x 逐页提取文字）
4. `POST /api/v1/pdf/extract` REST 端点可访问
5. Swagger UI 可在本地访问（`/swagger-ui.html`）
6. 单元测试（`isc-pdf`）+ 集成测试（`isc-api`）通过

---

## 2. 项目结构 / Project Structure

```
isc/                                    ← Git repo 根目录
├── pom.xml                             ← parent pom（packaging=pom）
├── isc-common/                         ← 共享枚举、异常、工具类
│   ├── pom.xml
│   └── src/main/java/com/techtao/isc/common/
├── isc-pdf/                            ← PDFBox 封装模块
│   ├── pom.xml
│   └── src/main/java/com/techtao/isc/pdf/
├── isc-rules/                          ← 规则引擎（Day 3+ 实现，Day 1-2 空骨架）
│   ├── pom.xml
│   └── src/main/java/com/techtao/isc/rules/
├── isc-report/                         ← iText 7 报告生成（Day 5+ 实现，Day 1-2 空骨架）
│   ├── pom.xml
│   └── src/main/java/com/techtao/isc/report/
└── isc-api/                            ← Spring Boot 主应用，打 fat jar 部署 Cloud Run
    ├── pom.xml
    └── src/main/
        ├── java/com/techtao/isc/api/
        └── resources/openapi/isc-api.yaml
```

### 模块依赖方向（单向，无循环）

```
isc-api    → isc-pdf, isc-rules, isc-report, isc-common
isc-pdf    → isc-common
isc-rules  → isc-common
isc-report → isc-common
isc-common → (无依赖)
```

---

## 3. 技术栈 / Tech Stack

| 组件 | 选型 | 版本 |
|------|------|------|
| Java | OpenJDK | 21 (LTS) |
| 框架 | Spring Boot | 3.x |
| 构建工具 | Maven | 3.9+ |
| PDF 解析 | Apache PDFBox | 3.x |
| PDF 报告生成 | iText 7 | 7.x（Day 5+）|
| OpenAPI 规范 | openapi-generator-maven-plugin | 7.x |
| API 文档 | SpringDoc OpenAPI | 2.x |
| 测试 | JUnit 5 + MockMvc | Spring Boot 默认 |
| 部署目标 | GCP Cloud Run | northamerica-northeast1 |

---

## 4. API 设计 / API Design

### OpenAPI-first 工作流

- `isc-api/src/main/resources/openapi/isc-api.yaml` 是 API 合约的**单一事实来源**
- `openapi-generator-maven-plugin` 在 `generate-sources` 阶段生成：
  - Spring 接口（`PdfApi`），`interfaceOnly=true`
  - 请求/响应 DTO
  - 生成代码输出至 `target/generated-sources/`，不提交 Git
- `PdfController implements PdfApi`，确保代码与合约不漂移
- SpringDoc 读取同一份 YAML，暴露 `/v3/api-docs` 和 `/swagger-ui.html`

### 端点

**`POST /api/v1/pdf/extract`**

- 请求：`multipart/form-data`，字段 `file`，Content-Type `application/pdf`
- 文件大小限制：50MB
- 响应 200：

```json
{
  "fileName": "building-plan-A.pdf",
  "totalPages": 12,
  "fileSizeBytes": 204800,
  "extractionTimeMs": 342,
  "pages": [
    { "pageNumber": 1, "text": "FLOOR PLAN - GROUND LEVEL..." },
    { "pageNumber": 2, "text": "..." }
  ]
}
```

- 响应 400：文件非 PDF 或为空（`{ "error": "Invalid file", "message": "..." }`）
- 响应 413：文件超过 50MB
- 响应 422：PDF 加密或损坏无法解析

---

## 5. 核心组件设计 / Core Component Design

### 5.1 `isc-common` 模块

Day 1-2 只需：
- `ComplianceResult` 枚举：`PASS`, `FAIL`, `INFO_NOT_AVAILABLE`, `UNCERTAIN`
- `Language` 枚举：`EN`, `FR`
- `IscException`（基类运行时异常）
- `PdfParseException extends IscException`

### 5.2 `isc-pdf` 模块

```
com.techtao.isc.pdf
├── service/
│   └── PdfExtractionService       ← 核心，接收 InputStream 返回内部模型
└── model/
    └── PdfExtractionResult        ← 内部模型（与 API DTO 解耦）
        ├── fileName: String
        ├── totalPages: int
        ├── fileSizeBytes: long
        ├── extractionTimeMs: long
        └── pages: List<PageContent>
            ├── pageNumber: int
            └── text: String
```

`PdfExtractionService`：
- 无状态 Spring `@Service`
- 使用 PDFBox `PDDocument.load(InputStream)` + `PDFTextStripper` 逐页提取
- 抛出 `PdfParseException` 处理加密/损坏文件

### 5.3 `isc-api` 模块

```
com.techtao.isc.api
├── controller/
│   └── PdfController implements PdfApi    ← 实现生成的接口
└── mapper/
    └── PdfExtractionMapper                ← PdfExtractionResult ↔ 生成的 DTO
```

`PdfController` 职责：验证文件类型和大小 → 调用 `PdfExtractionService` → 用 Mapper 转换为响应 DTO。

---

## 6. 数据流 / Data Flow

```
HTTP Multipart Request
        ↓
PdfController (isc-api)
  验证: 非空、Content-Type=application/pdf、≤50MB
        ↓
PdfExtractionService (isc-pdf)
  PDFBox PDDocument.load(InputStream)
  PDFTextStripper 逐页提取
  计时: System.nanoTime()
        ↓
PdfExtractionResult (isc-pdf 内部模型)
        ↓
PdfExtractionMapper (isc-api)
        ↓
PdfExtractionResponse DTO（OpenAPI 生成）
        ↓
HTTP 200 JSON Response
```

---

## 7. 错误处理 / Error Handling

- `@RestControllerAdvice` 全局异常处理器（`GlobalExceptionHandler`）
- `PdfParseException` → 422
- `MaxUploadSizeExceededException` → 413
- 文件类型校验失败 → 400
- 所有错误响应统一格式：`{ "error": "<类型>", "message": "<描述>" }`

---

## 8. 测试策略 / Testing Strategy

### `isc-pdf` 单元测试

- `PdfExtractionServiceTest`：
  - 用真实测试 PDF（`src/test/resources/`）验证逐页提取结果
  - 边界：空页面、单页、多页、含法语字符（é à ç ù）
  - 异常路径：加密 PDF 抛 `PdfParseException`

### `isc-api` 集成测试

- `PdfControllerIntegrationTest`（`@SpringBootTest` + `MockMvc`）：
  - 上传测试 PDF → 验证响应结构完整（`totalPages`、`pages` 长度、`extractionTimeMs > 0`）
  - 上传非 PDF → 验证返回 400
  - 上传空文件 → 验证返回 400

### 测试资源

`isc-pdf/src/test/resources/`:
- `sample-en.pdf`（英文建筑图纸样本）
- `sample-fr.pdf`（含法语字符的样本）

---

## 9. Day 1-2 完成标准 / Definition of Done

- [ ] `mvn clean install` 在根目录执行成功（5 个模块全部编译通过）
- [ ] `mvn spring-boot:run`（在 `isc-api`）启动无报错
- [ ] `POST /api/v1/pdf/extract` 上传真实 PDF 返回结构化 JSON
- [ ] `GET /swagger-ui.html` 可访问，显示 API 文档
- [ ] 所有单元测试和集成测试通过（`mvn test`）
