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
}
