package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class StairHeadroomRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.9.1-STAIR-HEADROOM";
    private static final String REF  = "NBC 2020 9.23.9.1.";
    private static final double MIN  = 2.03;
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:stair\\s+)?headroom[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getStairHeadroomM();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 2.030m")
                .sourcePageNumber(ctx.getAttributes().getStairHeadroomPage()).confidence(1.0)
                .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", val)
                               : String.format("Stair headroom %.3fm is below minimum 2.030m", val))
                .messageFr(pass ? "Hauteur libre de l'escalier " + valFr + " respecte le minimum de 2,030m"
                               : "Hauteur libre de l'escalier " + valFr + " est inférieure au minimum de 2,030m")
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v >= MIN;
                String valFr = String.format("%.3f", v).replace('.', ',') + "m";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 2.030m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Stair headroom %.3fm meets minimum 2.030m", v)
                                   : String.format("Stair headroom %.3fm is below minimum 2.030m", v))
                    .messageFr(pass ? "Hauteur libre de l'escalier " + valFr + " respecte le minimum de 2,030m"
                                   : "Hauteur libre de l'escalier " + valFr + " est inférieure au minimum de 2,030m")
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 2.030m").confidence(0.0)
            .messageEn("Stair headroom not found in plans")
            .messageFr("Hauteur libre de l'escalier non trouvée dans les plans").build();
    }
}
