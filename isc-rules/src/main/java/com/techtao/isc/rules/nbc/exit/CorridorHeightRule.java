package com.techtao.isc.rules.nbc.exit;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class CorridorHeightRule implements ComplianceRule {
    private static final String ID   = "NBC-9.23.4.1-CORRIDOR-HEIGHT";
    private static final String REF  = "NBC 2020 9.23.4.1.";
    private static final double MIN  = 1.95;
    private static final Pattern PAT = Pattern.compile(
        "(?i)corridor\\s+(?:clear\\s+)?height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getCorridorHeightM();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≥ 1.950m")
                .sourcePageNumber(ctx.getAttributes().getCorridorHeightPage()).confidence(1.0)
                .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", val)
                               : String.format("Corridor height %.3fm is below minimum 1.950m", val))
                .messageFr(pass ? "Hauteur du couloir " + valFr + " respecte le minimum de 1,950m"
                               : "Hauteur du couloir " + valFr + " est inférieure au minimum de 1,950m")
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
                    .actualValue(String.format("%.3fm", v)).requiredValue("≥ 1.950m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Corridor height %.3fm meets minimum 1.950m", v)
                                   : String.format("Corridor height %.3fm is below minimum 1.950m", v))
                    .messageFr(pass ? "Hauteur du couloir " + valFr + " respecte le minimum de 1,950m"
                                   : "Hauteur du couloir " + valFr + " est inférieure au minimum de 1,950m")
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 1.950m").confidence(0.0)
            .messageEn("Corridor height not found in plans")
            .messageFr("Hauteur du couloir non trouvée dans les plans").build();
    }
}
