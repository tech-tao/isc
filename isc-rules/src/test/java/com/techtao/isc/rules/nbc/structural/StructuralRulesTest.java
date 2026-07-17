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
}
