package com.techtao.isc.report;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import com.techtao.isc.rules.engine.ComplianceReport;
import com.techtao.isc.rules.metadata.RuleMetadataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ComplianceReportGeneratorTest {

    private ComplianceReportGenerator generator;

    @BeforeEach
    void setUp() throws Exception {
        RuleMetadataLoader loader = new RuleMetadataLoader();
        loader.load();
        generator = new ComplianceReportGenerator(loader);
    }

    private ComplianceReport sampleReport(Language lang) {
        List<RuleCheckResult> results = List.of(
            RuleCheckResult.builder().ruleId("NBC-9.23.3.1-EXIT-WIDTH")
                .result(ComplianceResult.PASS).nbcReference("NBC 2020 9.23.3.1.")
                .actualValue("0.900m").requiredValue("≥ 0.860m").sourcePageNumber(2)
                .confidence(1.0)
                .messageEn("Exit width 0.900m meets minimum 0.860m")
                .messageFr("Largeur de sortie 0,900m respecte le minimum de 0,860m").build(),
            RuleCheckResult.builder().ruleId("NBC-9.23.8.1-STAIR-RISER")
                .result(ComplianceResult.FAIL).nbcReference("NBC 2020 9.23.8.1.")
                .actualValue("210mm").requiredValue("≤ 200mm").sourcePageNumber(4)
                .confidence(1.0)
                .messageEn("Stair riser 210mm exceeds maximum 200mm")
                .messageFr("Contremarche 210mm dépasse le maximum de 200mm").build(),
            RuleCheckResult.builder().ruleId("NBC-9.10.19.1-SMOKE-DETECTOR")
                .result(ComplianceResult.INFO_NOT_AVAILABLE).nbcReference("NBC 2020 9.10.19.1.")
                .confidence(0.0)
                .messageEn("Smoke alarm information not found in plans")
                .messageFr("Information sur les avertisseurs de fumée non trouvée dans les plans").build()
        );
        return ComplianceReport.builder()
            .fileName("test-plan.pdf").language(lang).extractedPageCount(5)
            .results(results).totalRules(3).passed(1).failed(1).infoNotAvailable(1).uncertain(0)
            .processingTimeMs(42).build();
    }

    @Test
    void generate_englishReport_returnsPdf() {
        byte[] pdf = generator.generate(sampleReport(Language.EN));
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void generate_frenchReport_returnsPdf() {
        byte[] pdf = generator.generate(sampleReport(Language.FR));
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void generate_allPassReport_returnsPdf() {
        ComplianceReport allPass = ComplianceReport.builder()
            .fileName("pass.pdf").language(Language.EN).extractedPageCount(2)
            .results(List.of(
                RuleCheckResult.builder().ruleId("NBC-9.5.1.1-LIVE-LOAD")
                    .result(ComplianceResult.PASS).nbcReference("NBC 2020 9.5.1.1.")
                    .confidence(0.7)
                    .messageEn("Live load specification found on plans")
                    .messageFr("Charge vive indiquée sur les plans").build()
            ))
            .totalRules(1).passed(1).failed(0).infoNotAvailable(0).uncertain(0)
            .processingTimeMs(10).build();
        byte[] pdf = generator.generate(allPass);
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }
}
