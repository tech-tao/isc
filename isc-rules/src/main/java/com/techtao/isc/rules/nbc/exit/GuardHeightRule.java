package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class GuardHeightRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.11.1-GUARD-HEIGHT";
    private static final String REF  = "NBC 2020 9.23.11.1.";
    private static final double MIN  = 0.9;
    private static final Pattern PAT = Pattern.compile(
        "(?i)(?:guard|railing)\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getGuardHeightM();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 0.900m")
                .sourcePageNumber(ctx.getAttributes().getGuardHeightPage()).confidence(1.0)
                .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", val)
                               : String.format("Guard height %.3fm is below minimum 0.900m", val))
                .messageFr(pass ? "Hauteur de garde-corps " + valFr + " respecte le minimum de 0,900m"
                               : "Hauteur de garde-corps " + valFr + " est inférieure au minimum de 0,900m")
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                String valFr = String.format("%.3f", v).replace('.', ',') + "m";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 0.900m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Guard height %.3fm meets minimum 0.900m", v)
                                   : String.format("Guard height %.3fm is below minimum 0.900m", v))
                    .messageFr(pass ? "Hauteur de garde-corps " + valFr + " respecte le minimum de 0,900m"
                                   : "Hauteur de garde-corps " + valFr + " est inférieure au minimum de 0,900m")
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 0.900m").confidence(0.0)
            .messageEn("Guard/railing height not found in plans")
            .messageFr("Hauteur de garde-corps non trouvée dans les plans").build();
    }
}
