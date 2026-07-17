package com.techtao.isc.rules.nbc.fire;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class CoAlarmRule implements ComplianceRule {
    private static final String ID   = "NBC-9.10.19.5-CO-ALARM";
    private static final String REF  = "NBC 2020 9.10.19.5.";
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:carbon\\s+monoxide|\\bco\\b)\\s+(?:detector|alarm)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Boolean val = ctx.getAttributes().getCoAlarm();
        if (val != null) {
            return RuleCheckResult.builder().ruleId(ID)
                .result(val ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .sourcePageNumber(ctx.getAttributes().getCoAlarmPage()).confidence(1.0)
                .messageEn(val ? "CO alarm indicated on plans" : "CO alarm not indicated on plans")
                .messageFr(val ? "Détecteurs de CO indiqués sur les plans"
                               : "Détecteurs de CO non indiqués sur les plans").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.PASS)
                    .nbcReference(REF)
                    .messageEn("CO alarm indicated on plans")
                    .messageFr("Détecteurs de CO indiqués sur les plans")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7)
                    .rawEvidence(m.group(0)).build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF)
            .messageEn("CO alarm information not found in plans")
            .messageFr("Information sur les détecteurs de CO non trouvée dans les plans")
            .confidence(0.0).build();
    }
}
