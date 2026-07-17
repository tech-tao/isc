package com.techtao.isc.rules.nbc.exit;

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

class ExitRulesTest {

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    private CheckContext ctxAttr(BuildingAttributes attrs) {
        return new CheckContext(attrs,
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    @Test void exitWidth_attrPass()  { assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.9).exitWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitWidth_attrFail()  { assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.8).exitWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void exitWidth_textPass()  { assertThat(new ExitWidthRule().check(ctxText("exit width: 900mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitWidth_noData()    { assertThat(new ExitWidthRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairWidth_attrPass() { assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.9).stairWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairWidth_attrFail() { assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.8).stairWidthPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairWidth_textPass() { assertThat(new StairWidthRule().check(ctxText("stair width: 900mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairWidth_noData()   { assertThat(new StairWidthRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void corridorH_attrPass()  { assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(2.0).corridorHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void corridorH_attrFail()  { assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(1.9).corridorHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void corridorH_textPass()  { assertThat(new CorridorHeightRule().check(ctxText("corridor height: 2.1m")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void corridorH_noData()    { assertThat(new CorridorHeightRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairRiser_attrPass() { assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(190.0).stairRiserPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairRiser_attrFail() { assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(210.0).stairRiserPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairRiser_textPass() { assertThat(new StairRiserRule().check(ctxText("riser height: 190mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairRiser_noData()   { assertThat(new StairRiserRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void stairTread_attrPass() { assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(250.0).stairTreadPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairTread_attrFail() { assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(220.0).stairTreadPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void stairTread_textPass() { assertThat(new StairTreadRule().check(ctxText("tread depth: 250mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void stairTread_noData()   { assertThat(new StairTreadRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void headroom_attrPass()   { assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(2.1).stairHeadroomPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void headroom_attrFail()   { assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(1.9).stairHeadroomPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void headroom_textPass()   { assertThat(new StairHeadroomRule().check(ctxText("headroom: 2100mm")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void headroom_noData()     { assertThat(new StairHeadroomRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void guard_attrPass()      { assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(1.0).guardHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void guard_attrFail()      { assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(0.8).guardHeightPage(1).build())).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void guard_textPass()      { assertThat(new GuardHeightRule().check(ctxText("guard height: 1.0m")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void guard_noData()        { assertThat(new GuardHeightRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void exitCount_keyword_pass()   { assertThat(new ExitCountRule().check(ctxText("2 exits provided")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void exitCount_absent_info()    { assertThat(new ExitCountRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void handrail_keyword_pass()    { assertThat(new HandrailRule().check(ctxText("handrail on both sides")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void handrail_absent_info()     { assertThat(new HandrailRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void exitWidth_attrFail_hasMessageFr() {
        assertThat(new ExitWidthRule().check(ctxAttr(BuildingAttributes.builder().exitWidthM(0.8).exitWidthPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void stairWidth_attrFail_hasMessageFr() {
        assertThat(new StairWidthRule().check(ctxAttr(BuildingAttributes.builder().stairWidthM(0.8).stairWidthPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void corridorH_attrFail_hasMessageFr() {
        assertThat(new CorridorHeightRule().check(ctxAttr(BuildingAttributes.builder().corridorHeightM(1.9).corridorHeightPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void stairRiser_attrFail_hasMessageFr() {
        assertThat(new StairRiserRule().check(ctxAttr(BuildingAttributes.builder().stairRiserHeightMm(210.0).stairRiserPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void stairTread_attrFail_hasMessageFr() {
        assertThat(new StairTreadRule().check(ctxAttr(BuildingAttributes.builder().stairTreadDepthMm(220.0).stairTreadPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void headroom_attrFail_hasMessageFr() {
        assertThat(new StairHeadroomRule().check(ctxAttr(BuildingAttributes.builder().stairHeadroomM(1.9).stairHeadroomPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void guard_attrFail_hasMessageFr() {
        assertThat(new GuardHeightRule().check(ctxAttr(BuildingAttributes.builder().guardHeightM(0.8).guardHeightPage(1).build())).getMessageFr()).isNotBlank();
    }
    @Test void exitCount_keyword_hasMessageFr() {
        assertThat(new ExitCountRule().check(ctxText("2 exits provided")).getMessageFr()).isNotBlank();
    }
    @Test void handrail_keyword_hasMessageFr() {
        assertThat(new HandrailRule().check(ctxText("handrail on both sides")).getMessageFr()).isNotBlank();
    }
}
