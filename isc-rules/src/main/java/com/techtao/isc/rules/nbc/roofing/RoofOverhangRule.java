package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofOverhangRule implements ComplianceRule {
    private static final String ID   = "NBC-9.9.3.1-OVERHANG";
    private static final String REF  = "NBC 2020 9.9.3.1.";
    private static final double MAX  = 0.6;
    private static final Pattern PAT = Pattern.compile(
        "(?i)overhang[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getRoofOverhangM();
        if (val != null) {
            boolean pass = val <= MAX;
            String valFr = String.format("%.3f", val).replace('.', ',') + "m";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.3fm", val)).requiredValue("≤ 0.600m")
                .sourcePageNumber(ctx.getAttributes().getRoofOverhangPage()).confidence(1.0)
                .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", val)
                               : String.format("Roof overhang %.3fm exceeds maximum 0.600m", val))
                .messageFr(pass ? "Débord de toit " + valFr + " respecte le maximum de 0,600m"
                               : "Débord de toit " + valFr + " dépasse le maximum de 0,600m").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                if ("mm".equalsIgnoreCase(m.group(2))) v /= 1000.0;
                boolean pass = v <= MAX;
                String valFr = String.format("%.3f", v).replace('.', ',') + "m";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.3fm", v)).requiredValue("≤ 0.600m")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Roof overhang %.3fm is within maximum 0.600m", v)
                                   : String.format("Roof overhang %.3fm exceeds maximum 0.600m", v))
                    .messageFr(pass ? "Débord de toit " + valFr + " respecte le maximum de 0,600m"
                                   : "Débord de toit " + valFr + " dépasse le maximum de 0,600m").build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≤ 0.600m").confidence(0.0)
            .messageEn("Roof overhang not found in plans")
            .messageFr("Débord de toit non trouvé dans les plans").build();
    }
}
