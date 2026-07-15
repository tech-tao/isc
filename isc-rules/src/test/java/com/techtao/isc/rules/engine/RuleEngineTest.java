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
