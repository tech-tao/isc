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
                .nbcReference("UNKNOWN")
                .confidence(0.0)
                .rawEvidence("Rule execution error: " + e.getMessage())
                .build();
        }
    }

    private long count(List<RuleCheckResult> results, ComplianceResult target) {
        return results.stream().filter(r -> r.getResult() == target).count();
    }
}
