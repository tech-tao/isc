package com.techtao.isc.rules.nbc.hvac;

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

class HvacRulesTest {

    private CheckContext ctxText(String text) {
        return new CheckContext(BuildingAttributes.builder().build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(1).fileSizeBytes(0)
                .extractionTimeMs(0).pages(List.of(new ExtractedPage(1, text))).build(), Language.EN);
    }

    private CheckContext ctxAttr(Double heatingTemp, Double bathVent) {
        return new CheckContext(
            BuildingAttributes.builder()
                .heatingDesignTempC(heatingTemp).heatingTempPage(1)
                .bathroomVentilationL(bathVent).ventilationPage(1).build(),
            PdfExtractionResult.builder().fileName("t.pdf").totalPages(0)
                .fileSizeBytes(0).extractionTimeMs(0).pages(List.of()).build(), Language.EN);
    }

    @Test void heating_attrPass()   { assertThat(new HeatingTempRule().check(ctxAttr(22.0, null)).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void heating_attrFail()   { assertThat(new HeatingTempRule().check(ctxAttr(20.0, null)).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void heating_textPass()   { assertThat(new HeatingTempRule().check(ctxText("furnace provided on main floor")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void heating_indoorTempText_pass() { assertThat(new HeatingTempRule().check(ctxText("interior temperature: 22C")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void heating_noData()     { assertThat(new HeatingTempRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void bathVent_attrPass()  { assertThat(new BathVentilationRule().check(ctxAttr(null, 25.0)).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void bathVent_attrFail()  { assertThat(new BathVentilationRule().check(ctxAttr(null, 20.0)).getResult()).isEqualTo(ComplianceResult.FAIL); }
    @Test void bathVent_textPass()  { assertThat(new BathVentilationRule().check(ctxText("bathroom ventilation: 30 L/s")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void bathVent_noData()    { assertThat(new BathVentilationRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void ventilation_hrv_pass()   { assertThat(new VentilationRule().check(ctxText("HRV system installed")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void ventilation_erv_pass()   { assertThat(new VentilationRule().check(ctxText("ERV unit provided")).getResult()).isEqualTo(ComplianceResult.PASS); }
    @Test void ventilation_noData()     { assertThat(new VentilationRule().check(ctxText("no content")).getResult()).isEqualTo(ComplianceResult.INFO_NOT_AVAILABLE); }

    @Test void heating_attrFail_hasMessageFr() {
        assertThat(new HeatingTempRule().check(ctxAttr(20.0, null)).getMessageFr()).isNotBlank();
    }
    @Test void bathVent_attrFail_hasMessageFr() {
        assertThat(new BathVentilationRule().check(ctxAttr(null, 20.0)).getMessageFr()).isNotBlank();
    }
    @Test void ventilation_hrv_hasMessageFr() {
        assertThat(new VentilationRule().check(ctxText("HRV system installed")).getMessageFr()).isNotBlank();
    }
}
