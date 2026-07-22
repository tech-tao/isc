package com.techtao.isc.api.benchmark;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techtao.isc.api.generated.model.BenchmarkResult;
import com.techtao.isc.api.generated.model.PackageAccuracy;
import com.techtao.isc.api.generated.model.RuleAccuracy;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import com.techtao.isc.pdf.service.PdfExtractionService;
import com.techtao.isc.rules.api.CheckContext;
import com.techtao.isc.rules.api.ComplianceRule;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.extraction.BuildingAttributeExtractor;
import com.techtao.isc.rules.extraction.BuildingAttributes;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private final PdfExtractionService pdfExtractionService;
    private final BuildingAttributeExtractor attributeExtractor;
    private final List<ComplianceRule> rules;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;

    private List<BenchmarkTestCase> testCases;
    private Map<String, ComplianceRule> ruleMap;
    private BenchmarkResult cachedResult;

    @PostConstruct
    void init() throws IOException {
        Resource gtResource = resourceLoader.getResource(
            "classpath:benchmark/benchmark-ground-truth.json");
        JsonNode root = objectMapper.readTree(gtResource.getInputStream());
        testCases = new ArrayList<>();
        for (JsonNode node : root.get("testCases")) {
            testCases.add(objectMapper.treeToValue(node, BenchmarkTestCase.class));
        }
        ruleMap = rules.stream().collect(Collectors.toMap(ComplianceRule::getRuleId, r -> r));
        for (BenchmarkTestCase tc : testCases) {
            ComplianceRule rule = ruleMap.get(tc.getRuleId());
            if (rule == null) {
                throw new IllegalStateException(
                    "Benchmark ground truth references unknown ruleId: " + tc.getRuleId());
            }
        }
        this.cachedResult = computeBenchmark();
    }

    public BenchmarkResult runBenchmark() {
        return cachedResult;
    }

    private BenchmarkResult computeBenchmark() {
        Map<String, PdfExtractionResult> pdfCache = new HashMap<>();

        int totalCorrect = 0;
        int simpleTotal = 0, simpleCorrect = 0;
        int complexTotal = 0, complexCorrect = 0;
        Map<String, int[]> pkgStats = new LinkedHashMap<>();
        Map<String, int[]> ruleStats = new LinkedHashMap<>();
        Map<String, String> ruleCategory = new LinkedHashMap<>();

        for (BenchmarkTestCase tc : testCases) {
            PdfExtractionResult fullPdf = pdfCache.computeIfAbsent(tc.getPdfFile(), this::loadPdf);
            if (tc.getPageIndex() >= fullPdf.getPages().size()) {
                throw new IllegalStateException(String.format(
                    "pageIndex %d out of bounds for %s (%d pages)",
                    tc.getPageIndex(), tc.getPdfFile(), fullPdf.getPages().size()));
            }
            ExtractedPage page = fullPdf.getPages().get(tc.getPageIndex());
            PdfExtractionResult singlePage = PdfExtractionResult.builder()
                .fileName(tc.getPdfFile()).totalPages(1)
                .fileSizeBytes(0).extractionTimeMs(0)
                .pages(List.of(page)).build();
            BuildingAttributes attrs = attributeExtractor.extract(singlePage);
            CheckContext ctx = new CheckContext(attrs, singlePage, Language.EN);

            RuleCheckResult actual = ruleMap.get(tc.getRuleId()).check(ctx);
            boolean correct = actual.getResult().name().equals(tc.getExpectedResult());

            totalCorrect += correct ? 1 : 0;

            if ("simple".equals(tc.getCategory())) {
                simpleTotal++;
                simpleCorrect += correct ? 1 : 0;
            } else {
                complexTotal++;
                complexCorrect += correct ? 1 : 0;
            }

            pkgStats.computeIfAbsent(tc.getPkg(), k -> new int[2]);
            pkgStats.get(tc.getPkg())[0]++;
            pkgStats.get(tc.getPkg())[1] += correct ? 1 : 0;

            ruleStats.computeIfAbsent(tc.getRuleId(), k -> new int[2]);
            ruleStats.get(tc.getRuleId())[0]++;
            ruleStats.get(tc.getRuleId())[1] += correct ? 1 : 0;
            ruleCategory.put(tc.getRuleId(), tc.getCategory());
        }

        double simpleAcc = simpleTotal > 0 ? round3((double) simpleCorrect / simpleTotal) : 0.0;
        double complexAcc = complexTotal > 0 ? round3((double) complexCorrect / complexTotal) : 0.0;
        int total = testCases.size();

        List<PackageAccuracy> pkgResults = pkgStats.entrySet().stream().map(e -> {
            PackageAccuracy pa = new PackageAccuracy();
            pa.setPkg(e.getKey());
            pa.setTestCases(e.getValue()[0]);
            pa.setCorrect(e.getValue()[1]);
            pa.setAccuracy(round3((double) e.getValue()[1] / e.getValue()[0]));
            return pa;
        }).toList();

        List<RuleAccuracy> ruleResults = ruleStats.entrySet().stream().map(e -> {
            RuleAccuracy ra = new RuleAccuracy();
            ra.setRuleId(e.getKey());
            ra.setCategory(RuleAccuracy.CategoryEnum.valueOf(ruleCategory.get(e.getKey()).toUpperCase()));
            ra.setTestCases(e.getValue()[0]);
            ra.setCorrect(e.getValue()[1]);
            ra.setAccuracy(round3((double) e.getValue()[1] / e.getValue()[0]));
            return ra;
        }).toList();

        BenchmarkResult result = new BenchmarkResult();
        result.setTotalTestCases(total);
        result.setCorrectPredictions(totalCorrect);
        result.setOverallAccuracy(round3((double) totalCorrect / total));
        result.setSimpleRuleAccuracy(simpleAcc);
        result.setComplexRuleAccuracy(complexAcc);
        result.setEo5Compliant(simpleAcc >= 0.90 && complexAcc >= 0.80);
        result.setPackageResults(pkgResults);
        result.setRuleResults(ruleResults);
        return result;
    }

    private PdfExtractionResult loadPdf(String filename) {
        Resource r = resourceLoader.getResource("classpath:benchmark/pdfs/" + filename);
        try {
            return pdfExtractionService.extract(r.getInputStream(), filename, r.contentLength());
        } catch (IOException e) {
            throw new RuntimeException("Cannot load benchmark PDF: " + filename, e);
        }
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
