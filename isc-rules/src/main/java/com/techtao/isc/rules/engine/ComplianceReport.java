package com.techtao.isc.rules.engine;

import com.techtao.isc.common.enums.Language;
import com.techtao.isc.rules.api.RuleCheckResult;
import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter
@Builder
public class ComplianceReport {
    String fileName;
    Language language;
    int extractedPageCount;
    List<RuleCheckResult> results;
    long totalRules;
    long passed;
    long failed;
    long infoNotAvailable;
    long uncertain;
    long processingTimeMs;
}
