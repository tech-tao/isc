package com.techtao.isc.rules.nbc.hvac;

import com.techtao.isc.common.enums.ComplianceResult;
import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.rules.api.*;
import org.springframework.stereotype.Component;
import java.util.regex.*;

@Component
public class BathVentilationRule implements ComplianceRule {
    private static final String ID   = "NBC-9.32.3.1-BATH-VENT";
    private static final String REF  = "NBC 2020 9.32.3.1.";
    private static final double MIN  = 25.0;
    private static final Pattern PAT = Pattern.compile(
        "(?i)bath(?:room)?\\s+vent(?:ilation)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*[lL]/s");

    @Override public String getRuleId() { return ID; }

    @Override
    public RuleCheckResult check(CheckContext ctx) {
        Double val = ctx.getAttributes().getBathroomVentilationL();
        if (val != null) {
            boolean pass = val >= MIN;
            String valFr = String.format("%.1f", val).replace('.', ',') + " L/s";
            return RuleCheckResult.builder().ruleId(ID)
                .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                .actualValue(String.format("%.1f L/s", val)).requiredValue("≥ 25 L/s")
                .sourcePageNumber(ctx.getAttributes().getVentilationPage()).confidence(1.0)
                .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", val)
                               : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", val))
                .messageFr(pass ? "Ventilation de salle de bain " + valFr + " respecte le minimum de 25 L/s"
                               : "Ventilation de salle de bain " + valFr + " est inférieure au minimum de 25 L/s")
                .build();
        }
        for (ExtractedPage page : ctx.getRawPdf().getPages()) {
            Matcher m = PAT.matcher(page.getText());
            if (m.find()) {
                double v = Double.parseDouble(m.group(1));
                boolean pass = v >= MIN;
                String valFr = String.format("%.1f", v).replace('.', ',') + " L/s";
                return RuleCheckResult.builder().ruleId(ID)
                    .result(pass ? ComplianceResult.PASS : ComplianceResult.FAIL).nbcReference(REF)
                    .actualValue(String.format("%.1f L/s", v)).requiredValue("≥ 25 L/s")
                    .sourcePageNumber(page.getPageNumber()).confidence(0.7).rawEvidence(m.group(0))
                    .messageEn(pass ? String.format("Bathroom ventilation %.1f L/s meets minimum 25 L/s", v)
                                   : String.format("Bathroom ventilation %.1f L/s is below minimum 25 L/s", v))
                    .messageFr(pass ? "Ventilation de salle de bain " + valFr + " respecte le minimum de 25 L/s"
                                   : "Ventilation de salle de bain " + valFr + " est inférieure au minimum de 25 L/s")
                    .build();
            }
        }
        return RuleCheckResult.builder().ruleId(ID).result(ComplianceResult.INFO_NOT_AVAILABLE)
            .nbcReference(REF).requiredValue("≥ 25 L/s").confidence(0.0)
            .messageEn("Bathroom ventilation rate not found in plans")
            .messageFr("Taux de ventilation de salle de bain non trouvé dans les plans").build();
    }
}
