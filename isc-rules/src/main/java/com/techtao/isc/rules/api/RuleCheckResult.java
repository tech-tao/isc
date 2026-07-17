package com.techtao.isc.rules.api;

import com.techtao.isc.common.enums.ComplianceResult;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RuleCheckResult {
    String ruleId;
    ComplianceResult result;
    String nbcReference;
    String messageEn;
    String messageFr;
    String actualValue;
    String requiredValue;
    Integer sourcePageNumber;
    Double confidence;
    String rawEvidence;
}
