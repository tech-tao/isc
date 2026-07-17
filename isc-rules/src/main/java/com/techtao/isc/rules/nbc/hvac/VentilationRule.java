package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class VentilationRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.2.1-VENTILATION";
    private static final String REF  = "NBC 2020 9.32.2.1.";
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:ventilation|\\bHRV\\b|\\bERV\\b|heat\\s+recovery)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("Whole-house ventilation system indicated on plans")
                    .messageFr("Système de ventilation de tout le logement indiqué sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("Whole-house ventilation system not found in plans")
            .messageFr("Système de ventilation de tout le logement non trouvé dans les plans")
            .confidence(0.0).build();
    }
}
