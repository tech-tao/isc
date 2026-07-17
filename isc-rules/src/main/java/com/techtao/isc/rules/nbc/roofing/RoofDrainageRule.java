package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofDrainageRule implements ComplianceRule {
    private static final String ID   = "NBC-9.9.2.1-DRAINAGE";
    private static final String REF  = "NBC 2020 9.9.2.1.";
    private static final Pattern PAT = Pattern.compile("(?i)(?:roof\\s+)?drain(?:age)?");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Roof drainage system indicated on plans")
                    .messageFr("Système de drainage du toit indiqué sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("Roof drainage system not found in plans")
            .messageFr("Système de drainage du toit non trouvé dans les plans")
            .confidence(0.0).build();
    }
}
