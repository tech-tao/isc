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

    @Test void roofSlope_attrFail_hasMessageFr() {
        assertThat(new RoofSlopeRule().check(ctxAttr(5.0, null)).getMessageFr()).isNotBlank();
    }
    @Test void roofOverhang_attrFail_hasMessageFr() {
        assertThat(new RoofOverhangRule().check(ctxAttr(null, 0.65)).getMessageFr()).isNotBlank();
    }
    @Test void drainage_keywordPresent_hasMessageFr() {
        assertThat(new RoofDrainageRule().check(ctxText("roof drainage provided")).getMessageFr()).isNotBlank();
    }
}
