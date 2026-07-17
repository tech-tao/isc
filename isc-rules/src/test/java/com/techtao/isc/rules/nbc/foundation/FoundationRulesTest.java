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

    @Test
    void foundationDepth_attrFail_hasMessageFr() {
        RuleCheckResult r = new FoundationDepthRule().check(ctxAttr(0.9));
        assertThat(r.getMessageFr()).isNotBlank();
    }
}
