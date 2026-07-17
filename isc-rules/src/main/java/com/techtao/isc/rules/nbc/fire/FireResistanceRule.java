package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class FireResistanceRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.3.1-FIRE-RESISTANCE";
    private static final String REF  = "NBC 2020 9.10.3.1.";
    private static final Pattern PAT = Pattern.compile("(?i)(?:fire\\s+resistance|\\bFRR\\b|fire\\s+rating)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Fire resistance rating indicated on plans")
                    .messageFr("Degré de résistance au feu indiqué sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("Fire resistance rating not found in plans")
            .messageFr("Degré de résistance au feu non trouvé dans les plans")
            .confidence(0.0).build();
    }
}
