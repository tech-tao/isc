package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.ComplianceResult;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class RuleCheckResultTest {

    @Test
    void builder_setsAllFields() {
        RuleCheckResult result = RuleCheckResult.builder()
            .ruleId("NBC-9.23.3.1-EXIT-WIDTH")
            .result(ComplianceResult.FAIL)
            .nbcReference("NBC 2020 9.23.3.1.")
            .messageEn("Exit width 0.85m is below minimum 0.86m")
            .actualValue("0.850m")
            .requiredValue("≥ 0.86m")
            .sourcePageNumber(3)
            .confidence(1.0)
            .rawEvidence(null)
            .build();

        assertThat(result.getRuleId()).isEqualTo("NBC-9.23.3.1-EXIT-WIDTH");
        assertThat(result.getResult()).isEqualTo(ComplianceResult.FAIL);
        assertThat(result.getConfidence()).isEqualTo(1.0);
        assertThat(result.getSourcePageNumber()).isEqualTo(3);
    }
}
