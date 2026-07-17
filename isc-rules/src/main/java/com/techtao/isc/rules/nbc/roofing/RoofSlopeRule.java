package com.techtao.isc.rules.nbc.roofing;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class RoofSlopeRule implements ComplianceRule {
    private static final String ID    = "NBC-9.9.1.1-ROOF-SLOPE";
    private static final String REF   = "NBC 2020 9.9.1.1.";
    private static final double MIN   = 9.46;
    private static final Pattern PAT  = Pattern.compile(
        "(?i)roof\\s+slope[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(?:deg|°|degrees)");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getRoofSlopeDeg();
        if (val != null) {
            boolean pass = val >= MIN;
            String slopeFr = String.format("%.2f", val).replace('.', ',') + "°";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.2f°", val)).requiredValue("≥ 9.46°")
                .sourcePageNumber(ctx.getAttributes().getRoofSlopePage()).confidence(1.0)
                .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", val)
                               : String.format("Roof slope %.2f° is below minimum 9.46°", val))
                .messageFr(pass ? "Pente du toit " + slopeFr + " respecte le minimum de 9,46°"
                               : "Pente du toit " + slopeFr + " est inférieure au minimum de 9,46°").build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                String slopeFr = String.format("%.2f", v).replace('.', ',') + "°";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.2f°", v)).requiredValue("≥ 9.46°")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Roof slope %.2f° meets minimum 9.46°", v)
                                   : String.format("Roof slope %.2f° is below minimum 9.46°", v))
                    .messageFr(pass ? "Pente du toit " + slopeFr + " respecte le minimum de 9,46°"
                                   : "Pente du toit " + slopeFr + " est inférieure au minimum de 9,46°").build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 9.46°").confidence(0.0)
            .messageEn("Roof slope not found in plans")
            .messageFr("Pente du toit non trouvée dans les plans").build();
    }
}
