package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class HandrailRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.10.1-HANDRAIL";
    private static final String REF  = "NBC 2020 9.23.10.1.";
    private static final Pattern PAT = Pattern.compile("(?i)handrail");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Handrail indicated on plans")
                    .messageFr("Main courante indiquée sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("Handrail not found in plans")
            .messageFr("Main courante non trouvée dans les plans")
            .confidence(0.0).build();
    }
}
