package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class SmokeDetectorRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.19.1-SMOKE-DETECTOR";
    private static final String REF  = "NBC 2020 9.10.19.1.";
    private static final Pattern PAT = Pattern.compile("(?i)smoke\\s+(?:detector|alarm)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Boolean val = ctx.getAttributes().getSmokeDetector();
        if (val != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .sourcePageNumber(ctx.getAttributes().getSmokeDetectorPage()).confidence(1.0)
                .messageEn(val ? "Smoke alarms indicated on plans" : "Smoke alarms not indicated on plans")
                .messageFr(val ? "Avertisseurs de fumée indiqués sur les plans"
                               : "Avertisseurs de fumée non indiqués sur les plans").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Smoke alarms indicated on plans")
                    .messageFr("Avertisseurs de fumée indiqués sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("Smoke alarm information not found in plans")
            .messageFr("Information sur les avertisseurs de fumée non trouvée dans les plans")
            .confidence(0.0).build();
    }
}
